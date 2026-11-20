package com.example.util

import android.content.Context
import android.util.Log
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

    fun getWebClientId(context: Context): String {
        val appContext = context.applicationContext ?: context
        return getNamedString(appContext, "default_web_client_id", FALLBACK_WEB_CLIENT_ID)
    }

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
        val appId = getNamedString(appContext, "google_app_id", FALLBACK_APP_ID)
        val apiKey = getNamedString(appContext, "google_api_key", FALLBACK_API_KEY)
        val projectId = getNamedString(appContext, "project_id", FALLBACK_PROJECT_ID)
        val senderId = getNamedString(appContext, "gcm_defaultSenderId", FALLBACK_SENDER_ID)
        val storageBucket = getNamedString(appContext, "google_storage_bucket", FALLBACK_STORAGE_BUCKET)

        val options = FirebaseOptions.Builder()
            .setApplicationId(appId)
            .setApiKey(apiKey)
            .setProjectId(projectId)
            .setGcmSenderId(senderId)
            .setStorageBucket(storageBucket)
            .build()

        return try {
            val explicitApp = FirebaseApp.initializeApp(appContext, options)
            if (com.example.BuildConfig.DEBUG) {
                Log.i(TAG, "FirebaseApp successfully initialized with explicit options (projectId=$projectId)")
            }
            explicitApp
        } catch (e: Exception) {
            Log.e(TAG, "Explicit initializeApp threw, trying to get existing instance", e)
            FirebaseApp.getInstance()
        }
    }

    @android.annotation.SuppressLint("DiscouragedApi")
    private fun getNamedString(context: Context, name: String, fallback: String): String {
        return try {
            val resId = context.resources.getIdentifier(name, "string", context.packageName)
            if (resId != 0) {
                val str = context.getString(resId)
                if (str.isNotBlank()) str else fallback
            } else {
                fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }
}
