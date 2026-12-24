package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Thread-safe Firebase bootstrapper and nullable accessor.
 * Prevents startup crashes when google-services.json is absent or incomplete
 * while keeping full Firebase Auth and Cloud Firestore functionality whenever configured.
 */
object SafeFirebase {
    private const val TAG = "SafeFirebase"

    @Volatile
    private var initAttempted: Boolean = false

    @Synchronized
    fun ensureInitialized(context: Context): Boolean {
        val appContext = context.applicationContext ?: context
        if (runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)) {
            return true
        }
        if (initAttempted) {
            return false
        }
        initAttempted = true
        return try {
            val options = FirebaseOptions.fromResource(appContext)
            if (options == null || options.applicationId.isBlank()) {
                Log.w(TAG, "FirebaseOptions not found in resources; running without Firebase.")
                false
            } else {
                FirebaseApp.initializeApp(appContext, options) != null ||
                    FirebaseApp.getApps(appContext).isNotEmpty()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Safe Firebase initialization skipped: ${e.message}")
            false
        }
    }

    fun getAuthOrNull(context: Context): FirebaseAuth? {
        if (!ensureInitialized(context)) return null
        return try {
            Firebase.auth
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseAuth unavailable: ${e.message}")
            null
        }
    }

    fun getFirestoreOrNull(context: Context, databaseId: String): FirebaseFirestore? {
        if (!ensureInitialized(context)) return null
        if (databaseId.isBlank()) {
            Log.w(TAG, "Firestore database ID is blank; Firestore unavailable.")
            return null
        }
        return try {
            FirebaseFirestore.getInstance(databaseId)
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseFirestore unavailable: ${e.message}")
            null
        }
    }
}
