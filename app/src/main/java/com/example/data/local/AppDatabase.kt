package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.ActivityLogDao
import com.example.data.local.dao.FeedbackDao
import com.example.data.local.dao.FoodDao
import com.example.data.local.dao.MealLogDao
import com.example.data.local.dao.RecipeDao
import com.example.data.local.dao.UserDao
import com.example.data.local.dao.UserProfileDao
import com.example.data.local.dao.WaterLogDao
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.FeedbackEntity
import com.example.data.local.entity.FoodEntity
import com.example.data.local.entity.MealLogEntity
import com.example.data.local.entity.RecipeEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WaterLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        UserProfileEntity::class,
        FoodEntity::class,
        RecipeEntity::class,
        MealLogEntity::class,
        WaterLogEntity::class,
        ActivityLogEntity::class,
        FeedbackEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun foodDao(): FoodDao
    abstract fun recipeDao(): RecipeDao
    abstract fun mealLogDao(): MealLogDao
    abstract fun waterLogDao(): WaterLogDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun feedbackDao(): FeedbackDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, coroutineScope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mindful_diet.db"
                )
                .fallbackToDestructiveMigration(true)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Seed preloaded food database, recipe library, and community feedback
                        coroutineScope.launch(Dispatchers.IO) {
                            val database = getDatabase(context, coroutineScope)
                            database.foodDao().insertAllFoods(PreloadedData.foods)
                            database.recipeDao().insertAllRecipes(PreloadedData.recipes)
                            database.feedbackDao().insertAllFeedbacks(PreloadedData.sampleFeedbacks)
                        }
                    }
                }).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
