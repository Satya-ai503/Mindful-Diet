package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.FeedbackEntity
import com.example.data.local.entity.FoodEntity
import com.example.data.local.entity.MealLogEntity
import com.example.data.local.entity.RecipeEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WaterLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun getUserByIdFlow(userId: String): Flow<UserEntity?>

    @Query("UPDATE users SET fullName = :newName WHERE id = :userId")
    suspend fun updateFullName(userId: String, newName: String)

    @Query("UPDATE users SET passwordHash = :newHash WHERE id = :userId")
    suspend fun updatePassword(userId: String, newHash: String)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUser(userId: String)
}

@Dao
interface UserProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    fun getProfileFlow(userId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getProfile(userId: String): UserProfileEntity?

    @Query("DELETE FROM user_profiles WHERE userId = :userId")
    suspend fun deleteProfile(userId: String)
}

@Dao
interface FoodDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllFoods(foods: List<FoodEntity>)

    @Query("SELECT * FROM foods ORDER BY name ASC")
    fun getAllFoodsFlow(): Flow<List<FoodEntity>>

    @Query("SELECT * FROM foods WHERE name LIKE '%' || :query || '%' OR regionalNames LIKE '%' || :query || '%'")
    suspend fun searchFoods(query: String): List<FoodEntity>

    @Query("SELECT * FROM foods WHERE foodId = :id LIMIT 1")
    suspend fun getFoodById(id: String): FoodEntity?

    @Query("SELECT COUNT(*) FROM foods")
    suspend fun getCount(): Int
}

@Dao
interface RecipeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllRecipes(recipes: List<RecipeEntity>)

    @Query("SELECT * FROM recipes ORDER BY name ASC")
    fun getAllRecipesFlow(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE recipeId = :id LIMIT 1")
    suspend fun getRecipeById(id: String): RecipeEntity?

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun getCount(): Int
}

@Dao
interface MealLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealLog(mealLog: MealLogEntity)

    @Update
    suspend fun updateMealLog(mealLog: MealLogEntity)

    @Delete
    suspend fun deleteMealLog(mealLog: MealLogEntity)

    @Query("DELETE FROM meal_logs WHERE id = :id AND userId = :userId")
    suspend fun deleteMealLogById(id: String, userId: String)

    @Query("SELECT * FROM meal_logs WHERE userId = :userId AND dateString = :date ORDER BY createdAt DESC")
    fun getMealLogsForDateFlow(userId: String, date: String): Flow<List<MealLogEntity>>

    @Query("SELECT * FROM meal_logs WHERE userId = :userId AND dateString = :date ORDER BY createdAt DESC")
    suspend fun getMealLogsForDate(userId: String, date: String): List<MealLogEntity>

    @Query("SELECT * FROM meal_logs WHERE userId = :userId AND dateString >= :startDate AND dateString <= :endDate ORDER BY dateString ASC")
    suspend fun getMealLogsBetweenDates(userId: String, startDate: String, endDate: String): List<MealLogEntity>

    @Query("SELECT * FROM meal_logs WHERE userId = :userId ORDER BY createdAt DESC LIMIT 20")
    fun getRecentMealLogsFlow(userId: String): Flow<List<MealLogEntity>>

    @Query("SELECT * FROM meal_logs WHERE userId = :userId AND dateString = :date AND mealType = :mealType AND foodName = :foodName LIMIT 1")
    suspend fun findExistingMeal(userId: String, date: String, mealType: String, foodName: String): MealLogEntity?

    @Query("DELETE FROM meal_logs WHERE userId = :userId")
    suspend fun deleteAllMealLogsForUser(userId: String)
}

@Dao
interface WaterLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLog(waterLog: WaterLogEntity)

    @Delete
    suspend fun deleteWaterLog(waterLog: WaterLogEntity)

    @Query("DELETE FROM water_logs WHERE id = :id AND userId = :userId")
    suspend fun deleteWaterLogById(id: String, userId: String)

    @Query("SELECT * FROM water_logs WHERE userId = :userId AND dateString = :date ORDER BY createdAt DESC")
    fun getWaterLogsForDateFlow(userId: String, date: String): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs WHERE userId = :userId AND dateString >= :startDate AND dateString <= :endDate ORDER BY dateString ASC")
    suspend fun getWaterLogsBetweenDates(userId: String, startDate: String, endDate: String): List<WaterLogEntity>

    @Query("DELETE FROM water_logs WHERE userId = :userId")
    suspend fun deleteAllWaterLogsForUser(userId: String)
}

@Dao
interface ActivityLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateActivityLog(activityLog: ActivityLogEntity)

    @Delete
    suspend fun deleteActivityLog(activityLog: ActivityLogEntity)

    @Query("SELECT * FROM activity_logs WHERE userId = :userId AND dateString = :date LIMIT 1")
    fun getActivityLogForDateFlow(userId: String, date: String): Flow<ActivityLogEntity?>

    @Query("SELECT * FROM activity_logs WHERE userId = :userId AND dateString = :date LIMIT 1")
    suspend fun getActivityLogForDate(userId: String, date: String): ActivityLogEntity?

    @Query("SELECT * FROM activity_logs WHERE userId = :userId AND dateString >= :startDate AND dateString <= :endDate ORDER BY dateString ASC")
    suspend fun getActivityLogsBetweenDates(userId: String, startDate: String, endDate: String): List<ActivityLogEntity>

    @Query("DELETE FROM activity_logs WHERE userId = :userId")
    suspend fun deleteAllActivityLogsForUser(userId: String)
}

@Dao
interface FeedbackDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(feedback: FeedbackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllFeedbacks(feedbacks: List<FeedbackEntity>)

    @Query("SELECT * FROM user_feedbacks ORDER BY timestamp DESC")
    fun getAllFeedbacksFlow(): Flow<List<FeedbackEntity>>

    @Query("SELECT * FROM user_feedbacks WHERE userId = :userId ORDER BY timestamp DESC")
    fun getUserFeedbacksFlow(userId: String): Flow<List<FeedbackEntity>>

    @Query("SELECT * FROM user_feedbacks ORDER BY timestamp DESC")
    suspend fun getAllFeedbacks(): List<FeedbackEntity>

    @Query("DELETE FROM user_feedbacks WHERE id = :id")
    suspend fun deleteFeedback(id: String)
}
