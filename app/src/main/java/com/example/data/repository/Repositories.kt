package com.example.data.repository

import android.content.Context
import com.example.data.cloud.FirestoreSyncManager
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.FeedbackEntity
import com.example.data.local.entity.FoodEntity
import com.example.data.local.entity.MealLogEntity
import com.example.data.local.entity.RecipeEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WaterLogEntity
import com.example.util.FirebaseInitializer
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import androidx.core.content.edit
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID

sealed class AuthResult {
    data class Success(val user: UserEntity) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class AuthRepository(
    private val database: AppDatabase,
    private val syncManager: FirestoreSyncManager,
    private val context: Context
) {
    private val prefs = context.getSharedPreferences("mindful_diet_auth", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_ACTIVE_USER_ID = "active_user_id"
    }

    private fun getFirebaseAuth(): FirebaseAuth {
        FirebaseInitializer.ensureInitialized(context)
        return FirebaseAuth.getInstance()
    }

    fun getActiveUserId(): String? {
        val firebaseUid = try {
            getFirebaseAuth().currentUser?.uid
        } catch (_: Exception) {
            null
        }
        return firebaseUid ?: prefs.getString(KEY_ACTIVE_USER_ID, null)
    }

    fun setActiveUserId(userId: String?) {
        prefs.edit {
            if (userId != null) putString(KEY_ACTIVE_USER_ID, userId) else remove(KEY_ACTIVE_USER_ID)
        }
    }

    private fun hashPassword(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    suspend fun register(fullName: String, email: String, password: String, confirmPass: String): AuthResult {
        val trimmedEmail = email.trim().lowercase()
        val trimmedName = fullName.trim()

        if (trimmedName.isEmpty()) {
            return AuthResult.Error("Please enter your full name.")
        }
        if (trimmedEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            return AuthResult.Error("Please enter a valid email address.")
        }
        if (password.length < 8) {
            return AuthResult.Error("Password must be at least 8 characters.")
        }
        if (password != confirmPass) {
            return AuthResult.Error("Passwords do not match.")
        }

        return try {
            val auth = getFirebaseAuth()
            val authResult = auth.createUserWithEmailAndPassword(trimmedEmail, password).await()
            val firebaseUser = authResult.user
                ?: return AuthResult.Error("Unable to create user session in Firebase.")

            try {
                val profileUpdate = UserProfileChangeRequest.Builder()
                    .setDisplayName(trimmedName)
                    .build()
                firebaseUser.updateProfile(profileUpdate).await()
            } catch (_: Exception) {
                // Non-fatal if display name update fails
            }

            val userId = firebaseUser.uid
            val user = UserEntity(
                id = userId,
                email = trimmedEmail,
                fullName = trimmedName,
                passwordHash = hashPassword(password)
            )
            database.userDao().insertUser(user)

            // Create initial default profile
            val profile = UserProfileEntity(
                userId = userId,
                goals = "Balanced eating,Healthy eating habits",
                dietaryPattern = "Vegetarian",
                regionalPreferences = "North Indian,South Indian",
                spiceLevel = "Medium",
                confirmedEquipment = "Kadai,Tawa,Pressure Cooker",
                confirmedPantry = "Atta,Rice,Moong Dal,Turmeric,Ghee,Mustard Oil,Salt",
                dailyStepTarget = 8000,
                dailyWaterTargetMl = 2500,
                isOnboarded = false
            )
            database.userProfileDao().insertOrUpdateProfile(profile)
            
            // Sync user account and profile to Cloud Firestore
            syncManager.syncUser(user)
            syncManager.syncUserProfile(profile)

            setActiveUserId(userId)
            AuthResult.Success(user)
        } catch (e: FirebaseAuthUserCollisionException) {
            AuthResult.Error("An account with this email already exists in Firebase.")
        } catch (e: FirebaseAuthWeakPasswordException) {
            AuthResult.Error("Password is too weak: ${e.reason ?: "use at least 8 characters."}")
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            AuthResult.Error("Please enter a valid email address format.")
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: e.message ?: "Authentication failed."
            if (msg.contains("operation is not allowed", ignoreCase = true) || msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true)) {
                AuthResult.Error("Email/Password provider is not enabled in Firebase Console. Please enable Email/Password under Authentication > Sign-in method, or sign in with Google.")
            } else {
                AuthResult.Error("Firebase registration failed: $msg")
            }
        }
    }

    suspend fun login(email: String, password: String): AuthResult {
        val trimmedEmail = email.trim().lowercase()
        if (trimmedEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            return AuthResult.Error("Please enter a valid email address.")
        }
        if (password.isEmpty()) {
            return AuthResult.Error("Please enter your password.")
        }

        return try {
            val auth = getFirebaseAuth()
            val authResult = auth.signInWithEmailAndPassword(trimmedEmail, password).await()
            val firebaseUser = authResult.user
                ?: return AuthResult.Error("Unable to retrieve Firebase user.")
            val userId = firebaseUser.uid

            // Synchronize all user profile, meals, water, and activity data from Cloud Firestore
            syncManager.pullAllUserDataIntoRoom(userId, database)

            var user = database.userDao().getUserById(userId)
            if (user == null) {
                user = UserEntity(
                    id = userId,
                    email = trimmedEmail,
                    fullName = firebaseUser.displayName ?: trimmedEmail.substringBefore("@"),
                    passwordHash = hashPassword(password)
                )
                database.userDao().insertUser(user)
                syncManager.syncUser(user)
            }

            var profile = database.userProfileDao().getProfile(userId)
            if (profile == null) {
                profile = UserProfileEntity(
                    userId = userId,
                    goals = "Balanced eating,Healthy eating habits",
                    dietaryPattern = "Vegetarian",
                    regionalPreferences = "North Indian,South Indian",
                    spiceLevel = "Medium",
                    confirmedEquipment = "Kadai,Tawa,Pressure Cooker",
                    confirmedPantry = "Atta,Rice,Moong Dal,Turmeric,Ghee,Mustard Oil,Salt",
                    dailyStepTarget = 8000,
                    dailyWaterTargetMl = 2500,
                    isOnboarded = false
                )
                database.userProfileDao().insertOrUpdateProfile(profile)
                syncManager.syncUserProfile(profile)
            }

            setActiveUserId(userId)
            AuthResult.Success(user)
        } catch (e: FirebaseAuthInvalidUserException) {
            AuthResult.Error("No account found registered in Firebase with this email.")
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            AuthResult.Error("Incorrect password or email. Please try again.")
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: e.message ?: "Authentication failed."
            if (msg.contains("operation is not allowed", ignoreCase = true)) {
                AuthResult.Error("Email/Password provider is not enabled in Firebase Console. Please enable Email/Password under Authentication > Sign-in method, or sign in with Google.")
            } else {
                AuthResult.Error("Firebase sign in failed: $msg")
            }
        }
    }

    suspend fun requestPasswordReset(email: String): Pair<Boolean, String> {
        val trimmed = email.trim().lowercase()
        if (trimmed.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
            return Pair(false, "Please enter a valid email address.")
        }
        return try {
            getFirebaseAuth().sendPasswordResetEmail(trimmed).await()
            Pair(true, "Password reset instructions have been dispatched by Firebase to $trimmed.")
        } catch (e: Exception) {
            Pair(false, e.localizedMessage ?: "Failed to send reset email via Firebase.")
        }
    }

    suspend fun changePassword(userId: String, oldPass: String, newPass: String): Pair<Boolean, String> {
        if (oldPass.isBlank()) {
            return Pair(false, "Please enter your current password.")
        }
        if (newPass.length < 8) {
            return Pair(false, "New password must be at least 8 characters.")
        }
        if (oldPass == newPass) {
            return Pair(false, "New password must be different from your current password.")
        }
        return try {
            val currentUser = getFirebaseAuth().currentUser
            if (currentUser != null) {
                currentUser.updatePassword(newPass).await()
            }
            database.userDao().updatePassword(userId, hashPassword(newPass))
            Pair(true, "Password updated successfully in Firebase & local storage.")
        } catch (e: Exception) {
            Pair(false, e.localizedMessage ?: "Failed to update password in Firebase.")
        }
    }

    fun logout() {
        try {
            getFirebaseAuth().signOut()
        } catch (_: Exception) {}
        setActiveUserId(null)
    }

    suspend fun deleteAccount(userId: String) {
        database.activityLogDao().deleteAllActivityLogsForUser(userId)
        database.waterLogDao().deleteAllWaterLogsForUser(userId)
        database.mealLogDao().deleteAllMealLogsForUser(userId)
        database.mealContainerDao().deleteAllContainersForUser(userId)
        database.targetHistoryDao().deleteTargetHistoryForUser(userId)
        database.userProfileDao().deleteProfile(userId)
        database.userDao().deleteUser(userId)
        try {
            getFirebaseAuth().currentUser?.delete()?.await()
        } catch (_: Exception) {}
        setActiveUserId(null)
    }

    suspend fun getUser(userId: String): UserEntity? {
        var user = database.userDao().getUserById(userId)
        val firebaseUser = try { getFirebaseAuth().currentUser } catch (_: Exception) { null }
        if (user == null && firebaseUser != null && firebaseUser.uid == userId) {
            val name = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                ?: firebaseUser.email?.substringBefore("@")?.replace(".", " ")?.split(" ")?.joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
                ?: "Mindful User"
            user = UserEntity(
                id = userId,
                email = firebaseUser.email ?: "",
                fullName = name,
                passwordHash = "FIREBASE_AUTH"
            )
            database.userDao().insertUser(user)
            syncManager.syncUser(user)
        } else if (user != null && firebaseUser != null && firebaseUser.uid == userId) {
            val fbName = firebaseUser.displayName
            if (!fbName.isNullOrBlank() && (user.fullName == "Mindful User" || user.fullName.isBlank())) {
                database.userDao().updateFullName(userId, fbName)
                user = user.copy(fullName = fbName)
                syncManager.syncUser(user)
            }
        }
        return user
    }

    suspend fun updateFullName(userId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            database.userDao().updateFullName(userId, trimmed)
            try {
                val profileUpdate = UserProfileChangeRequest.Builder()
                    .setDisplayName(trimmed)
                    .build()
                getFirebaseAuth().currentUser?.updateProfile(profileUpdate)?.await()
            } catch (_: Exception) {}
            val updatedUser = database.userDao().getUserById(userId)
            if (updatedUser != null) {
                syncManager.syncUser(updatedUser)
            }
        }
    }
}

class RoomCanonicalMealStore(private val database: AppDatabase) : com.example.domain.CanonicalMealStore {
    override suspend fun <T> runInTransaction(block: suspend () -> T): T {
        return database.withTransaction { block() }
    }

    override suspend fun getContainer(userId: String, dateString: String, category: String): com.example.data.local.entity.MealContainerEntity? {
        return database.mealContainerDao().getContainer(userId, dateString, category)
    }

    override suspend fun getContainerById(containerId: String, userId: String): com.example.data.local.entity.MealContainerEntity? {
        return database.mealContainerDao().getContainerById(containerId, userId)
    }

    override suspend fun getContainersForDate(userId: String, dateString: String): List<com.example.data.local.entity.MealContainerEntity> {
        return database.mealContainerDao().getContainersForDate(userId, dateString)
    }

    override suspend fun getContainersBetweenDates(userId: String, startDate: String, endDate: String): List<com.example.data.local.entity.MealContainerEntity> {
        return database.mealContainerDao().getContainersBetweenDates(userId, startDate, endDate)
    }

    override suspend fun upsertContainer(container: com.example.data.local.entity.MealContainerEntity) {
        database.mealContainerDao().upsertContainer(container)
    }

    override suspend fun deleteContainerById(containerId: String, userId: String) {
        database.mealContainerDao().deleteContainerById(containerId, userId)
    }

    override suspend fun getItemsForContainer(containerId: String, userId: String): List<MealLogEntity> {
        return database.mealLogDao().getMealLogsForContainer(containerId, userId)
    }

    override suspend fun getItemsForDate(userId: String, dateString: String): List<MealLogEntity> {
        return database.mealLogDao().getMealLogsForDate(userId, dateString)
    }

    override suspend fun getItemsBetweenDates(userId: String, startDate: String, endDate: String): List<MealLogEntity> {
        return database.mealLogDao().getMealLogsBetweenDates(userId, startDate, endDate)
    }

    override suspend fun getItemById(itemId: String, userId: String): MealLogEntity? {
        return database.mealLogDao().getMealLogById(itemId, userId)
    }

    override suspend fun findItemByMutationId(userId: String, clientMutationId: String): MealLogEntity? {
        return database.mealLogDao().findByClientMutationId(userId, clientMutationId)
    }

    override suspend fun upsertItem(item: MealLogEntity) {
        database.mealLogDao().insertMealLog(item)
    }

    override suspend fun deleteItemById(itemId: String, userId: String) {
        database.mealLogDao().deleteMealLogById(itemId, userId)
    }

    override suspend fun deleteItemsForContainer(containerId: String, userId: String) {
        database.mealLogDao().deleteMealLogsForContainer(containerId, userId)
    }
}

class MindfulDietRepository(
    private val database: AppDatabase,
    private val firestoreSync: com.example.data.cloud.FirestoreSyncManager? = null
) {
    private val waterMutex = kotlinx.coroutines.sync.Mutex()
    private val stepMutex = kotlinx.coroutines.sync.Mutex()
    private val processedWaterMutationIds = mutableSetOf<String>()

    val canonicalMealService = com.example.domain.CanonicalMealService(
        store = RoomCanonicalMealStore(database),
        onAfterCommit = { affectedItems, deletedItemIds ->
            for (item in affectedItems) {
                firestoreSync?.syncMealLog(item)
            }
            for (deletedId in deletedItemIds) {
                firestoreSync?.deleteMealLog(deletedId)
            }
        }
    )

    // PROFILE & TARGET HISTORY
    fun getProfileFlow(userId: String?): Flow<UserProfileEntity?> {
        return if (userId != null) database.userProfileDao().getProfileFlow(userId) else flowOf(null)
    }

    suspend fun getProfile(userId: String): UserProfileEntity? {
        return database.userProfileDao().getProfile(userId)
    }

    suspend fun saveProfileLocal(profile: UserProfileEntity) {
        database.userProfileDao().insertOrUpdateProfile(profile)
    }

    suspend fun recordTargetHistorySnapshot(
        userId: String,
        effectiveFromDate: String,
        targetCalories: Int?,
        dailyWaterTargetMl: Int?,
        dailyStepTarget: Int?
    ) {
        val entry = com.example.data.local.entity.TargetHistoryEntity(
            id = "th_${userId}_$effectiveFromDate",
            userId = userId,
            effectiveFromDate = effectiveFromDate,
            targetCalories = targetCalories,
            dailyWaterTargetMl = dailyWaterTargetMl,
            dailyStepTarget = dailyStepTarget
        )
        database.targetHistoryDao().upsertTargetHistory(entry)
    }

    suspend fun getTargetHistory(userId: String): List<com.example.data.local.entity.TargetHistoryEntity> {
        return database.targetHistoryDao().getTargetHistoryForUser(userId)
    }

    suspend fun syncProfileToCloud(profile: UserProfileEntity): Boolean {
        return firestoreSync?.syncUserProfile(profile) ?: true
    }

    suspend fun updateProfile(profile: UserProfileEntity): Boolean {
        saveProfileLocal(profile)
        return syncProfileToCloud(profile)
    }

    // FOODS & RECIPES
    fun getAllFoodsFlow(): Flow<List<FoodEntity>> = database.foodDao().getAllFoodsFlow()
    fun getAllRecipesFlow(): Flow<List<RecipeEntity>> = database.recipeDao().getAllRecipesFlow()

    suspend fun searchFoods(query: String): List<FoodEntity> = database.foodDao().searchFoods(query)

    // CANONICAL MEAL LOGGING
    fun getMealLogsForDateFlow(userId: String, date: String): Flow<List<MealLogEntity>> =
        database.mealLogDao().getMealLogsForDateFlow(userId, date)

    fun getRecentMealLogsFlow(userId: String): Flow<List<MealLogEntity>> =
        database.mealLogDao().getRecentMealLogsFlow(userId)

    suspend fun getCanonicalDayContainers(userId: String, date: String): List<com.example.domain.CanonicalMealContainer> {
        return canonicalMealService.getCanonicalDayContainers(userId, date)
    }

    suspend fun getCanonicalContainer(
        userId: String,
        date: String,
        category: com.example.domain.MealCategory
    ): com.example.domain.CanonicalMealContainer {
        return canonicalMealService.getCanonicalContainer(userId, date, category)
    }

    suspend fun addItemToCanonicalMeal(request: com.example.domain.AddMealItemRequest): com.example.domain.MealMutationResult {
        return canonicalMealService.addItemToCanonicalMeal(request)
    }

    suspend fun editItemInCanonicalMeal(request: com.example.domain.EditMealItemRequest): com.example.domain.MealMutationResult {
        return canonicalMealService.editItemInCanonicalMeal(request)
    }

    suspend fun removeItemFromCanonicalMeal(userId: String, itemId: String, expectedRevision: Long? = null): com.example.domain.MealMutationResult {
        return canonicalMealService.removeItemFromCanonicalMeal(userId, itemId, expectedRevision)
    }

    suspend fun deleteMealContainer(
        userId: String,
        date: String,
        category: com.example.domain.MealCategory,
        expectedRevision: Long? = null
    ): com.example.domain.MealMutationResult {
        return canonicalMealService.deleteMealContainer(userId, date, category, expectedRevision)
    }

    suspend fun moveMealContainer(
        userId: String,
        sourceDate: String,
        sourceCategory: com.example.domain.MealCategory,
        targetDate: String,
        targetCategory: com.example.domain.MealCategory,
        strategy: com.example.domain.MoveConflictStrategy = com.example.domain.MoveConflictStrategy.ABORT_IF_OCCUPIED,
        expectedSourceRevision: Long? = null
    ): com.example.domain.MoveContainerResult {
        return canonicalMealService.moveMealContainer(
            userId = userId,
            sourceDate = sourceDate,
            sourceCategory = sourceCategory,
            targetDate = targetDate,
            targetCategory = targetCategory,
            strategy = strategy,
            expectedSourceRevision = expectedSourceRevision
        )
    }

    /**
     * Backward-compatible wrapper routing through the single canonical meal container contract.
     */
    suspend fun logMeal(mealLog: MealLogEntity): Boolean {
        val result = canonicalMealService.addItemToCanonicalMeal(
            com.example.domain.AddMealItemRequest(
                userId = mealLog.userId,
                dateString = mealLog.dateString,
                category = com.example.domain.MealCategory.normalize(mealLog.mealType),
                foodName = mealLog.foodName,
                portionQuantity = mealLog.portionQuantity,
                portionUnit = mealLog.portionUnit,
                calculatedGrams = mealLog.calculatedGrams,
                calories = mealLog.calories,
                protein = mealLog.protein,
                carbs = mealLog.carbs,
                fat = mealLog.fat,
                fiber = mealLog.fiber,
                nutritionSource = mealLog.nutritionSource,
                servingBasis = mealLog.servingBasis,
                isNutritionPartial = mealLog.isNutritionPartial,
                consumedAt = mealLog.consumedAt,
                clientMutationId = mealLog.clientMutationId.ifBlank { mealLog.id }
            )
        )
        return result is com.example.domain.MealMutationResult.Success
    }

    suspend fun updateMeal(mealLog: MealLogEntity) {
        canonicalMealService.editItemInCanonicalMeal(
            com.example.domain.EditMealItemRequest(
                userId = mealLog.userId,
                itemId = mealLog.id,
                foodName = mealLog.foodName,
                portionQuantity = mealLog.portionQuantity,
                portionUnit = mealLog.portionUnit,
                calculatedGrams = mealLog.calculatedGrams,
                calories = mealLog.calories,
                protein = mealLog.protein,
                carbs = mealLog.carbs,
                fat = mealLog.fat,
                fiber = mealLog.fiber,
                nutritionSource = mealLog.nutritionSource,
                servingBasis = mealLog.servingBasis,
                isNutritionPartial = mealLog.isNutritionPartial,
                consumedAt = mealLog.consumedAt
            )
        )
    }

    suspend fun deleteMeal(mealLog: MealLogEntity) {
        canonicalMealService.removeItemFromCanonicalMeal(mealLog.userId, mealLog.id)
    }

    suspend fun deleteMealById(id: String, userId: String) {
        canonicalMealService.removeItemFromCanonicalMeal(userId, id)
    }

    suspend fun getMealLogsBetweenDates(userId: String, startDate: String, endDate: String): List<MealLogEntity> {
        return database.mealLogDao().getMealLogsBetweenDates(userId, startDate, endDate)
    }

    // WATER (with idempotency & serialization to prevent double writes on rapid taps/retries)
    fun getWaterLogsForDateFlow(userId: String, date: String): Flow<List<WaterLogEntity>> =
        database.waterLogDao().getWaterLogsForDateFlow(userId, date)

    suspend fun logWater(waterLog: WaterLogEntity, mutationId: String = waterLog.id): Boolean {
        return waterMutex.withLock {
            if (!processedWaterMutationIds.add(mutationId)) {
                return@withLock false
            }
            database.waterLogDao().insertWaterLog(waterLog)
            firestoreSync?.syncWaterLog(waterLog)
            true
        }
    }

    suspend fun deleteWaterLog(id: String, userId: String) {
        waterMutex.withLock {
            database.waterLogDao().deleteWaterLogById(id, userId)
            firestoreSync?.deleteWaterLog(id)
        }
    }

    suspend fun getWaterLogsBetweenDates(userId: String, startDate: String, endDate: String): List<WaterLogEntity> {
        return database.waterLogDao().getWaterLogsBetweenDates(userId, startDate, endDate)
    }

    // ACTIVITY / STEPS (explicit replace vs add semantics)
    fun getActivityLogForDateFlow(userId: String, date: String): Flow<ActivityLogEntity?> =
        database.activityLogDao().getActivityLogForDateFlow(userId, date)

    suspend fun logSteps(
        userId: String,
        date: String,
        stepsValue: Int,
        mode: com.example.domain.StepUpdateMode = com.example.domain.StepUpdateMode.REPLACE_TOTAL
    ): Int {
        return stepMutex.withLock {
            val existing = database.activityLogDao().getActivityLogForDate(userId, date)
            val resolvedSteps = when (mode) {
                com.example.domain.StepUpdateMode.REPLACE_TOTAL -> stepsValue.coerceAtLeast(0)
                com.example.domain.StepUpdateMode.ADD_DELTA -> ((existing?.steps ?: 0) + stepsValue.coerceAtLeast(0)).coerceAtLeast(0)
            }
            val entity = if (existing != null) {
                existing.copy(steps = resolvedSteps)
            } else {
                ActivityLogEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    dateString = date,
                    steps = resolvedSteps
                )
            }
            database.activityLogDao().insertOrUpdateActivityLog(entity)
            firestoreSync?.syncActivityLog(entity)
            resolvedSteps
        }
    }

    suspend fun getActivityLogsBetweenDates(userId: String, startDate: String, endDate: String): List<ActivityLogEntity> {
        return database.activityLogDao().getActivityLogsBetweenDates(userId, startDate, endDate)
    }
}

class FeedbackRepository(
    private val database: AppDatabase,
    private val firestoreSync: FirestoreSyncManager?
) {
    fun getAllFeedbacksFlow(): Flow<List<FeedbackEntity>> =
        database.feedbackDao().getAllFeedbacksFlow()

    fun getUserFeedbacksFlow(userId: String): Flow<List<FeedbackEntity>> =
        database.feedbackDao().getUserFeedbacksFlow(userId)

    suspend fun submitFeedback(feedback: FeedbackEntity) {
        database.feedbackDao().insertFeedback(feedback)
        firestoreSync?.syncFeedback(feedback)
    }

    suspend fun refreshFeedbacksFromCloud() {
        val cloudFeedbacks = firestoreSync?.fetchRecentFeedbacks() ?: emptyList()
        if (cloudFeedbacks.isNotEmpty()) {
            database.feedbackDao().insertAllFeedbacks(cloudFeedbacks)
        }
    }
}
