package com.example.domain

import com.example.data.local.entity.MealContainerEntity
import com.example.data.local.entity.MealLogEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Persistence boundary for canonical meal containers and their constituent items.
 * Implementations must execute [runInTransaction] atomically wherever the underlying store supports it.
 */
interface CanonicalMealStore {
    suspend fun <T> runInTransaction(block: suspend () -> T): T
    suspend fun getContainer(userId: String, dateString: String, category: String): MealContainerEntity?
    suspend fun getContainerById(containerId: String, userId: String): MealContainerEntity?
    suspend fun getContainersForDate(userId: String, dateString: String): List<MealContainerEntity>
    suspend fun getContainersBetweenDates(userId: String, startDate: String, endDate: String): List<MealContainerEntity>
    suspend fun upsertContainer(container: MealContainerEntity)
    suspend fun deleteContainerById(containerId: String, userId: String)

    suspend fun getItemsForContainer(containerId: String, userId: String): List<MealLogEntity>
    suspend fun getItemsForDate(userId: String, dateString: String): List<MealLogEntity>
    suspend fun getItemsBetweenDates(userId: String, startDate: String, endDate: String): List<MealLogEntity>
    suspend fun getItemById(itemId: String, userId: String): MealLogEntity?
    suspend fun findItemByMutationId(userId: String, clientMutationId: String): MealLogEntity?
    suspend fun upsertItem(item: MealLogEntity)
    suspend fun deleteItemById(itemId: String, userId: String)
    suspend fun deleteItemsForContainer(containerId: String, userId: String)
}

data class AddMealItemRequest(
    val userId: String,
    val dateString: String,
    val category: MealCategory,
    val foodName: String,
    val portionQuantity: Float,
    val portionUnit: String,
    val calculatedGrams: Float,
    val calories: Float?,
    val protein: Float?,
    val carbs: Float?,
    val fat: Float?,
    val fiber: Float?,
    val nutritionSource: String = "ICMR/IFCT",
    val servingBasis: String = "per serving",
    val isNutritionPartial: Boolean = (calories == null || protein == null || carbs == null || fat == null),
    val consumedAt: Long = System.currentTimeMillis(),
    val clientMutationId: String = UUID.randomUUID().toString(),
    val expectedRevision: Long? = null
)

data class EditMealItemRequest(
    val userId: String,
    val itemId: String,
    val foodName: String,
    val portionQuantity: Float,
    val portionUnit: String,
    val calculatedGrams: Float,
    val calories: Float?,
    val protein: Float?,
    val carbs: Float?,
    val fat: Float?,
    val fiber: Float?,
    val nutritionSource: String,
    val servingBasis: String,
    val isNutritionPartial: Boolean,
    val consumedAt: Long,
    val expectedRevision: Long? = null
)

data class LegacyMigrationAudit(
    val legacyItemCount: Int,
    val canonicalContainerCount: Int,
    val preservedItemIds: List<String>,
    val normalizedSnackCount: Int
)

/**
 * Authoritative cross-module service enforcing the Single Meal Logging Contract:
 * - At most one canonical saved meal container per (authenticatedUserId, localDate, category)
 * - Serialized writes with idempotency via [clientMutationId] to defeat rapid taps/retries/concurrent requests
 * - Optimistic revision checking ([expectedRevision]) to catch stale concurrent edits
 * - Explicit occupied-destination conflict handling on moves (never silent overwrite/duplication)
 * - Atomic container + item + revision commits
 */
class CanonicalMealService(
    private val store: CanonicalMealStore,
    private val onAfterCommit: suspend (affectedItems: List<MealLogEntity>, deletedItemIds: List<String>) -> Unit = { _, _ -> }
) {
    private val writeMutex = Mutex()

    suspend fun getCanonicalDayContainers(userId: String, dateString: String): List<CanonicalMealContainer> {
        val containersByCat = store.getContainersForDate(userId, dateString)
            .associateBy { MealCategory.normalize(it.category) }
        val allItems = store.getItemsForDate(userId, dateString)
        val itemsByCat = allItems.groupBy { MealCategory.normalize(it.mealType) }

        return MealCategory.ALL_IN_ORDER.map { category ->
            val container = containersByCat[category]
            val items = itemsByCat[category].orEmpty()
                .sortedBy { it.consumedAt }
            CanonicalMealContainer(
                container = container,
                category = category,
                dateString = dateString,
                items = items
            )
        }
    }

    suspend fun getCanonicalContainer(
        userId: String,
        dateString: String,
        category: MealCategory
    ): CanonicalMealContainer {
        val container = store.getContainer(userId, dateString, category.storageName)
        val items = if (container != null) {
            store.getItemsForContainer(container.id, userId)
        } else {
            store.getItemsForDate(userId, dateString)
                .filter { MealCategory.normalize(it.mealType) == category }
        }.sortedBy { it.consumedAt }
        return CanonicalMealContainer(
            container = container,
            category = category,
            dateString = dateString,
            items = items
        )
    }

    suspend fun addItemToCanonicalMeal(request: AddMealItemRequest): MealMutationResult {
        if (request.userId.isBlank()) {
            return MealMutationResult.Error("Authenticated user is required.")
        }
        if (!LocalDateUtils.isValidIsoDate(request.dateString)) {
            return MealMutationResult.ValidationError("Invalid local date format.")
        }
        val cleanName = request.foodName.trim()
        if (cleanName.isEmpty()) {
            return MealMutationResult.ValidationError("Please enter a valid food name.")
        }
        if (request.portionQuantity <= 0f || request.portionQuantity.isNaN() || request.portionQuantity.isInfinite()) {
            return MealMutationResult.ValidationError("Quantity must be greater than 0.")
        }

        return writeMutex.withLock {
            try {
                var committedItem: MealLogEntity? = null
                val result = store.runInTransaction {
                    // 1. Idempotency check: prevent duplicate writes from rapid taps, retries, or replayed requests
                    if (request.clientMutationId.isNotBlank()) {
                        val existingByMutation = store.findItemByMutationId(request.userId, request.clientMutationId)
                        if (existingByMutation != null) {
                            val currentContainer = getCanonicalContainer(
                                userId = request.userId,
                                dateString = existingByMutation.dateString,
                                category = MealCategory.normalize(existingByMutation.mealType)
                            )
                            return@runInTransaction MealMutationResult.Success(
                                container = currentContainer,
                                item = existingByMutation,
                                wasIdempotentReplay = true
                            )
                        }
                    }

                    val existingContainer = store.getContainer(
                        userId = request.userId,
                        dateString = request.dateString,
                        category = request.category.storageName
                    )

                    // 2. Optimistic concurrency check
                    if (request.expectedRevision != null && existingContainer != null && existingContainer.revision != request.expectedRevision) {
                        return@runInTransaction MealMutationResult.StaleRevision(existingContainer.revision)
                    }

                    val now = System.currentTimeMillis()
                    val containerId = existingContainer?.id
                        ?: MealCategory.buildCanonicalContainerId(request.userId, request.dateString, request.category)
                    val nextRevision = (existingContainer?.revision ?: 0L) + 1L

                    val updatedContainer = MealContainerEntity(
                        id = containerId,
                        userId = request.userId,
                        dateString = request.dateString,
                        category = request.category.storageName,
                        revision = nextRevision,
                        createdAt = existingContainer?.createdAt ?: now,
                        updatedAt = now
                    )
                    store.upsertContainer(updatedContainer)

                    val newItem = MealLogEntity(
                        id = UUID.randomUUID().toString(),
                        userId = request.userId,
                        mealType = request.category.storageName,
                        dateString = request.dateString,
                        foodName = cleanName,
                        portionQuantity = request.portionQuantity,
                        portionUnit = request.portionUnit,
                        calculatedGrams = request.calculatedGrams,
                        calories = request.calories,
                        protein = request.protein,
                        carbs = request.carbs,
                        fat = request.fat,
                        fiber = request.fiber,
                        isConfirmed = true,
                        createdAt = now,
                        containerId = containerId,
                        consumedAt = request.consumedAt,
                        nutritionSource = request.nutritionSource,
                        servingBasis = request.servingBasis,
                        isNutritionPartial = request.isNutritionPartial,
                        clientMutationId = request.clientMutationId,
                        containerRevision = nextRevision
                    )
                    store.upsertItem(newItem)
                    committedItem = newItem

                    val items = store.getItemsForContainer(containerId, request.userId).sortedBy { it.consumedAt }
                    MealMutationResult.Success(
                        container = CanonicalMealContainer(
                            container = updatedContainer,
                            category = request.category,
                            dateString = request.dateString,
                            items = items
                        ),
                        item = newItem,
                        wasIdempotentReplay = false
                    )
                }

                committedItem?.let { item ->
                    runCatching { onAfterCommit(listOf(item), emptyList()) }
                }
                result
            } catch (e: Exception) {
                MealMutationResult.Error(e.message ?: "Failed to save meal item.")
            }
        }
    }

    suspend fun editItemInCanonicalMeal(request: EditMealItemRequest): MealMutationResult {
        if (request.userId.isBlank()) return MealMutationResult.Error("Authenticated user is required.")
        val cleanName = request.foodName.trim()
        if (cleanName.isEmpty()) return MealMutationResult.ValidationError("Please enter a valid food name.")
        if (request.portionQuantity <= 0f || request.portionQuantity.isNaN() || request.portionQuantity.isInfinite()) {
            return MealMutationResult.ValidationError("Quantity must be greater than 0.")
        }

        return writeMutex.withLock {
            try {
                var committedItem: MealLogEntity? = null
                val result = store.runInTransaction {
                    val existingItem = store.getItemById(request.itemId, request.userId)
                        ?: return@runInTransaction MealMutationResult.Error("Meal item not found.")

                    val category = MealCategory.normalize(existingItem.mealType)
                    val container = store.getContainer(request.userId, existingItem.dateString, category.storageName)
                    if (request.expectedRevision != null && container != null && container.revision != request.expectedRevision) {
                        return@runInTransaction MealMutationResult.StaleRevision(container.revision)
                    }

                    val now = System.currentTimeMillis()
                    val containerId = container?.id
                        ?: existingItem.containerId.ifBlank {
                            MealCategory.buildCanonicalContainerId(request.userId, existingItem.dateString, category)
                        }
                    val nextRevision = (container?.revision ?: 0L) + 1L
                    val updatedContainer = MealContainerEntity(
                        id = containerId,
                        userId = request.userId,
                        dateString = existingItem.dateString,
                        category = category.storageName,
                        revision = nextRevision,
                        createdAt = container?.createdAt ?: existingItem.createdAt,
                        updatedAt = now
                    )
                    store.upsertContainer(updatedContainer)

                    val updatedItem = existingItem.copy(
                        foodName = cleanName,
                        portionQuantity = request.portionQuantity,
                        portionUnit = request.portionUnit,
                        calculatedGrams = request.calculatedGrams,
                        calories = request.calories,
                        protein = request.protein,
                        carbs = request.carbs,
                        fat = request.fat,
                        fiber = request.fiber,
                        nutritionSource = request.nutritionSource,
                        servingBasis = request.servingBasis,
                        isNutritionPartial = request.isNutritionPartial,
                        consumedAt = request.consumedAt,
                        containerId = containerId,
                        containerRevision = nextRevision
                    )
                    store.upsertItem(updatedItem)
                    committedItem = updatedItem

                    val items = store.getItemsForContainer(containerId, request.userId).sortedBy { it.consumedAt }
                    MealMutationResult.Success(
                        container = CanonicalMealContainer(
                            container = updatedContainer,
                            category = category,
                            dateString = existingItem.dateString,
                            items = items
                        ),
                        item = updatedItem
                    )
                }

                committedItem?.let { item ->
                    runCatching { onAfterCommit(listOf(item), emptyList()) }
                }
                result
            } catch (e: Exception) {
                MealMutationResult.Error(e.message ?: "Failed to update meal item.")
            }
        }
    }

    suspend fun removeItemFromCanonicalMeal(
        userId: String,
        itemId: String,
        expectedRevision: Long? = null
    ): MealMutationResult {
        if (userId.isBlank()) return MealMutationResult.Error("Authenticated user is required.")

        return writeMutex.withLock {
            try {
                var deletedId: String? = null
                val result = store.runInTransaction {
                    val existingItem = store.getItemById(itemId, userId)
                        ?: return@runInTransaction MealMutationResult.Error("Meal item not found.")

                    val category = MealCategory.normalize(existingItem.mealType)
                    val container = store.getContainer(userId, existingItem.dateString, category.storageName)
                    if (expectedRevision != null && container != null && container.revision != expectedRevision) {
                        return@runInTransaction MealMutationResult.StaleRevision(container.revision)
                    }

                    store.deleteItemById(itemId, userId)
                    deletedId = itemId

                    val remaining = if (container != null) {
                        store.getItemsForContainer(container.id, userId).sortedBy { it.consumedAt }
                    } else {
                        store.getItemsForDate(userId, existingItem.dateString)
                            .filter { MealCategory.normalize(it.mealType) == category }
                            .sortedBy { it.consumedAt }
                    }

                    val updatedContainer = if (remaining.isEmpty()) {
                        container?.let { store.deleteContainerById(it.id, userId) }
                        null
                    } else {
                        val now = System.currentTimeMillis()
                        val nextRev = (container?.revision ?: 0L) + 1L
                        val cid = container?.id ?: MealCategory.buildCanonicalContainerId(userId, existingItem.dateString, category)
                        MealContainerEntity(
                            id = cid,
                            userId = userId,
                            dateString = existingItem.dateString,
                            category = category.storageName,
                            revision = nextRev,
                            createdAt = container?.createdAt ?: now,
                            updatedAt = now
                        ).also { store.upsertContainer(it) }
                    }

                    MealMutationResult.Success(
                        container = CanonicalMealContainer(
                            container = updatedContainer,
                            category = category,
                            dateString = existingItem.dateString,
                            items = remaining
                        ),
                        item = null
                    )
                }

                deletedId?.let { id ->
                    runCatching { onAfterCommit(emptyList(), listOf(id)) }
                }
                result
            } catch (e: Exception) {
                MealMutationResult.Error(e.message ?: "Failed to remove item.")
            }
        }
    }

    suspend fun deleteMealContainer(
        userId: String,
        dateString: String,
        category: MealCategory,
        expectedRevision: Long? = null
    ): MealMutationResult {
        if (userId.isBlank()) return MealMutationResult.Error("Authenticated user is required.")

        return writeMutex.withLock {
            try {
                var deletedIds: List<String> = emptyList()
                val result = store.runInTransaction {
                    val container = store.getContainer(userId, dateString, category.storageName)
                    if (expectedRevision != null && container != null && container.revision != expectedRevision) {
                        return@runInTransaction MealMutationResult.StaleRevision(container.revision)
                    }

                    val items = if (container != null) {
                        store.getItemsForContainer(container.id, userId)
                    } else {
                        store.getItemsForDate(userId, dateString)
                            .filter { MealCategory.normalize(it.mealType) == category }
                    }
                    deletedIds = items.map { it.id }

                    if (container != null) {
                        store.deleteItemsForContainer(container.id, userId)
                        store.deleteContainerById(container.id, userId)
                    } else {
                        items.forEach { store.deleteItemById(it.id, userId) }
                    }

                    MealMutationResult.Success(
                        container = CanonicalMealContainer(
                            container = null,
                            category = category,
                            dateString = dateString,
                            items = emptyList()
                        ),
                        item = null
                    )
                }

                if (deletedIds.isNotEmpty()) {
                    runCatching { onAfterCommit(emptyList(), deletedIds) }
                }
                result
            } catch (e: Exception) {
                MealMutationResult.Error(e.message ?: "Failed to delete meal.")
            }
        }
    }

    /**
     * Moves a canonical meal container to [targetDate] and [targetCategory].
     * If the destination already contains confirmed items and [strategy] is [MoveConflictStrategy.ABORT_IF_OCCUPIED],
     * returns [MoveContainerResult.ConflictRequiresConfirmation] without mutating any data.
     * When the user explicitly confirms merge ([MoveConflictStrategy.MERGE_INTO_DESTINATION]),
     * preserves all distinct consumed items from both source and destination under one canonical container.
     */
    suspend fun moveMealContainer(
        userId: String,
        sourceDate: String,
        sourceCategory: MealCategory,
        targetDate: String,
        targetCategory: MealCategory,
        strategy: MoveConflictStrategy = MoveConflictStrategy.ABORT_IF_OCCUPIED,
        expectedSourceRevision: Long? = null
    ): MoveContainerResult {
        if (userId.isBlank()) return MoveContainerResult.Error("Authenticated user is required.")
        if (!LocalDateUtils.isValidIsoDate(targetDate)) return MoveContainerResult.Error("Invalid target date.")
        if (sourceDate == targetDate && sourceCategory == targetCategory) {
            return MoveContainerResult.Moved(getCanonicalContainer(userId, sourceDate, sourceCategory))
        }

        return writeMutex.withLock {
            try {
                var movedItemsToSync: List<MealLogEntity> = emptyList()
                val result = store.runInTransaction {
                    val source = getCanonicalContainer(userId, sourceDate, sourceCategory)
                    if (!source.hasRecord) {
                        return@runInTransaction MoveContainerResult.Error("No saved meal found to move.")
                    }
                    if (expectedSourceRevision != null && source.container != null && source.container.revision != expectedSourceRevision) {
                        return@runInTransaction MoveContainerResult.StaleRevision(source.container.revision)
                    }

                    val destination = getCanonicalContainer(userId, targetDate, targetCategory)
                    if (destination.hasRecord && strategy == MoveConflictStrategy.ABORT_IF_OCCUPIED) {
                        return@runInTransaction MoveContainerResult.ConflictRequiresConfirmation(
                            source = source,
                            destination = destination
                        )
                    }

                    val now = System.currentTimeMillis()
                    val destId = destination.container?.id
                        ?: MealCategory.buildCanonicalContainerId(userId, targetDate, targetCategory)
                    val nextRevision = (destination.container?.revision ?: 0L) + 1L

                    val updatedDestContainer = MealContainerEntity(
                        id = destId,
                        userId = userId,
                        dateString = targetDate,
                        category = targetCategory.storageName,
                        revision = nextRevision,
                        createdAt = destination.container?.createdAt ?: now,
                        updatedAt = now
                    )
                    store.upsertContainer(updatedDestContainer)

                    // Re-attach every source item preserving its original id, portion, consumedAt, and nutrition provenance
                    val reassignedItems = source.items.map { item ->
                        item.copy(
                            dateString = targetDate,
                            mealType = targetCategory.storageName,
                            containerId = destId,
                            containerRevision = nextRevision
                        ).also { store.upsertItem(it) }
                    }
                    movedItemsToSync = reassignedItems

                    // Remove emptied source container
                    source.container?.let { store.deleteContainerById(it.id, userId) }

                    val finalDestItems = store.getItemsForContainer(destId, userId).sortedBy { it.consumedAt }
                    MoveContainerResult.Moved(
                        CanonicalMealContainer(
                            container = updatedDestContainer,
                            category = targetCategory,
                            dateString = targetDate,
                            items = finalDestItems
                        )
                    )
                }

                if (movedItemsToSync.isNotEmpty()) {
                    runCatching { onAfterCommit(movedItemsToSync, emptyList()) }
                }
                result
            } catch (e: Exception) {
                MoveContainerResult.Error(e.message ?: "Failed to move meal.")
            }
        }
    }

    /**
     * Auditable, repeatable migration helper for legacy flat [MealLogEntity] records (e.g., from cloud
     * sync or pre-v3 installs where multiple rows or "Snack" categories existed without a canonical container).
     * Never discards or merges distinct consumed items silently.
     */
    suspend fun migrateLegacyItemsToCanonicalContainers(
        userId: String,
        legacyItems: List<MealLogEntity>
    ): LegacyMigrationAudit {
        return writeMutex.withLock {
            store.runInTransaction {
                var normalizedSnacks = 0
                val preservedIds = mutableListOf<String>()
                val touchedContainers = mutableSetOf<String>()
                val now = System.currentTimeMillis()

                val grouped = legacyItems.filter { it.userId == userId }.groupBy { item ->
                    val normalizedCategory = MealCategory.normalize(item.mealType)
                    if (item.mealType != normalizedCategory.storageName) {
                        normalizedSnacks++
                    }
                    Pair(item.dateString, normalizedCategory)
                }

                for ((key, items) in grouped) {
                    val (dateStr, category) = key
                    val existingContainer = store.getContainer(userId, dateStr, category.storageName)
                    val containerId = existingContainer?.id
                        ?: MealCategory.buildCanonicalContainerId(userId, dateStr, category)
                    val revision = (existingContainer?.revision ?: 0L).coerceAtLeast(1L)

                    store.upsertContainer(
                        MealContainerEntity(
                            id = containerId,
                            userId = userId,
                            dateString = dateStr,
                            category = category.storageName,
                            revision = revision,
                            createdAt = existingContainer?.createdAt ?: items.minOfOrNull { it.createdAt } ?: now,
                            updatedAt = now
                        )
                    )
                    touchedContainers.add(containerId)

                    for (item in items) {
                        val updated = item.copy(
                            mealType = category.storageName,
                            containerId = containerId,
                            consumedAt = if (item.consumedAt > 0L) item.consumedAt else item.createdAt,
                            containerRevision = revision
                        )
                        store.upsertItem(updated)
                        preservedIds.add(updated.id)
                    }
                }

                LegacyMigrationAudit(
                    legacyItemCount = legacyItems.count { it.userId == userId },
                    canonicalContainerCount = touchedContainers.size,
                    preservedItemIds = preservedIds,
                    normalizedSnackCount = normalizedSnacks
                )
            }
        }
    }
}
