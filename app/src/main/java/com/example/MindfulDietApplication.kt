package com.example

import android.app.Application
import android.util.Log
import com.example.util.FirebaseInitializer

class MindfulDietApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            FirebaseInitializer.ensureInitialized(this)
            Log.i("MindfulDietApp", "Application onCreate: Firebase initialized successfully.")
        } catch (e: Exception) {
            Log.e("MindfulDietApp", "Failed initializing Firebase in Application.onCreate", e)
        }
    }
}
