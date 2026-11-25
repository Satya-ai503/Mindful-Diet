package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.ActivityLogDao
import com.example.data.local.dao.FeedbackDao
import com.example.data.local.dao.FoodDao
import com.example.data.local.dao.MealContainerDao
import com.example.data.local.dao.MealLogDao
import com.example.data.local.dao.RecipeDao
import com.example.data.local.dao.TargetHistoryDao
import com.example.data.local.dao.UserDao
import com.example.data.local.dao.UserProfileDao
import com.example.data.local.dao.WaterLogDao
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.FeedbackEntity
import com.example.data.local.entity.FoodEntity
import com.example.data.local.entity.MealContainerEntity
import com.example.data.local.entity.MealLogEntity
import com.example.data.local.entity.RecipeEntity
import com.example.data.local.entity.TargetHistoryEntity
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
        MealContainerEntity::class,
        MealLogEntity::class,
        TargetHistoryEntity::class,
        WaterLogEntity::class,
        ActivityLogEntity::class,
        FeedbackEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun foodDao(): FoodDao
    abstract fun recipeDao(): RecipeDao
    abstract fun mealContainerDao(): MealContainerDao
    abstract fun mealLogDao(): MealLogDao
    abstract fun targetHistoryDao(): TargetHistoryDao
    abstract fun waterLogDao(): WaterLogDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun feedbackDao(): FeedbackDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Auditable, lossless migration from v2 to v3:
         * - Creates canonical `meal_containers` with unique index on (userId, dateString, category)
         * - Creates `target_history` with unique index on (userId, effectiveFromDate)
         * - Adds provenance/idempotency/revision columns to `meal_logs` and themeMode/revision to `user_profiles`
         * - Normalizes legacy "Snack" mealType to "Snacks" and assigns every legacy meal_log row to
         *   its canonical container WITHOUT discarding or merging distinct consumed items.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `meal_containers` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `dateString` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `revision` INTEGER NOT NULL DEFAULT 1,
                        `createdAt` INTEGER NOT NULL DEFAULT 0,
                        `updatedAt` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_meal_containers_userId_dateString_category` ON `meal_containers` (`userId`, `dateString`, `category`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `target_history` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `effectiveFromDate` TEXT NOT NULL,
                        `targetCalories` INTEGER,
                        `dailyWaterTargetMl` INTEGER,
                        `dailyStepTarget` INTEGER,
                        `createdAt` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_target_history_userId_effectiveFromDate` ON `target_history` (`userId`, `effectiveFromDate`)"
                )

                // Extend user_profiles safely
                db.execSQL("ALTER TABLE `user_profiles` ADD COLUMN `themeMode` TEXT NOT NULL DEFAULT 'system'")
                db.execSQL("ALTER TABLE `user_profiles` ADD COLUMN `profileRevision` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("UPDATE `user_profiles` SET `themeMode` = CASE WHEN `darkModeTheme` = 1 THEN 'dark' ELSE 'light' END")

                // Extend meal_logs safely
                db.execSQL("ALTER TABLE `meal_logs` ADD COLUMN `containerId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `meal_logs` ADD COLUMN `consumedAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `meal_logs` ADD COLUMN `nutritionSource` TEXT NOT NULL DEFAULT 'ICMR/IFCT'")
                db.execSQL("ALTER TABLE `meal_logs` ADD COLUMN `servingBasis` TEXT NOT NULL DEFAULT 'per serving'")
                db.execSQL("ALTER TABLE `meal_logs` ADD COLUMN `isNutritionPartial` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `meal_logs` ADD COLUMN `clientMutationId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `meal_logs` ADD COLUMN `containerRevision` INTEGER NOT NULL DEFAULT 1")

                db.execSQL("CREATE INDEX IF NOT EXISTS `index_meal_logs_containerId` ON `meal_logs` (`containerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_meal_logs_userId_dateString` ON `meal_logs` (`userId`, `dateString`)")

                // Preserve timestamps and normalize legacy "Snack" category -> "Snacks"
                db.execSQL("UPDATE `meal_logs` SET `consumedAt` = `createdAt` WHERE `consumedAt` = 0")
                db.execSQL("UPDATE `meal_logs` SET `mealType` = 'Snacks' WHERE LOWER(`mealType`) IN ('snack', 'snacks')")
                db.execSQL(
                    "UPDATE `meal_logs` SET `isNutritionPartial` = 1 WHERE `calories` IS NULL OR `protein` IS NULL OR `carbs` IS NULL OR `fat` IS NULL"
                )

                // Create one canonical container per existing (userId, dateString, mealType)
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `meal_containers` (`id`, `userId`, `dateString`, `category`, `revision`, `createdAt`, `updatedAt`)
                    SELECT
                        'mc_' || `userId` || '_' || `dateString` || '_' || LOWER(`mealType`),
                        `userId`,
                        `dateString`,
                        `mealType`,
                        1,
                        MIN(`createdAt`),
                        MAX(`createdAt`)
                    FROM `meal_logs`
                    GROUP BY `userId`, `dateString`, `mealType`
                    """.trimIndent()
                )

                // Link every preserved legacy item to its canonical container
                db.execSQL(
                    "UPDATE `meal_logs` SET `containerId` = 'mc_' || `userId` || '_' || `dateString` || '_' || LOWER(`mealType`)"
                )

                // Seed initial effective-date target history from existing user profiles
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `target_history` (`id`, `userId`, `effectiveFromDate`, `targetCalories`, `dailyWaterTargetMl`, `dailyStepTarget`, `createdAt`)
                    SELECT
                        'th_' || `userId` || '_1970-01-01',
                        `userId`,
                        '1970-01-01',
                        `targetCalories`,
                        `dailyWaterTargetMl`,
                        `dailyStepTarget`,
                        0
                    FROM `user_profiles`
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context, coroutineScope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mindful_diet.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigrationOnDowngrade(true)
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
