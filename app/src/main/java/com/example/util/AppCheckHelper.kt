package com.example.util

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.util.Log
import androidx.core.content.edit
import com.example.BuildConfig
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val KEY_HAS_INJECTED_DEBUG_TOKEN = "has_injected_ai_studio_debug_token"

@Volatile
private var hasInjectedDebugTokenInSession: Boolean = false

fun isAppCheckConfiguredForCloudAi(context: Context): Boolean {
    val appContext = context.applicationContext ?: context
    return if (BuildConfig.DEBUG) {
        if (hasInjectedDebugTokenInSession) return true
        try {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseInitializer.ensureInitialized(appContext)
            }
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = appContext.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            prefs.getBoolean(KEY_HAS_INJECTED_DEBUG_TOKEN, false)
        } catch (_: Exception) {
            false
        }
    } else {
        val siteKey = try {
            appContext.getString(R.string.recaptcha_site_key)
        } catch (_: Resources.NotFoundException) {
            ""
        }
        siteKey.isNotBlank()
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val appContext = context.applicationContext ?: context
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseInitializer.ensureInitialized(appContext)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }

            if (!debugToken.isNullOrEmpty()) {
                hasInjectedDebugTokenInSession = true
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = appContext.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // CRITICAL: MUST use commit = true so the secret is written
                // synchronously before DebugAppCheckProviderFactory reads it.
                prefs.edit(commit = true) {
                    putString(DEBUG_SECRET_KEY, debugToken)
                    putBoolean(KEY_HAS_INJECTED_DEBUG_TOKEN, true)
                }
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val siteKey = try {
                appContext.getString(R.string.recaptcha_site_key)
            } catch (_: Resources.NotFoundException) {
                ""
            }
            if (siteKey.isNotBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                Log.e(TAG, "recaptcha_site_key resource string is blank or missing.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
