package com.example.data.cloud

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.FeedbackEntity
import com.example.data.local.entity.MealLogEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WaterLogEntity
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class FirestoreSyncManager(private val context: Context) {

    private val db: FirebaseFirestore by lazy {
        com.example.util.FirebaseInitializer.ensureInitialized(context)
        val databaseId = try {
            context.getString(R.string.firestore_database_id)
        } catch (_: Exception) {
            "ai-studio-android-mindfuld-ca05cb75-aa84-48fd-9cac-d5ff09f0df4a"
        }
        FirebaseFirestore.getInstance(databaseId)
    }

    suspend fun syncUser(user: UserEntity) {
        try {
            val docRef = db.collection("users").document(user.id)
            val data = mapOf(
                "uid" to user.id,
                "fullName" to user.fullName,
                "email" to user.email,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(data, SetOptions.merge()).await()
            if (com.example.BuildConfig.DEBUG) {
                Log.d("FirestoreSync", "Successfully synced user account document to Firestore")
            }
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Offline or failed to sync user document: ${e.message}")
        }
    }

    suspend fun syncUserProfile(profile: UserProfileEntity): Boolean {
        return try {
            val docRef = db.collection("userProfiles").document(profile.userId)
            val data = mapOf(
                "uid" to profile.userId,
                "goals" to profile.goals,
                "dietaryPattern" to profile.dietaryPattern,
                "regionalPreferences" to profile.regionalPreferences,
                "spiceLevel" to profile.spiceLevel,
                "age" to profile.age,
                "heightCm" to profile.heightCm,
                "weightKg" to profile.weightKg,
                "activityLevel" to profile.activityLevel,
                "allergies" to profile.allergies,
                "exclusions" to profile.exclusions,
                "confirmedPantry" to profile.confirmedPantry,
                "confirmedEquipment" to profile.confirmedEquipment,
                "waterTarget" to profile.dailyWaterTargetMl,
                "stepTarget" to profile.dailyStepTarget,
                "targetCalories" to profile.targetCalories,
                "darkModeTheme" to profile.darkModeTheme,
                "highContrastTheme" to profile.highContrastTheme,
                "themeMode" to profile.themeMode,
                "profileRevision" to profile.profileRevision,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(data, SetOptions.merge()).await()
            if (com.example.BuildConfig.DEBUG) {
                Log.d("FirestoreSync", "Successfully synced user profile to Firestore")
            }
            true
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Offline or failed to sync user profile: ${e.message}")
            false
        }
    }

    suspend fun syncMealLog(meal: MealLogEntity) {
        try {
            val docRef = db.collection("mealLogs").document(meal.id)
            val data = mapOf(
                "logId" to meal.id,
                "uid" to meal.userId,
                "mealType" to com.example.domain.MealCategory.normalizeStorageName(meal.mealType),
                "dateString" to meal.dateString,
                "foodName" to meal.foodName,
                "portionQuantity" to meal.portionQuantity,
                "portionUnit" to meal.portionUnit,
                "calculatedGrams" to meal.calculatedGrams,
                "calories" to meal.calories,
                "protein" to meal.protein,
                "carbs" to meal.carbs,
                "fat" to meal.fat,
                "fiber" to meal.fiber,
                "confirmed" to meal.isConfirmed,
                "containerId" to meal.containerId,
                "consumedAt" to meal.consumedAt,
                "nutritionSource" to meal.nutritionSource,
                "servingBasis" to meal.servingBasis,
                "isNutritionPartial" to meal.isNutritionPartial,
                "clientMutationId" to meal.clientMutationId,
                "containerRevision" to meal.containerRevision,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(data, SetOptions.merge()).await()
            if (com.example.BuildConfig.DEBUG) {
                Log.d("FirestoreSync", "Synced meal log ${meal.id} to Firestore")
            }
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Offline or failed to sync meal log: ${e.message}")
        }
    }

    suspend fun deleteMealLog(mealId: String) {
        try {
            db.collection("mealLogs").document(mealId).delete().await()
            if (com.example.BuildConfig.DEBUG) {
                Log.d("FirestoreSync", "Deleted meal log $mealId from Firestore")
            }
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Failed to delete meal log from Firestore: ${e.message}")
        }
    }

    suspend fun syncWaterLog(water: WaterLogEntity) {
        try {
            val docRef = db.collection("waterLogs").document(water.id)
            val data = mapOf(
                "logId" to water.id,
                "uid" to water.userId,
                "dateString" to water.dateString,
                "amount" to water.amountMl,
                "unit" to "ml",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(data, SetOptions.merge()).await()
            if (com.example.BuildConfig.DEBUG) {
                Log.d("FirestoreSync", "Synced water log ${water.id} to Firestore")
            }
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Offline or failed to sync water log: ${e.message}")
        }
    }

    suspend fun deleteWaterLog(waterId: String) {
        try {
            db.collection("waterLogs").document(waterId).delete().await()
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Failed to delete water log from Firestore: ${e.message}")
        }
    }

    suspend fun syncActivityLog(activity: ActivityLogEntity) {
        try {
            val docRef = db.collection("activityLogs").document(activity.id)
            val data = mapOf(
                "logId" to activity.id,
                "uid" to activity.userId,
                "dateString" to activity.dateString,
                "steps" to activity.steps,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(data, SetOptions.merge()).await()
            if (com.example.BuildConfig.DEBUG) {
                Log.d("FirestoreSync", "Synced activity log ${activity.id} to Firestore")
            }
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Offline or failed to sync activity log: ${e.message}")
        }
    }

    suspend fun syncFeedback(feedback: FeedbackEntity) {
        try {
            val docRef = db.collection("feedbacks").document(feedback.id)
            val data = mapOf(
                "feedbackId" to feedback.id,
                "userId" to feedback.userId,
                "userName" to feedback.userName,
                "userEmail" to feedback.userEmail,
                "category" to feedback.category,
                "rating" to feedback.rating,
                "title" to feedback.title,
                "comment" to feedback.comment,
                "timestamp" to feedback.timestamp,
                "status" to feedback.status,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(data, SetOptions.merge()).await()
            if (com.example.BuildConfig.DEBUG) {
                Log.d("FirestoreSync", "Synced feedback ${feedback.id} to Firestore")
            }
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Offline or failed to sync feedback: ${e.message}")
        }
    }

    suspend fun fetchRecentFeedbacks(): List<FeedbackEntity> {
        return try {
            val snapshot = db.collection("feedbacks")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .await()

            snapshot.documents.mapNotNull { doc ->
                try {
                    FeedbackEntity(
                        id = doc.getString("feedbackId") ?: doc.id,
                        userId = doc.getString("userId") ?: "",
                        userName = doc.getString("userName") ?: "Mindful Member",
                        userEmail = doc.getString("userEmail") ?: "",
                        category = doc.getString("category") ?: "General",
                        rating = doc.getLong("rating")?.toInt() ?: 5,
                        title = doc.getString("title") ?: "",
                        comment = doc.getString("comment") ?: "",
                        timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                        status = doc.getString("status") ?: "Under Review"
                    )
                } catch (_: Exception) {
                    null
                }
            }
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Failed to fetch cloud feedbacks: ${e.message}")
            emptyList()
        }
    }

    suspend fun fetchUserProfile(
        userId: String,
        existingLocal: UserProfileEntity? = null,
        preferLocalTheme: Boolean = false
    ): UserProfileEntity? {
        return try {
            val doc = db.collection("userProfiles").document(userId).get().await()
            if (doc.exists()) {
                val baseCloudProfile = UserProfileEntity(
                    userId = userId,
                    goals = doc.getString("goals") ?: "Balanced eating,Healthy eating habits",
                    dietaryPattern = doc.getString("dietaryPattern") ?: "Vegetarian",
                    regionalPreferences = doc.getString("regionalPreferences") ?: "North Indian,South Indian",
                    spiceLevel = doc.getString("spiceLevel") ?: "Medium",
                    age = doc.getLong("age")?.toInt(),
                    heightCm = doc.getDouble("heightCm")?.toFloat(),
                    weightKg = doc.getDouble("weightKg")?.toFloat(),
                    activityLevel = doc.getString("activityLevel") ?: "Lightly Active",
                    dailyStepTarget = doc.getLong("stepTarget")?.toInt() ?: 8000,
                    dailyWaterTargetMl = doc.getLong("waterTarget")?.toInt() ?: 2500,
                    allergies = doc.getString("allergies") ?: "",
                    exclusions = doc.getString("exclusions") ?: "",
                    confirmedPantry = doc.getString("confirmedPantry") ?: "",
                    confirmedEquipment = doc.getString("confirmedEquipment") ?: "Kadai,Tawa,Pressure Cooker",
                    targetCalories = doc.getLong("targetCalories")?.toInt(),
                    isOnboarded = true,
                    themeMode = doc.getString("themeMode") ?: existingLocal?.themeMode ?: "system",
                    profileRevision = doc.getLong("profileRevision") ?: existingLocal?.profileRevision ?: 1L
                )
                mergeProfileTheme(
                    cloudProfile = baseCloudProfile,
                    existingLocal = existingLocal,
                    cloudDarkMode = doc.getBoolean("darkModeTheme"),
                    cloudHighContrast = doc.getBoolean("highContrastTheme"),
                    preferLocalTheme = preferLocalTheme
                )
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Failed to fetch cloud user profile for $userId: ${e.message}")
            null
        }
    }

    suspend fun fetchUser(userId: String): UserEntity? {
        return try {
            val doc = db.collection("users").document(userId).get().await()
            if (doc.exists()) {
                UserEntity(
                    id = userId,
                    email = doc.getString("email") ?: "",
                    fullName = doc.getString("fullName") ?: "Mindful User",
                    passwordHash = ""
                )
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Failed to fetch cloud user account for $userId: ${e.message}")
            null
        }
    }

    suspend fun fetchMealLogs(userId: String): List<MealLogEntity> {
        return try {
            val snapshot = db.collection("mealLogs")
                .whereEqualTo("uid", userId)
                .get()
                .await()
            snapshot.documents.mapNotNull { doc ->
                try {
                    val rawCal = doc.get("calories")
                    val caloriesFloat = when (rawCal) {
                        is Number -> rawCal.toFloat()
                        else -> null
                    }
                    val rawPro = doc.get("protein")
                    val proFloat = when (rawPro) {
                        is Number -> rawPro.toFloat()
                        else -> null
                    }
                    val rawCarb = doc.get("carbs")
                    val carbFloat = when (rawCarb) {
                        is Number -> rawCarb.toFloat()
                        else -> null
                    }
                    val rawFat = doc.get("fat")
                    val fatFloat = when (rawFat) {
                        is Number -> rawFat.toFloat()
                        else -> null
                    }
                    val rawFib = doc.get("fiber")
                    val fibFloat = when (rawFib) {
                        is Number -> rawFib.toFloat()
                        else -> null
                    }

                    val rawPortion = doc.get("portionQuantity")
                    val portionFloat = when (rawPortion) {
                        is Number -> rawPortion.toFloat()
                        else -> 1f
                    }

                    val rawGrams = doc.get("calculatedGrams")
                    val gramsFloat = when (rawGrams) {
                        is Number -> rawGrams.toFloat()
                        else -> 100f
                    }

                    val normalizedCat = com.example.domain.MealCategory.normalize(doc.getString("mealType"))
                    val dateStr = doc.getString("dateString") ?: ""
                    val createdTs = doc.getTimestamp("updatedAt")?.toDate()?.time ?: System.currentTimeMillis()
                    val resolvedContainerId = doc.getString("containerId")?.takeIf { it.isNotBlank() }
                        ?: com.example.domain.MealCategory.buildCanonicalContainerId(userId, dateStr, normalizedCat)

                    MealLogEntity(
                        id = doc.getString("logId") ?: doc.id,
                        userId = userId,
                        mealType = normalizedCat.storageName,
                        dateString = dateStr,
                        foodName = doc.getString("foodName") ?: "",
                        portionQuantity = portionFloat,
                        portionUnit = doc.getString("portionUnit") ?: "Katori",
                        calculatedGrams = gramsFloat,
                        calories = caloriesFloat,
                        protein = proFloat,
                        carbs = carbFloat,
                        fat = fatFloat,
                        fiber = fibFloat,
                        isConfirmed = doc.getBoolean("confirmed") ?: true,
                        createdAt = createdTs,
                        containerId = resolvedContainerId,
                        consumedAt = doc.getLong("consumedAt") ?: createdTs,
                        nutritionSource = doc.getString("nutritionSource") ?: "ICMR/IFCT",
                        servingBasis = doc.getString("servingBasis") ?: "per serving",
                        isNutritionPartial = doc.getBoolean("isNutritionPartial")
                            ?: (caloriesFloat == null || proFloat == null || carbFloat == null || fatFloat == null),
                        clientMutationId = doc.getString("clientMutationId") ?: "",
                        containerRevision = doc.getLong("containerRevision") ?: 1L
                    )
                } catch (e: Exception) {
                    Log.w("FirestoreSync", "Error parsing meal log doc ${doc.id}: ${e.message}")
                    null
                }
            }
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Failed to fetch cloud meal logs: ${e.message}")
            emptyList()
        }
    }

    suspend fun fetchWaterLogs(userId: String): List<WaterLogEntity> {
        return try {
            val snapshot = db.collection("waterLogs")
                .whereEqualTo("uid", userId)
                .get()
                .await()
            snapshot.documents.mapNotNull { doc ->
                try {
                    val rawAmount = doc.get("amount")
                    val amountInt = when (rawAmount) {
                        is Number -> rawAmount.toInt()
                        else -> 250
                    }
                    WaterLogEntity(
                        id = doc.getString("logId") ?: doc.id,
                        userId = userId,
                        dateString = doc.getString("dateString") ?: "",
                        amountMl = amountInt,
                        createdAt = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis()
                    )
                } catch (_: Exception) {
                    null
                }
            }
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Failed to fetch cloud water logs: ${e.message}")
            emptyList()
        }
    }

    suspend fun fetchActivityLogs(userId: String): List<ActivityLogEntity> {
        return try {
            val snapshot = db.collection("activityLogs")
                .whereEqualTo("uid", userId)
                .get()
                .await()
            snapshot.documents.mapNotNull { doc ->
                try {
                    val rawSteps = doc.get("steps")
                    val stepsInt = when (rawSteps) {
                        is Number -> rawSteps.toInt()
                        else -> 0
                    }
                    ActivityLogEntity(
                        id = doc.getString("logId") ?: doc.id,
                        userId = userId,
                        dateString = doc.getString("dateString") ?: "",
                        steps = stepsInt,
                        createdAt = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis()
                    )
                } catch (_: Exception) {
                    null
                }
            }
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Failed to fetch cloud activity logs: ${e.message}")
            emptyList()
        }
    }

    suspend fun pullAllUserDataIntoRoom(
        userId: String,
        database: AppDatabase,
        preferLocalTheme: Boolean = false
    ): Boolean {
        var syncedPendingTheme = false
        try {
            // 1. Pull user profile while preserving local theme settings if cloud lacks them or a local change is pending
            val existingLocal = database.userProfileDao().getProfile(userId)
            val cloudProfile = fetchUserProfile(
                userId = userId,
                existingLocal = existingLocal,
                preferLocalTheme = preferLocalTheme
            )
            if (cloudProfile != null) {
                database.userProfileDao().insertOrUpdateProfile(cloudProfile)
                if (com.example.BuildConfig.DEBUG) {
                    Log.d("FirestoreSync", "Restored cloud profile for user $userId (targetCalories: ${cloudProfile.targetCalories}, darkMode: ${cloudProfile.darkModeTheme})")
                }
                if (preferLocalTheme && existingLocal != null) {
                    syncedPendingTheme = syncUserProfile(cloudProfile)
                }
            }

            // 2. Pull user account
            val cloudUser = fetchUser(userId)
            if (cloudUser != null) {
                val existing = database.userDao().getUserById(userId)
                if (existing == null) {
                    database.userDao().insertUser(cloudUser)
                } else if (existing.fullName.isBlank() && cloudUser.fullName.isNotBlank()) {
                    database.userDao().updateFullName(userId, cloudUser.fullName)
                }
            }

            // 3. Pull meal logs & normalize into canonical meal containers (never violating single-container rule)
            val cloudMeals = fetchMealLogs(userId)
            if (cloudMeals.isNotEmpty()) {
                val mealService = com.example.domain.CanonicalMealService(
                    store = com.example.data.repository.RoomCanonicalMealStore(database)
                )
                mealService.migrateLegacyItemsToCanonicalContainers(userId, cloudMeals)
                if (com.example.BuildConfig.DEBUG) {
                    Log.d("FirestoreSync", "Restored ${cloudMeals.size} meal logs into canonical containers from cloud for user $userId")
                }
            }

            // 4. Pull water logs
            val cloudWater = fetchWaterLogs(userId)
            for (water in cloudWater) {
                database.waterLogDao().insertWaterLog(water)
            }
            if (cloudWater.isNotEmpty() && com.example.BuildConfig.DEBUG) {
                Log.d("FirestoreSync", "Restored ${cloudWater.size} water logs from cloud for user $userId")
            }

            // 5. Pull activity logs
            val cloudActivity = fetchActivityLogs(userId)
            for (act in cloudActivity) {
                database.activityLogDao().insertOrUpdateActivityLog(act)
            }
            if (cloudActivity.isNotEmpty() && com.example.BuildConfig.DEBUG) {
                Log.d("FirestoreSync", "Restored ${cloudActivity.size} activity logs from cloud for user $userId")
            }
        } catch (e: Exception) {
            Log.e("FirestoreSync", "Error pulling all user data from cloud: ${e.message}", e)
        }
        return syncedPendingTheme
    }

    companion object {
        fun mergeProfileTheme(
            cloudProfile: UserProfileEntity,
            existingLocal: UserProfileEntity?,
            cloudDarkMode: Boolean?,
            cloudHighContrast: Boolean?,
            preferLocalTheme: Boolean = false
        ): UserProfileEntity {
            val resolvedDarkMode = when {
                preferLocalTheme && existingLocal != null -> existingLocal.darkModeTheme
                cloudDarkMode != null -> cloudDarkMode
                existingLocal != null -> existingLocal.darkModeTheme
                else -> false
            }
            val resolvedHighContrast = when {
                preferLocalTheme && existingLocal != null -> existingLocal.highContrastTheme
                cloudHighContrast != null -> cloudHighContrast
                existingLocal != null -> existingLocal.highContrastTheme
                else -> false
            }
            return cloudProfile.copy(
                darkModeTheme = resolvedDarkMode,
                highContrastTheme = resolvedHighContrast
            )
        }
    }
}
