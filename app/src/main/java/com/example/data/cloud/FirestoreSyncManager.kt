package com.example.data.cloud

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.MealLogEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WaterLogEntity
import com.google.firebase.Firebase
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
            Log.d("FirestoreSync", "Successfully synced user account document to Firestore")
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Offline or failed to sync user document: ${e.message}")
        }
    }

    suspend fun syncUserProfile(profile: UserProfileEntity) {
        try {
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
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(data, SetOptions.merge()).await()
            Log.d("FirestoreSync", "Successfully synced user profile to Firestore")
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Offline or failed to sync user profile: ${e.message}")
        }
    }

    suspend fun syncMealLog(meal: MealLogEntity) {
        try {
            val docRef = db.collection("mealLogs").document(meal.id)
            val data = mapOf(
                "logId" to meal.id,
                "uid" to meal.userId,
                "mealType" to meal.mealType,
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
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(data, SetOptions.merge()).await()
            Log.d("FirestoreSync", "Synced meal log ${meal.id} to Firestore")
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Offline or failed to sync meal log: ${e.message}")
        }
    }

    suspend fun deleteMealLog(mealId: String) {
        try {
            db.collection("mealLogs").document(mealId).delete().await()
            Log.d("FirestoreSync", "Deleted meal log $mealId from Firestore")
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
            Log.d("FirestoreSync", "Synced water log ${water.id} to Firestore")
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
            Log.d("FirestoreSync", "Synced activity log ${activity.id} to Firestore")
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Offline or failed to sync activity log: ${e.message}")
        }
    }
}
