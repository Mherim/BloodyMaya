package com.bgbridge

import android.app.Application
import android.util.Log
// import com.bgbridge.wear.WearEngineManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class BgBridgeApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    // lateinit var wearEngineManager: WearEngineManager
    //     private set

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Application created - DEBUG MODE (Watch disabled)")

        // Initialize Wear Engine Manager - Disabled for testing
        // wearEngineManager = WearEngineManager(this, applicationScope)
        // wearEngineManager.initialize()
    }

    companion object {
        private const val TAG = "BgBridge"
    }
}
