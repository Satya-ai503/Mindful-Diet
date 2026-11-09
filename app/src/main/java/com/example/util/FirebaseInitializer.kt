package com.example.util

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

object FirebaseInitializer {
    private const val TAG = "FirebaseInitializer"

    // Fallback values strictly matching google-services.json for com.aistudio.mindfuldiet.indwlp
    private const val FALLBACK_APP_ID = "1:658470376785:android:1558ebf3963f5815c2ef70"
    private const val FALLBACK_API_KEY = "AIzaSyCcipNoZqjJudmLCQcyLHCYiR3bjhbqB0Y"
    private const val FALLBACK_PROJECT_ID = "blue-auth-a5l3nx"
    private const val FALLBACK_SENDER_ID = "658470376785"
    private const val FALLBACK_STORAGE_BUCKET = "blue-auth-a5l3nx.firebasestorage.app"

    @Synchronized
    fun ensureInitialized(context: Context): FirebaseApp {
        val appContext = context.applicationContext ?: context

        // 1. If already initialized, return default instance immediately
        if (FirebaseApp.getApps(appContext).isNotEmpty()) {
            return FirebaseApp.getInstance()
        }

        // 2. Attempt default resource-based initialization
        try {
            val defaultApp = FirebaseApp.initializeApp(appContext)
            if (defaultApp != null) {
                Log.d(TAG, "Firebase initialized via default resource configuration.")
                return defaultApp
            }
        } catch (e: Exception) {
            Log.w(TAG, "Default initializeApp(context) threw: ${e.message}")
        }

        // 3. Fallback to explicit options to guarantee initialization never fails
        val appId = getResourceStringSafe(appContext, R.string.google_app_id) ?: FALLBACK_APP_ID
        val apiKey = getResourceStringSafe(appContext, R.string.google_api_key) ?: FALLBACK_API_KEY
        val projectId = getResourceStringSafe(appContext, R.string.project_id) ?: FALLBACK_PROJECT_ID
        val senderId = getResourceStringSafe(appContext, R.string.gcm_defaultSenderId) ?: FALLBACK_SENDER_ID
        val storageBucket = getResourceStringSafe(appContext, R.string.google_storage_bucket) ?: FALLBACK_STORAGE_BUCKET

        val options = FirebaseOptions.Builder()
            .setApplicationId(appId)
            .setApiKey(apiKey)
            .setProjectId(projectId)
            .setGcmSenderId(senderId)
            .setStorageBucket(storageBucket)
            .build()

        return try {
            val explicitApp = FirebaseApp.initializeApp(appContext, options)
            Log.i(TAG, "FirebaseApp successfully initialized with explicit options (projectId=$projectId)")
            explicitApp
        } catch (e: Exception) {
            Log.e(TAG, "Explicit initializeApp threw, trying to get existing instance", e)
            FirebaseApp.getInstance()
        }
    }

    private fun getResourceStringSafe(context: Context, resId: Int): String? {
        return try {
            val str = context.getString(resId)
            if (str.isNotBlank()) str else null
        } catch (_: Exception) {
            null
        }
    }
}
