package com.jewale

import android.app.Application
import com.jewale.data.database.JewaleDatabase

class JewaleApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize local Room database
        JewaleDatabase.getInstance(this)
    }
}
