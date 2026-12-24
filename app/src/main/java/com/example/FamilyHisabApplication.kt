package com.example

import android.app.Application
import com.example.data.SafeFirebase

class FamilyHisabApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SafeFirebase.ensureInitialized(this)
    }
}
