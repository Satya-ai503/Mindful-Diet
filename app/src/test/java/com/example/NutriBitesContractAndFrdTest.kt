package com.example

import com.example.data.local.PreloadedData
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.FoodEntity
import com.example.data.local.entity.MealContainerEntity
import com.example.data.local.entity.MealLogEntity
import com.example.data.local.entity.RecipeEntity
import com.example.data.local.entity.TargetHistoryEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WaterLogEntity
import com.example.domain.AddMealItemRequest
import com.example.domain.CanonicalMealService
import com.example.domain.CanonicalMealStore
import com.example.domain.CanonicalNutritionAggregator
import com.example.domain.EatingInsightsEngine
import com.example.domain.EditMealItemRequest
import com.example.domain.EffectiveTargets
import com.example.domain.FitVerdict
import com.example.domain.FoodFitEngine
import com.example.domain.InsightPriority
import com.example.domain.LocalDateUtils
import com.example.domain.MealAnalysisRange
import com.example.domain.MealCategory
import com.example.domain.MealInputValidator
import com.example.domain.MealMutationResult
import com.example.domain.MealTrendAnalyzer
import com.example.domain.MoveConflictStrategy
import com.example.domain.MoveContainerResult
import com.example.domain.PortionValidationResult
import com.example.domain.RecipeRecommendationEngine
import com.example.domain.RestrictionNormalizer
import com.example.domain.TargetHistoryResolver
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprehensive acceptance tests for the five NutriBites FRDs and the cross-module
 * Single Meal Logging Contract.
 */
class NutriBitesContractAndFrdTest {

    /**
     * Transactional in-memory store with snapshot-based rollback on failure to verify
     * atomic container/item/revision commits and user-scoped reads/writes.
     */
    private class InMemoryCanonicalMealStore(
        var failOnNextItemUpsert: Boolean = false
    ) : CanonicalMealStore {
        private val containers = linkedMapOf<String, MealContainerEntity>()
        private val items = linkedMapOf<String, MealLogEntity>()

        override suspend fun <T> runInTransaction(block: suspend () -> T): T {
            val containerSnapshot = containers.toMap()
            val itemSnapshot = items.toMap()
            return try {
                block()
            } catch (e: Throwable) {
                containers.clear()
                containers.putAll(containerSnapshot)
                items.clear()
                items.putAll(itemSnapshot)
                throw e
            }
        }

        override suspend fun getContainer(userId: String, dateString: String, category: String): MealContainerEntity? {
            return containers.values.firstOrNull {
                it.userId == userId && it.dateString == dateString && it.category == category
            }
        }

        override suspend fun getContainerById(containerId: String, userId: String): MealContainerEntity? {
            return containers[containerId]?.takeIf { it.userId == userId }
        }

        override suspend fun getContainersForDate(userId: String, dateString: String): List<MealContainerEntity> {
            return containers.values.filter { it.userId == userId && it.dateString == dateString }
        }

        override suspend fun getContainersBetweenDates(userId: String, startDate: String, endDate: String): List<MealContainerEntity> {
            return containers.values.filter { it.userId == userId && it.dateString in startDate..endDate }
        }

        override suspend fun upsertContainer(container: MealContainerEntity) {
            // Enforce unique (userId, dateString, category) constraint like Room's UNIQUE index
            val duplicate = containers.values.firstOrNull {
                it.userId == container.userId &&
                    it.dateString == container.dateString &&
                    it.category == container.category &&
                    it.id != container.id
            }
            if (duplicate != null) {
                throw IllegalStateException("UNIQUE constraint failed: (userId, dateString, category)")
            }
            containers[container.id] = container
        }

        override suspend fun deleteContainerById(containerId: String, userId: String) {
            if (containers[containerId]?.userId == userId) {
                containers.remove(containerId)
            }
        }

        override suspend fun getItemsForContainer(containerId: String, userId: String): List<MealLogEntity> {
            return items.values.filter { it.containerId == containerId && it.userId == userId }
        }

        override suspend fun getItemsForDate(userId: String, dateString: String): List<MealLogEntity> {
            return items.values.filter { it.userId == userId && it.dateString == dateString }
        }

        override suspend fun getItemsBetweenDates(userId: String, startDate: String, endDate: String): List<MealLogEntity> {
            return items.values.filter { it.userId == userId && it.dateString in startDate..endDate }
        }

        override suspend fun getItemById(itemId: String, userId: String): MealLogEntity? {
            return items[itemId]?.takeIf { it.userId == userId }
        }

        override suspend fun findItemByMutationId(userId: String, clientMutationId: String): MealLogEntity? {
            return items.values.firstOrNull { it.userId == userId && it.clientMutationId == clientMutationId }
        }

        override suspend fun upsertItem(item: MealLogEntity) {
            if (failOnNextItemUpsert) {
                failOnNextItemUpsert = false
                throw IllegalStateException("Simulated disk write failure")
            }
            items[item.id] = item
        }

        override suspend fun deleteItemById(itemId: String, userId: String) {
            if (items[itemId]?.userId == userId) {
                items.remove(itemId)
            }
        }

        override suspend fun deleteItemsForContainer(containerId: String, userId: String) {
            val idsToRemove = items.values
                .filter { it.containerId == containerId && it.userId == userId }
                .map { it.id }
            idsToRemove.forEach { items.remove(it) }
        }

        fun totalContainerCount(): Int = containers.size
    }

    // 1. Single canonical container per (user, date, category), including Snacks normalization
    @Test
    fun testSingleCanonicalContainerPerUserDateCategoryAndSnacksNormalization() = runBlocking {
        val store = InMemoryCanonicalMealStore()
        val service = CanonicalMealService(store)
        val userId = "user_alpha"
        val date = "2026-05-12"

        assertEquals(MealCategory.SNACKS, MealCategory.normalize("Snack"))
        assertEquals(MealCategory.SNACKS, MealCategory.normalize("Snacks"))
        assertEquals("Snacks", MealCategory.normalizeStorageName("snack"))

        // First snack logged (e.g. from Home)
        val first = service.addItemToCanonicalMeal(
            AddMealItemRequest(
                userId = userId,
                dateString = date,
                category = MealCategory.SNACKS,
                foodName = "Roasted Makhana",
                portionQuantity = 1f,
                portionUnit = "Bowl",
                calculatedGrams = 30f,
                calories = 110f,
                protein = 3f,
                carbs = 20f,
                fat = 1.5f,
                fiber = 2f,
                consumedAt = 1000L
            )
        )
        assertTrue(first is MealMutationResult.Success)

        // Second snack logged later in the day (e.g. from Meals or Guide) appends to the SAME canonical container
        val second = service.addItemToCanonicalMeal(
            AddMealItemRequest(
                userId = userId,
                dateString = date,
                category = MealCategory.SNACKS,
                foodName = "Masala Chai",
                portionQuantity = 1f,
                portionUnit = "Cup",
                calculatedGrams = 150f,
                calories = 90f,
                protein = 3f,
                carbs = 12f,
                fat = 3f,
                fiber = 0f,
                consumedAt = 2000L
            )
        )
        assertTrue(second is MealMutationResult.Success)
        val secondSuccess = second as MealMutationResult.Success

        assertEquals(1, store.totalContainerCount())
        assertEquals(2L, secondSuccess.container.revision)
        assertEquals(2, secondSuccess.container.confirmedItems.size)
        assertEquals(200f, secondSuccess.container.knownCalories!!, 0.01f)
        assertEquals(
            secondSuccess.container.items[0].containerId,
            secondSuccess.container.items[1].containerId
        )
    }

    // 2. Item-level add/edit/remove, container delete, and atomic revision increment
    @Test
    fun testItemEditRemoveAndContainerDeleteLifecycle() = runBlocking {
        val store = InMemoryCanonicalMealStore()
        val service = CanonicalMealService(store)
        val userId = "user_edit"
        val date = "2026-05-12"

        val add1 = service.addItemToCanonicalMeal(
            AddMealItemRequest(
                userId = userId,
                dateString = date,
                category = MealCategory.LUNCH,
                foodName = "Roti",
                portionQuantity = 2f,
                portionUnit = "Roti",
                calculatedGrams = 60f,
                calories = 170f,
                protein = 6f,
                carbs = 34f,
                fat = 1.5f,
                fiber = 4f
            )
        ) as MealMutationResult.Success

        val add2 = service.addItemToCanonicalMeal(
            AddMealItemRequest(
                userId = userId,
                dateString = date,
                category = MealCategory.LUNCH,
                foodName = "Dal Tadka",
                portionQuantity = 1f,
                portionUnit = "Katori",
                calculatedGrams = 180f,
                calories = 150f,
                protein = 8f,
                carbs = 22f,
                fat = 3f,
                fiber = 5f
            )
        ) as MealMutationResult.Success
        assertEquals(2L, add2.container.revision)

        // Edit first item portion from 2 Rotis to 3 Rotis
        val edited = service.editItemInCanonicalMeal(
            EditMealItemRequest(
                userId = userId,
                itemId = add1.item!!.id,
                foodName = "Roti",
                portionQuantity = 3f,
                portionUnit = "Roti",
                calculatedGrams = 90f,
                calories = 255f,
                protein = 9f,
                carbs = 51f,
                fat = 2.25f,
                fiber = 6f,
                nutritionSource = add1.item!!.nutritionSource,
                servingBasis = add1.item!!.servingBasis,
                isNutritionPartial = false,
                consumedAt = add1.item!!.consumedAt,
                expectedRevision = 2L
            )
        ) as MealMutationResult.Success
        assertEquals(3L, edited.container.revision)
        assertEquals(405f, edited.container.knownCalories!!, 0.01f)

        // Remove second item
        val removed = service.removeItemFromCanonicalMeal(
            userId = userId,
            itemId = add2.item!!.id,
            expectedRevision = 3L
        ) as MealMutationResult.Success
        assertEquals(4L, removed.container.revision)
        assertEquals(1, removed.container.confirmedItems.size)
        assertEquals(255f, removed.container.knownCalories!!, 0.01f)

        // Delete entire container
        val deleted = service.deleteMealContainer(
            userId = userId,
            dateString = date,
            category = MealCategory.LUNCH,
            expectedRevision = 4L
        ) as MealMutationResult.Success
        assertFalse(deleted.container.hasRecord)
        assertEquals(0, store.totalContainerCount())
    }

    // 3. Occupied-destination move conflict requires confirmation; explicit merge preserves all items
    @Test
    fun testMoveMealOccupiedConflictAndExplicitMerge() = runBlocking {
        val store = InMemoryCanonicalMealStore()
        val service = CanonicalMealService(store)
        val userId = "user_move"
        val date = "2026-05-12"

        service.addItemToCanonicalMeal(
            AddMealItemRequest(
                userId = userId, dateString = date, category = MealCategory.BREAKFAST,
                foodName = "Poha", portionQuantity = 1f, portionUnit = "Katori",
                calculatedGrams = 150f, calories = 210f, protein = 4f, carbs = 38f, fat = 5f, fiber = 3f,
                consumedAt = 100L
            )
        )
        service.addItemToCanonicalMeal(
            AddMealItemRequest(
                userId = userId, dateString = date, category = MealCategory.LUNCH,
                foodName = "Khichdi", portionQuantity = 1f, portionUnit = "Bowl",
                calculatedGrams = 200f, calories = 260f, protein = 9f, carbs = 44f, fat = 5f, fiber = 4f,
                consumedAt = 200L
            )
        )

        // Default ABORT_IF_OCCUPIED must NOT silently overwrite or merge
        val conflict = service.moveMealContainer(
            userId = userId,
            sourceDate = date,
            sourceCategory = MealCategory.BREAKFAST,
            targetDate = date,
            targetCategory = MealCategory.LUNCH,
            strategy = MoveConflictStrategy.ABORT_IF_OCCUPIED
        )
        assertTrue(conflict is MoveContainerResult.ConflictRequiresConfirmation)
        // Both source and destination remain untouched
        assertEquals(1, service.getCanonicalContainer(userId, date, MealCategory.BREAKFAST).confirmedItems.size)
        assertEquals(1, service.getCanonicalContainer(userId, date, MealCategory.LUNCH).confirmedItems.size)

        // Explicit MERGE_INTO_DESTINATION combines all distinct items losslessly and deletes source container
        val merged = service.moveMealContainer(
            userId = userId,
            sourceDate = date,
            sourceCategory = MealCategory.BREAKFAST,
            targetDate = date,
            targetCategory = MealCategory.LUNCH,
            strategy = MoveConflictStrategy.MERGE_INTO_DESTINATION
        )
        assertTrue(merged is MoveContainerResult.Moved)
        val dest = (merged as MoveContainerResult.Moved).destinationContainer
        assertEquals(2, dest.confirmedItems.size)
        assertEquals(470f, dest.knownCalories!!, 0.01f)
        assertFalse(service.getCanonicalContainer(userId, date, MealCategory.BREAKFAST).hasRecord)
        assertEquals(1, store.totalContainerCount())
    }

    // 4. Rapid-tap / retry idempotency via clientMutationId & stale optimistic revision rejection
    @Test
    fun testIdempotencyOnRapidTapsAndStaleRevisionRejection() = runBlocking {
        val store = InMemoryCanonicalMealStore()
        val service = CanonicalMealService(store)
        val userId = "user_idem"
        val date = "2026-05-12"
        val sharedMutationId = "mut_fixed_001"

        // Simulate 5 concurrent rapid taps/retries with the same clientMutationId
        val results = (1..5).map {
            async {
                service.addItemToCanonicalMeal(
                    AddMealItemRequest(
                        userId = userId,
                        dateString = date,
                        category = MealCategory.DINNER,
                        foodName = "Paneer Bhurji",
                        portionQuantity = 1f,
                        portionUnit = "Katori",
                        calculatedGrams = 150f,
                        calories = 280f,
                        protein = 18f,
                        carbs = 8f,
                        fat = 19f,
                        fiber = 2f,
                        clientMutationId = sharedMutationId
                    )
                )
            }
        }.awaitAll()

        assertTrue(results.all { it is MealMutationResult.Success })
        val freshWrites = results.count { !(it as MealMutationResult.Success).wasIdempotentReplay }
        val replays = results.count { (it as MealMutationResult.Success).wasIdempotentReplay }
        assertEquals(1, freshWrites)
        assertEquals(4, replays)

        val container = service.getCanonicalContainer(userId, date, MealCategory.DINNER)
        assertEquals(1, container.confirmedItems.size)
        assertEquals(1L, container.revision)

        // Stale expectedRevision (0 instead of 1) must be rejected cleanly
        val staleAttempt = service.addItemToCanonicalMeal(
            AddMealItemRequest(
                userId = userId,
                dateString = date,
                category = MealCategory.DINNER,
                foodName = "Roti",
                portionQuantity = 1f,
                portionUnit = "Roti",
                calculatedGrams = 30f,
                calories = 85f,
                protein = 3f,
                carbs = 17f,
                fat = 0.7f,
                fiber = 2f,
                expectedRevision = 0L
            )
        )
        assertTrue(staleAttempt is MealMutationResult.StaleRevision)
        assertEquals(1L, (staleAttempt as MealMutationResult.StaleRevision).currentRevision)
        assertEquals(1, service.getCanonicalContainer(userId, date, MealCategory.DINNER).confirmedItems.size)
    }

    // 5. Local calendar date preservation and authenticated-user isolation
    @Test
    fun testLocalDatePreservationAndUserScopingIsolation() = runBlocking {
        val dates = LocalDateUtils.lastNDaysLocalDates(days = 7, anchorDate = "2026-03-03")
        assertEquals(7, dates.size)
        assertEquals("2026-02-25", dates.first())
        assertEquals("2026-03-03", dates.last())
        assertEquals("2026-03-02", LocalDateUtils.shiftLocalDate("2026-03-03", -1))

        val store = InMemoryCanonicalMealStore()
        val service = CanonicalMealService(store)

        service.addItemToCanonicalMeal(
            AddMealItemRequest(
                userId = "user_A",
                dateString = "2026-03-02",
                category = MealCategory.BREAKFAST,
                foodName = "Idli",
                portionQuantity = 2f,
                portionUnit = "Piece",
                calculatedGrams = 80f,
                calories = 120f,
                protein = 4f,
                carbs = 24f,
                fat = 0.5f,
                fiber = 1f
            )
        )

        // User B must never see User A's records; blank userId must fail closed
        assertFalse(service.getCanonicalContainer("user_B", "2026-03-02", MealCategory.BREAKFAST).hasRecord)
        assertTrue(service.getCanonicalContainer("user_A", "2026-03-02", MealCategory.BREAKFAST).hasRecord)

        val blankUserResult = service.addItemToCanonicalMeal(
            AddMealItemRequest(
                userId = "",
                dateString = "2026-03-02",
                category = MealCategory.BREAKFAST,
                foodName = "Idli",
                portionQuantity = 1f,
                portionUnit = "Piece",
                calculatedGrams = 40f,
                calories = 60f,
                protein = 2f,
                carbs = 12f,
                fat = 0.2f,
                fiber = 0.5f
            )
        )
        assertTrue(blankUserResult is MealMutationResult.Error)
    }

    // 6. Null/unknown nutrients distinct from zero + partial totals + neutral excess + unset target
    @Test
    fun testUnknownNutrientsPartialDisclosureNeutralExcessAndUnsetTarget() {
        val date = "2026-05-12"
        val partialItem = MealLogEntity(
            id = "m_partial",
            userId = "u1",
            mealType = "Lunch",
            dateString = date,
            foodName = "Homemade Sabzi",
            portionQuantity = 1f,
            portionUnit = "Katori",
            calculatedGrams = 150f,
            calories = 180f,
            protein = null,
            carbs = null,
            fat = null,
            fiber = null,
            isNutritionPartial = true
        )
        val fullItem = MealLogEntity(
            id = "m_full",
            userId = "u1",
            mealType = "Dinner",
            dateString = date,
            foodName = "Heavy Thali",
            portionQuantity = 1f,
            portionUnit = "Plate",
            calculatedGrams = 500f,
            calories = 2000f,
            protein = 40f,
            carbs = 200f,
            fat = 60f,
            fiber = 15f,
            isNutritionPartial = false
        )

        val containers = listOf(
            com.example.domain.CanonicalMealContainer(null, MealCategory.LUNCH, date, listOf(partialItem)),
            com.example.domain.CanonicalMealContainer(null, MealCategory.DINNER, date, listOf(fullItem))
        )

        // Above target: remaining must be 0 (never negative) and excess must be positive
        val aboveTargetSummary = CanonicalNutritionAggregator.summarizeDay(
            dateString = date,
            containers = containers,
            effectiveCalorieTarget = 2000
        )
        assertEquals(2180f, aboveTargetSummary.totalCalories!!, 0.01f)
        assertEquals(0, aboveTargetSummary.remainingCalories)
        assertEquals(180, aboveTargetSummary.excessCalories)
        assertTrue(aboveTargetSummary.hasPartialNutrients)
        assertEquals(1, aboveTargetSummary.missingNutrientItemCount)

        // Unset / invalid target: remaining, excess, and percent must be null
        val unsetTargetSummary = CanonicalNutritionAggregator.summarizeDay(
            dateString = date,
            containers = containers,
            effectiveCalorieTarget = null
        )
        assertFalse(unsetTargetSummary.hasValidTarget)
        assertNull(unsetTargetSummary.remainingCalories)
        assertNull(unsetTargetSummary.excessCalories)
        assertNull(unsetTargetSummary.percentOfTarget)

        // Recorded zero vs unknown
        val zeroCalItem = MealLogEntity(
            id = "m_zero",
            userId = "u1",
            mealType = "Snacks",
            dateString = date,
            foodName = "Black Coffee (Unsweetened)",
            portionQuantity = 1f,
            portionUnit = "Cup",
            calculatedGrams = 200f,
            calories = 0f,
            protein = 0f,
            carbs = 0f,
            fat = 0f,
            fiber = 0f,
            isNutritionPartial = false
        )
        val zeroContainer = com.example.domain.CanonicalMealContainer(null, MealCategory.SNACKS, date, listOf(zeroCalItem))
        assertTrue(zeroContainer.hasRecord)
        assertTrue(zeroContainer.isRecordedZeroCalories)

        val unknownCalItem = zeroCalItem.copy(id = "m_unk", calories = null, isNutritionPartial = true)
        val unknownContainer = com.example.domain.CanonicalMealContainer(null, MealCategory.SNACKS, date, listOf(unknownCalItem))
        assertTrue(unknownContainer.hasRecord)
        assertFalse(unknownContainer.isRecordedZeroCalories)
        assertNull(unknownContainer.knownCalories)
    }

    // 7. Atomic transaction rollback: failed write leaves confirmed container & totals unchanged
    @Test
    fun testFailedWriteRollsBackAtomicallyLeavingConfirmedTotalsUnchanged() = runBlocking {
        val store = InMemoryCanonicalMealStore()
        val service = CanonicalMealService(store)
        val userId = "user_tx"
        val date = "2026-05-12"

        val ok = service.addItemToCanonicalMeal(
            AddMealItemRequest(
                userId = userId, dateString = date, category = MealCategory.BREAKFAST,
                foodName = "Oats", portionQuantity = 1f, portionUnit = "Bowl",
                calculatedGrams = 150f, calories = 200f, protein = 8f, carbs = 32f, fat = 4f, fiber = 5f
            )
        )
        assertTrue(ok is MealMutationResult.Success)

        // Force failure inside transaction after container revision is bumped
        store.failOnNextItemUpsert = true
        val failed = service.addItemToCanonicalMeal(
            AddMealItemRequest(
                userId = userId, dateString = date, category = MealCategory.BREAKFAST,
                foodName = "Banana", portionQuantity = 1f, portionUnit = "Piece",
                calculatedGrams = 100f, calories = 90f, protein = 1f, carbs = 23f, fat = 0.3f, fiber = 2.6f
            )
        )
        assertTrue(failed is MealMutationResult.Error)

        // Confirmed container revision & calories must remain exactly at pre-failure values
        val after = service.getCanonicalContainer(userId, date, MealCategory.BREAKFAST)
        assertEquals(1L, after.revision)
        assertEquals(1, after.confirmedItems.size)
        assertEquals(200f, after.knownCalories!!, 0.01f)
    }

    // 8. Auditable legacy migration preserves every distinct item and normalizes "Snack" -> "Snacks"
    @Test
    fun testAuditableLegacyMigrationPreservesItemsAndNormalizesSnacks() = runBlocking {
        val store = InMemoryCanonicalMealStore()
        val service = CanonicalMealService(store)
        val userId = "user_mig"
        val date = "2026-05-10"

        val legacyItems = listOf(
            MealLogEntity(
                id = "leg_1", userId = userId, mealType = "Snack", dateString = date,
                foodName = "Almonds", portionQuantity = 10f, portionUnit = "Piece",
                calculatedGrams = 14f, calories = 80f, protein = 3f, carbs = 3f, fat = 7f, fiber = 1.5f,
                createdAt = 1000L, consumedAt = 1000L
            ),
            MealLogEntity(
                id = "leg_2", userId = userId, mealType = "Snacks", dateString = date,
                foodName = "Apple", portionQuantity = 1f, portionUnit = "Piece",
                calculatedGrams = 150f, calories = 78f, protein = 0.4f, carbs = 21f, fat = 0.2f, fiber = 3.6f,
                createdAt = 2000L, consumedAt = 2000L
            ),
            MealLogEntity(
                id = "leg_other_user", userId = "someone_else", mealType = "Snack", dateString = date,
                foodName = "Chips", portionQuantity = 1f, portionUnit = "Pack",
                calculatedGrams = 30f, calories = 160f, protein = 2f, carbs = 15f, fat = 10f, fiber = 1f
            )
        )

        val audit = service.migrateLegacyItemsToCanonicalContainers(userId, legacyItems)
        assertEquals(2, audit.legacyItemCount)
        assertEquals(1, audit.canonicalContainerCount)
        assertEquals(1, audit.normalizedSnackCount)
        assertEquals(listOf("leg_1", "leg_2"), audit.preservedItemIds)

        val snacksContainer = service.getCanonicalContainer(userId, date, MealCategory.SNACKS)
        assertEquals(2, snacksContainer.confirmedItems.size)
        assertEquals(158f, snacksContainer.knownCalories!!, 0.01f)
        assertTrue(snacksContainer.confirmedItems.all { it.mealType == "Snacks" && it.containerId == snacksContainer.container!!.id })
    }

    // 9. Target-history preservation: updating today's goal never alters yesterday's effective target
    @Test
    fun testEffectiveDatedTargetHistoryPreservesHistoricalTargets() {
        val history = listOf(
            TargetHistoryEntity(
                id = "th_1", userId = "u1", effectiveFromDate = "2026-05-01",
                targetCalories = 1800, dailyWaterTargetMl = 2200, dailyStepTarget = 7000
            ),
            TargetHistoryEntity(
                id = "th_2", userId = "u1", effectiveFromDate = "2026-05-12",
                targetCalories = 2100, dailyWaterTargetMl = 3000, dailyStepTarget = 9000
            )
        )
        val profile = UserProfileEntity(
            userId = "u1", targetCalories = 2100, dailyWaterTargetMl = 3000, dailyStepTarget = 9000
        )

        val yesterday = TargetHistoryResolver.resolveForDate("2026-05-11", history, profile)
        assertEquals(1800, yesterday.calorieTarget)
        assertEquals(2200, yesterday.waterTargetMl)
        assertEquals(7000, yesterday.stepTarget)

        val today = TargetHistoryResolver.resolveForDate("2026-05-12", history, profile)
        assertEquals(2100, today.calorieTarget)
        assertEquals(3000, today.waterTargetMl)
        assertEquals(9000, today.stepTarget)
    }

    // 10. Deterministic EatingInsightsEngine priority order & stale/unavailable disclosure
    @Test
    fun testEatingInsightsPriorityOrderAndStaleDisclosure() {
        val date = "2026-05-12"
        val profile = UserProfileEntity(
            userId = "u_ins",
            dietaryPattern = "Vegetarian",
            allergies = "Peanuts",
            targetCalories = 1800,
            dailyWaterTargetMl = 2500
        )
        val items = listOf(
            MealLogEntity(
                id = "i1", userId = "u_ins", mealType = "Lunch", dateString = date,
                foodName = "Peanut Chutney", portionQuantity = 1f, portionUnit = "Katori",
                calculatedGrams = 50f, calories = 250f, protein = 8f, carbs = 10f, fat = 20f, fiber = 2f
            ),
            MealLogEntity(
                id = "i2", userId = "u_ins", mealType = "Dinner", dateString = date,
                foodName = "Chicken Curry", portionQuantity = 1f, portionUnit = "Bowl",
                calculatedGrams = 200f, calories = 400f, protein = 30f, carbs = 10f, fat = 25f, fiber = 1f
            ),
            MealLogEntity(
                id = "i3", userId = "u_ins", mealType = "Snacks", dateString = date,
                foodName = "Homemade Snack", portionQuantity = 1f, portionUnit = "Bowl",
                calculatedGrams = 50f, calories = null, protein = null, carbs = null, fat = null, fiber = null,
                isNutritionPartial = true
            )
        )
        val containers = listOf(
            com.example.domain.CanonicalMealContainer(null, MealCategory.LUNCH, date, listOf(items[0])),
            com.example.domain.CanonicalMealContainer(null, MealCategory.DINNER, date, listOf(items[1])),
            com.example.domain.CanonicalMealContainer(null, MealCategory.SNACKS, date, listOf(items[2]))
        )

        val report = EatingInsightsEngine.evaluate(
            dateString = date,
            containers = containers,
            profile = profile,
            effectiveTargets = EffectiveTargets(date, 1800, 2500, 8000),
            totalWaterMl = 1000,
            isStale = true,
            refreshFailed = true
        )

        assertNotNull(report.primaryFinding)
        assertEquals(InsightPriority.RESTRICTION_CONFLICT, report.primaryFinding!!.priority)
        assertTrue(report.primaryFinding!!.titleEn.contains("Peanuts"))

        val priorities = report.allFindings.map { it.priority }
        assertEquals(priorities.sortedBy { it.rank }, priorities)
        assertTrue(priorities.contains(InsightPriority.DIETARY_PATTERN_CONFLICT))
        assertTrue(priorities.contains(InsightPriority.TARGET_COMPARISON))
        assertTrue(priorities.contains(InsightPriority.OPTIONAL_SUGGESTION))
        assertTrue(report.isStale)
        assertTrue(report.isUnavailable)
        assertNotNull(report.statusNoteEn)
    }

    // 11. RestrictionNormalizer synonym deduplication & ambiguous legacy label detection
    @Test
    fun testRestrictionNormalizerDeduplicationAndAmbiguousDetection() {
        assertEquals("Peanuts", RestrictionNormalizer.canonicalLabel("Groundnut"))
        assertEquals("Dairy", RestrictionNormalizer.canonicalLabel("milk"))

        val parsed = RestrictionNormalizer.parseAndNormalize(
            rawAllergies = "groundnut, Peanuts, Seafood, milk",
            rawExclusions = "Dairy, Onion, Nuts"
        )
        // Groundnut + Peanuts deduplicated; Seafood & Nuts flagged as ambiguous; Dairy not duplicated into exclusions
        assertEquals(listOf("Peanuts", "Dairy"), parsed.confirmedAllergies)
        assertEquals(listOf("Onion"), parsed.voluntaryExclusions)
        assertEquals(listOf("Seafood", "Nuts"), parsed.ambiguousItemsNeedingClassification)
    }

    // 12. Strict RecipeRecommendationEngine.isPantryReady & FoodFitEngine 3-state fail-closed verdict
    @Test
    fun testStrictPantryReadyAndFoodFitFailClosedOnMissingNutrition() {
        val recipe = RecipeEntity(
            recipeId = "rec_test",
            name = "Simple Moong Dal",
            regionalCuisine = "North Indian",
            mealType = "Lunch",
            ingredients = "1 cup Moong Dal|1/2 tsp Turmeric|Salt",
            ingredientNames = "Moong Dal,Turmeric,Salt",
            cookware = "Pot",
            prepTimeMinutes = 5,
            cookTimeMinutes = 15,
            instructions = "Boil and season",
            servingSize = "1 bowl (200g)",
            caloriesPerServing = 150f,
            proteinPerServing = 9f,
            carbsPerServing = 24f,
            fatPerServing = 1.5f,
            fiberPerServing = 4f,
            dietaryTags = "Vegetarian,Vegan",
            allergenTags = "",
            spiceLevel = "Mild"
        )

        // Empty pantry must NEVER be marked pantry-ready
        val emptyPantryProfile = UserProfileEntity(userId = "u_p1", dietaryPattern = "Vegetarian", confirmedPantry = "")
        val emptyEval = RecipeRecommendationEngine.evaluateRecipe(recipe, emptyPantryProfile)
        assertFalse(emptyEval.hasConfirmedPantry)
        assertFalse(emptyEval.isPantryReady)
        assertEquals(3, emptyEval.unknownPantryIngredients.size)

        // Partial pantry must NOT be marked pantry-ready
        val partialPantryProfile = UserProfileEntity(userId = "u_p2", dietaryPattern = "Vegetarian", confirmedPantry = "Moong Dal,Salt")
        val partialEval = RecipeRecommendationEngine.evaluateRecipe(recipe, partialPantryProfile)
        assertTrue(partialEval.hasConfirmedPantry)
        assertFalse(partialEval.isPantryReady)
        assertEquals(listOf("Turmeric"), partialEval.missingPantryIngredients)

        // Complete pantry marks pantry-ready
        val fullPantryProfile = UserProfileEntity(userId = "u_p3", dietaryPattern = "Vegetarian", confirmedPantry = "Moong Dal,Turmeric,Salt")
        val fullEval = RecipeRecommendationEngine.evaluateRecipe(recipe, fullPantryProfile)
        assertTrue(fullEval.isPantryReady)

        // FoodFitEngine 3-state fail-closed verdict on missing nutrition
        val incompleteFood = FoodEntity(
            foodId = "food_inc",
            name = "Regional Curry",
            regionalNames = "",
            category = "Main",
            caloriesPer100g = null,
            proteinPer100g = null,
            carbsPer100g = null,
            fatPer100g = null,
            fiberPer100g = null,
            defaultUnit = "Katori",
            gramsPerDefaultUnit = 150f,
            preparationState = "Cooked",
            allergenTags = "",
            dietaryTags = "Vegetarian"
        )
        val assessment = FoodFitEngine.assessFood(incompleteFood, emptyPantryProfile)
        assertEquals(FitVerdict.COULD_ADJUST, assessment.verdict)
        assertTrue(assessment.hasInsufficientData)
        assertEquals("Needs review / insufficient data", FoodFitEngine.verdictStatusLabel(assessment.verdict, isHindi = false))
    }

    // 13. MealTrendAnalyzer eligible-day denominators, Understand My Meals coverage, & strict input validation
    @Test
    fun testTrendEligibleDayDenominatorAndInputValidator() {
        val dates = listOf("2026-05-06", "2026-05-07", "2026-05-08", "2026-05-09", "2026-05-10", "2026-05-11", "2026-05-12")
        val profile = UserProfileEntity(userId = "u_tr", targetCalories = 2000, dailyWaterTargetMl = 2500, dailyStepTarget = 8000)

        // Only 2 of 7 days have meal logs (1500 and 2100 kcal -> average must be 1800, NOT 3600/7)
        val meals = listOf(
            MealLogEntity(
                id = "t1", userId = "u_tr", mealType = "Lunch", dateString = "2026-05-10",
                foodName = "Thali", portionQuantity = 1f, portionUnit = "Plate",
                calculatedGrams = 400f, calories = 1500f, protein = 40f, carbs = 180f, fat = 50f, fiber = 12f
            ),
            MealLogEntity(
                id = "t2", userId = "u_tr", mealType = "Dinner", dateString = "2026-05-12",
                foodName = "Biryani", portionQuantity = 1f, portionUnit = "Plate",
                calculatedGrams = 450f, calories = 2100f, protein = 50f, carbs = 220f, fat = 70f, fiber = 8f
            )
        )
        val water = listOf(
            WaterLogEntity(id = "w1", userId = "u_tr", dateString = "2026-05-12", amountMl = 2000)
        )
        val steps = listOf(
            ActivityLogEntity(id = "a1", userId = "u_tr", dateString = "2026-05-11", steps = 6000),
            ActivityLogEntity(id = "a2", userId = "u_tr", dateString = "2026-05-12", steps = 10000)
        )

        val summary = MealTrendAnalyzer.buildSevenDaySummary(
            dates = dates,
            todayDate = "2026-05-12",
            mealLogs = meals,
            waterLogs = water,
            activityLogs = steps,
            targetHistory = emptyList(),
            profile = profile,
            language = AppLanguage.ENGLISH
        )

        assertEquals(2, summary.recordedCalorieDays)
        assertEquals(1800f, summary.averageCaloriesAcrossRecordedDays!!, 0.01f)
        assertEquals(1, summary.recordedWaterDays)
        assertEquals(2000, summary.averageWaterAcrossRecordedDays)
        assertEquals(2, summary.recordedStepDays)
        assertEquals(8000, summary.averageStepsAcrossRecordedDays)

        val report = MealTrendAnalyzer.analyzeConfirmedMeals(
            range = MealAnalysisRange.LAST_7_DAYS,
            dates = dates,
            mealLogs = meals,
            waterLogs = water,
            targetHistory = emptyList(),
            profile = profile
        )
        assertEquals(2, report.recordedDaysCount)
        assertEquals(7, report.totalDaysInRange)
        assertTrue(report.dataCoverageNoteEn.contains("2 of 7"))

        // Input validation rejects blank, nonnumeric, zero, negative, and out-of-range inputs
        assertTrue(MealInputValidator.validatePortionQuantity("", "Katori") is PortionValidationResult.Invalid)
        assertTrue(MealInputValidator.validatePortionQuantity("abc", "Katori") is PortionValidationResult.Invalid)
        assertTrue(MealInputValidator.validatePortionQuantity("0", "Katori") is PortionValidationResult.Invalid)
        assertTrue(MealInputValidator.validatePortionQuantity("-2", "Katori") is PortionValidationResult.Invalid)
        assertTrue(MealInputValidator.validatePortionQuantity("999", "Katori") is PortionValidationResult.Invalid)
        assertTrue(MealInputValidator.validatePortionQuantity("1.5", "Katori") is PortionValidationResult.Valid)

        val (_, targetErr) = MealInputValidator.validatePositiveIntTarget("99999", 800, 6000, "Calorie target", "लक्ष्य")
        assertNotNull(targetErr)
        val (validTarget, noErr) = MealInputValidator.validatePositiveIntTarget("2000", 800, 6000, "Calorie target", "लक्ष्य")
        assertEquals(2000, validTarget)
        assertNull(noErr)

        // Preloaded data check remains intact
        assertTrue(PreloadedData.foods.isNotEmpty())
    }
}
