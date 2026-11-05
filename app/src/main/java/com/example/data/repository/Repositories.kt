package com.example.data.repository

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.FoodEntity
import com.example.data.local.entity.MealLogEntity
import com.example.data.local.entity.RecipeEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WaterLogEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.security.MessageDigest
import java.util.UUID

sealed class AuthResult {
    data class Success(val user: UserEntity) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class AuthRepository(
    private val database: AppDatabase,
    context: Context
) {
    private val prefs = context.getSharedPreferences("mindful_diet_auth", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_ACTIVE_USER_ID = "active_user_id"
    }

    fun getActiveUserId(): String? {
        return prefs.getString(KEY_ACTIVE_USER_ID, null)
    }

    fun setActiveUserId(userId: String?) {
        prefs.edit().apply {
            if (userId != null) putString(KEY_ACTIVE_USER_ID, userId) else remove(KEY_ACTIVE_USER_ID)
            apply()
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

        val existingUser = database.userDao().getUserByEmail(trimmedEmail)
        if (existingUser != null) {
            return AuthResult.Error("An account with this email already exists.")
        }

        val userId = UUID.randomUUID().toString()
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
        setActiveUserId(userId)

        return AuthResult.Success(user)
    }

    suspend fun login(email: String, password: String): AuthResult {
        val trimmedEmail = email.trim().lowercase()
        if (trimmedEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            return AuthResult.Error("Please enter a valid email address.")
        }
        if (password.isEmpty()) {
            return AuthResult.Error("Please enter your password.")
        }

        val user = database.userDao().getUserByEmail(trimmedEmail)
            ?: return AuthResult.Error("No account found with this email.")

        if (user.passwordHash != hashPassword(password)) {
            return AuthResult.Error("Incorrect password. Please try again.")
        }

        setActiveUserId(user.id)
        return AuthResult.Success(user)
    }

    suspend fun requestPasswordReset(email: String): Pair<Boolean, String> {
        val trimmed = email.trim().lowercase()
        if (trimmed.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
            return Pair(false, "Please enter a valid email address.")
        }
        val user = database.userDao().getUserByEmail(trimmed)
        return if (user != null) {
            Pair(true, "Password reset instructions have been dispatched to $trimmed.")
        } else {
            Pair(false, "No account found registered under $trimmed.")
        }
    }

    suspend fun changePassword(userId: String, oldPass: String, newPass: String): Pair<Boolean, String> {
        if (newPass.length < 8) {
            return Pair(false, "New password must be at least 8 characters.")
        }
        val user = database.userDao().getUserById(userId) ?: return Pair(false, "User not found.")
        if (user.passwordHash != hashPassword(oldPass)) {
            return Pair(false, "Current password does not match.")
        }
        database.userDao().updatePassword(userId, hashPassword(newPass))
        return Pair(true, "Password updated successfully.")
    }

    suspend fun deleteAccount(userId: String) {
        database.activityLogDao().deleteAllActivityLogsForUser(userId)
        database.waterLogDao().deleteAllWaterLogsForUser(userId)
        database.mealLogDao().deleteAllMealLogsForUser(userId)
        database.userProfileDao().deleteProfile(userId)
        database.userDao().deleteUser(userId)
        setActiveUserId(null)
    }

    fun logout() {
        setActiveUserId(null)
    }

    suspend fun getUser(userId: String): UserEntity? {
        return database.userDao().getUserById(userId)
    }
}

class MindfulDietRepository(
    private val database: AppDatabase,
    private val firestoreSync: com.example.data.cloud.FirestoreSyncManager? = null
) {
    // PROFILE
    fun getProfileFlow(userId: String?): Flow<UserProfileEntity?> {
        return if (userId != null) database.userProfileDao().getProfileFlow(userId) else flowOf(null)
    }

    suspend fun getProfile(userId: String): UserProfileEntity? {
        return database.userProfileDao().getProfile(userId)
    }

    suspend fun updateProfile(profile: UserProfileEntity) {
        database.userProfileDao().insertOrUpdateProfile(profile)
        firestoreSync?.syncUserProfile(profile)
    }

    // FOODS & RECIPES
    fun getAllFoodsFlow(): Flow<List<FoodEntity>> = database.foodDao().getAllFoodsFlow()
    fun getAllRecipesFlow(): Flow<List<RecipeEntity>> = database.recipeDao().getAllRecipesFlow()

    suspend fun searchFoods(query: String): List<FoodEntity> = database.foodDao().searchFoods(query)

    // MEAL LOGGING
    fun getMealLogsForDateFlow(userId: String, date: String): Flow<List<MealLogEntity>> =
        database.mealLogDao().getMealLogsForDateFlow(userId, date)

    fun getRecentMealLogsFlow(userId: String): Flow<List<MealLogEntity>> =
        database.mealLogDao().getRecentMealLogsFlow(userId)

    suspend fun logMeal(mealLog: MealLogEntity): Boolean {
        // Prevent duplicate meal entries for identical meal type and food on the same day
        val existing = database.mealLogDao().findExistingMeal(mealLog.userId, mealLog.dateString, mealLog.mealType, mealLog.foodName)
        return if (existing != null && existing.id != mealLog.id) {
            // Update portion of existing meal
            val newPortion = existing.portionQuantity + mealLog.portionQuantity
            val ratio = if (existing.portionQuantity > 0f) newPortion / existing.portionQuantity else 1f
            val updated = existing.copy(
                portionQuantity = newPortion,
                calculatedGrams = existing.calculatedGrams * ratio,
                calories = existing.calories?.times(ratio),
                protein = existing.protein?.times(ratio),
                carbs = existing.carbs?.times(ratio),
                fat = existing.fat?.times(ratio),
                fiber = existing.fiber?.times(ratio)
            )
            database.mealLogDao().updateMealLog(updated)
            firestoreSync?.syncMealLog(updated)
            true
        } else {
            database.mealLogDao().insertMealLog(mealLog)
            firestoreSync?.syncMealLog(mealLog)
            true
        }
    }

    suspend fun updateMeal(mealLog: MealLogEntity) {
        database.mealLogDao().updateMealLog(mealLog)
        firestoreSync?.syncMealLog(mealLog)
    }

    suspend fun deleteMeal(mealLog: MealLogEntity) {
        database.mealLogDao().deleteMealLog(mealLog)
        firestoreSync?.deleteMealLog(mealLog.id)
    }

    suspend fun deleteMealById(id: String, userId: String) {
        database.mealLogDao().deleteMealLogById(id, userId)
        firestoreSync?.deleteMealLog(id)
    }

    suspend fun getMealLogsBetweenDates(userId: String, startDate: String, endDate: String): List<MealLogEntity> {
        return database.mealLogDao().getMealLogsBetweenDates(userId, startDate, endDate)
    }

    // WATER
    fun getWaterLogsForDateFlow(userId: String, date: String): Flow<List<WaterLogEntity>> =
        database.waterLogDao().getWaterLogsForDateFlow(userId, date)

    suspend fun logWater(waterLog: WaterLogEntity) {
        database.waterLogDao().insertWaterLog(waterLog)
        firestoreSync?.syncWaterLog(waterLog)
    }

    suspend fun deleteWaterLog(id: String, userId: String) {
        database.waterLogDao().deleteWaterLogById(id, userId)
        firestoreSync?.deleteWaterLog(id)
    }

    suspend fun getWaterLogsBetweenDates(userId: String, startDate: String, endDate: String): List<WaterLogEntity> {
        return database.waterLogDao().getWaterLogsBetweenDates(userId, startDate, endDate)
    }

    // ACTIVITY / STEPS
    fun getActivityLogForDateFlow(userId: String, date: String): Flow<ActivityLogEntity?> =
        database.activityLogDao().getActivityLogForDateFlow(userId, date)

    suspend fun logSteps(userId: String, date: String, steps: Int) {
        val existing = database.activityLogDao().getActivityLogForDate(userId, date)
        val entity = if (existing != null) {
            existing.copy(steps = steps)
        } else {
            ActivityLogEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                dateString = date,
                steps = steps
            )
        }
        database.activityLogDao().insertOrUpdateActivityLog(entity)
        firestoreSync?.syncActivityLog(entity)
    }

    suspend fun getActivityLogsBetweenDates(userId: String, startDate: String, endDate: String): List<ActivityLogEntity> {
        return database.activityLogDao().getActivityLogsBetweenDates(userId, startDate, endDate)
    }
}
