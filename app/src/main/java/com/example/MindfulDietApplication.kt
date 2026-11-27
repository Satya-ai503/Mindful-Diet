package com.example

import android.app.Application

class MindfulDietApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // NOTE: Do NOT initialize Firebase or App Check in Application.onCreate().
        // MainActivity.onCreate() calls configureAppCheck(this, intent) first so the
        // FIREBASE_APPCHECK_DEBUG_TOKEN intent extra is written synchronously before
        // FirebaseAppCheck or any Firebase service initializes.
    }
}

