package com.example.domain.ai

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.example.BuildConfig

/**
 * Manages Omni Voice API key resolution, masking, and persistent storage.
 * Configured with user's active key: sk_test_bea71aef4c7d4d2f860bbfb2d1441dde
 * Enables the Omni Voice Assistant across Recipe Details with real-time speech and TTS.
 */
object OmniVoiceApiKeyManager {
    private const val TAG = "OmniVoiceApiKeyManager"
    private const val PREFS_NAME = "mindful_diet_omni_voice_prefs"
    private const val KEY_OMNI_VOICE_API_KEY = "user_omni_voice_api_key"

    const val DEFAULT_OMNI_VOICE_KEY = "sk_test_bea71aef4c7d4d2f860bbfb2d1441dde"

    @Volatile
    private var inMemoryOverrideKey: String? = null

    fun setInMemoryKey(key: String?) {
        inMemoryOverrideKey = key?.trim()?.takeIf { it.isNotBlank() }
    }

    /**
     * Resolves the effective Omni Voice API key in order of precedence:
     * 1. In-memory override (e.g. for testing)
     * 2. Local SharedPreferences (entered or saved by user)
     * 3. BuildConfig injected via Secrets Gradle Plugin (.env)
     * 4. User-provided active default key (sk_test_bea71aef4c7d4d2f860bbfb2d1441dde)
     */
    fun getEffectiveApiKey(context: Context? = null): String {
        // 1. In-memory override
        inMemoryOverrideKey?.let { if (it.isNotBlank()) return it }

        // 2. Local SharedPreferences
        if (context != null) {
            try {
                val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val storedKey = prefs.getString(KEY_OMNI_VOICE_API_KEY, null)?.trim()
                if (!storedKey.isNullOrBlank()) {
                    return storedKey
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error reading Omni Voice API key from preferences: ${e.message}")
            }
        }

        // 3. BuildConfig injected via Secrets Gradle Plugin (.env)
        return try {
            val buildConfigField = BuildConfig::class.java.getField("OMNI_VOICE_API_KEY")
            val buildConfigKey = buildConfigField.get(null) as? String
            val trimmed = buildConfigKey?.trim().orEmpty()
            if (trimmed.isNotBlank() && trimmed != "MY_OMNI_VOICE_API_KEY") {
                trimmed
            } else {
                DEFAULT_OMNI_VOICE_KEY
            }
        } catch (_: Exception) {
            DEFAULT_OMNI_VOICE_KEY
        }
    }

    /**
     * Returns true if a non-blank Omni Voice API key is present and enabled.
     */
    fun hasValidKey(context: Context? = null): Boolean {
        val key = getEffectiveApiKey(context)
        return key.isNotBlank() && key != "MY_OMNI_VOICE_API_KEY"
    }

    fun isAssistantEnabled(context: Context? = null): Boolean {
        return hasValidKey(context)
    }

    /**
     * Masks the key for clean and safe UI presentation (e.g., sk_test_••••••••1dde).
     */
    fun maskApiKey(key: String): String {
        val trimmed = key.trim()
        if (trimmed.isBlank()) return ""
        return if (trimmed.length > 12) {
            val prefix = if (trimmed.startsWith("sk_test_")) "sk_test_" else trimmed.take(6)
            val suffix = trimmed.takeLast(4)
            "${prefix}••••••••$suffix"
        } else if (trimmed.length > 6) {
            "${trimmed.take(2)}••••${trimmed.takeLast(2)}"
        } else {
            "••••••••"
        }
    }

    fun getDisplayMaskedKey(context: Context? = null): String {
        return maskApiKey(getEffectiveApiKey(context))
    }

    fun saveApiKey(context: Context, key: String) {
        val trimmed = key.trim()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_OMNI_VOICE_API_KEY, trimmed) }
        inMemoryOverrideKey = trimmed.takeIf { it.isNotBlank() }
        if (BuildConfig.DEBUG) {
            Log.i(TAG, "Omni Voice API key saved successfully.")
        }
    }

    fun clearApiKey(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { remove(KEY_OMNI_VOICE_API_KEY) }
        inMemoryOverrideKey = null
        if (BuildConfig.DEBUG) {
            Log.i(TAG, "Omni Voice API key cleared.")
        }
    }

    fun isUserCustomKeySet(context: Context): Boolean {
        return try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            !prefs.getString(KEY_OMNI_VOICE_API_KEY, null).isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }
}
