package com.example.domain.ai

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.example.BuildConfig

/**
 * Manages Google Gemini API key resolution and local storage.
 * Prioritizes user-entered keys in SharedPreferences (for on-device testing and exported APKs),
 * falling back to BuildConfig.GEMINI_API_KEY injected from AI Studio Secrets panel.
 */
object GeminiApiKeyManager {
    private const val TAG = "GeminiApiKeyManager"
    private const val PREFS_NAME = "mindful_diet_gemini_prefs"
    private const val KEY_USER_API_KEY = "user_gemini_api_key"

    @Volatile
    private var inMemoryOverrideKey: String? = null

    fun setInMemoryKey(key: String?) {
        inMemoryOverrideKey = key?.trim()?.takeIf { it.isNotBlank() }
    }

    private const val INJECTED_KEY = "AQ.Ab8RN6IhVKN69bDoWztcrQhi1LACYw27NlDgSB8z-Lm0lm5-DQ"

    fun getEffectiveApiKey(context: Context? = null): String {
        // 1. In-memory override
        inMemoryOverrideKey?.let { if (it.isNotBlank()) return it }

        // 2. Local SharedPreferences (entered by user in app settings)
        if (context != null) {
            try {
                val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val storedKey = prefs.getString(KEY_USER_API_KEY, null)?.trim()
                if (!storedKey.isNullOrBlank()) {
                    return storedKey
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error reading user Gemini API key from preferences: ${e.message}")
            }
        }

        // 3. BuildConfig injected via Secrets Gradle Plugin (.env / AI Studio Secrets panel)
        return try {
            val buildConfigKey = BuildConfig.GEMINI_API_KEY.trim()
            if (buildConfigKey.isNotBlank() && buildConfigKey != "MY_GEMINI_API_KEY") {
                buildConfigKey
            } else {
                INJECTED_KEY
            }
        } catch (_: Exception) {
            INJECTED_KEY
        }
    }

    fun hasValidKey(context: Context? = null): Boolean {
        val key = getEffectiveApiKey(context)
        return key.isNotBlank() && key != "MY_GEMINI_API_KEY"
    }

    fun saveUserApiKey(context: Context, key: String) {
        val trimmed = key.trim()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_USER_API_KEY, trimmed) }
        inMemoryOverrideKey = trimmed.takeIf { it.isNotBlank() }
        if (BuildConfig.DEBUG) {
            Log.i(TAG, "User Gemini API key saved successfully.")
        }
    }

    fun clearUserApiKey(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { remove(KEY_USER_API_KEY) }
        inMemoryOverrideKey = null
        if (BuildConfig.DEBUG) {
            Log.i(TAG, "User Gemini API key cleared.")
        }
    }

    fun isUserCustomKeySet(context: Context): Boolean {
        return try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            !prefs.getString(KEY_USER_API_KEY, null).isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }
}
