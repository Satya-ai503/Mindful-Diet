package com.example.util

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

object FirebaseInitializer {
    private const val TAG = "FirebaseInitializer"

    // Configuration values strictly matching google-services.json for com.aistudio.mindfuldiet.indwlp
    private const val FALLBACK_APP_ID = "1:658470376785:android:1558ebf3963f5815c2ef70"
    private const val FALLBACK_API_KEY = "AIzaSyCcipNoZqjJudmLCQcyLHCYiR3bjhbqB0Y"
    private const val FALLBACK_PROJECT_ID = "blue-auth-a5l3nx"
    private const val FALLBACK_SENDER_ID = "658470376785"
    private const val FALLBACK_STORAGE_BUCKET = "blue-auth-a5l3nx.firebasestorage.app"
    private const val FALLBACK_WEB_CLIENT_ID = "658470376785-pkg01ttnt15pvfdfke1ms3f2q0j3dpne.apps.googleusercontent.com"

    fun getWebClientId(): String = FALLBACK_WEB_CLIENT_ID

    @Synchronized
    fun ensureInitialized(context: Context): FirebaseApp {
        val appContext = context.applicationContext ?: context

        // 1. If already initialized, return default instance immediately
        if (FirebaseApp.getApps(appContext).isNotEmpty()) {
            return FirebaseApp.getInstance()
        }

        // 2. Attempt default resource-based initialization (reads google-services.json resources if present)
        try {
            val defaultApp = FirebaseApp.initializeApp(appContext)
            if (defaultApp != null) {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Firebase initialized via default resource configuration.")
                }
                return defaultApp
            }
        } catch (e: Exception) {
            Log.w(TAG, "Default initializeApp(context) threw: ${e.message}")
        }

        // 3. Fallback to explicit options when google-services.json resources are absent
        val options = FirebaseOptions.Builder()
            .setApplicationId(FALLBACK_APP_ID)
            .setApiKey(FALLBACK_API_KEY)
            .setProjectId(FALLBACK_PROJECT_ID)
            .setGcmSenderId(FALLBACK_SENDER_ID)
            .setStorageBucket(FALLBACK_STORAGE_BUCKET)
            .build()

        return try {
            val explicitApp = FirebaseApp.initializeApp(appContext, options)
            if (BuildConfig.DEBUG) {
                Log.i(TAG, "FirebaseApp successfully initialized with explicit options (projectId=$FALLBACK_PROJECT_ID)")
            }
            explicitApp
        } catch (e: Exception) {
            Log.e(TAG, "Explicit initializeApp threw, trying to get existing instance", e)
            FirebaseApp.getInstance()
        }
    }
}
