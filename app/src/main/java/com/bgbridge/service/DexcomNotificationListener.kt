package com.bgbridge.service

import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
// import com.bgbridge.db.BgDatabase
import com.bgbridge.repository.BgSampleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class DexcomNotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: BgSampleRepository

    override fun onCreate() {
        super.onCreate()
        repository = BgSampleRepository.getInstance(this)
        Log.d(TAG, "DexcomNotificationListener created")
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        Log.d(TAG, "DexcomNotificationListener destroyed")
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.d(TAG, "NotificationListener connected")

        // Start the foreground service to keep everything alive
        startForegroundService()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        super.onNotificationPosted(sbn)

        // Log ALL notifications for debugging
        val notification = sbn.notification
        val extras = notification?.extras
        val title = extras?.getCharSequence("android.title")?.toString() ?: ""
        val text = extras?.getCharSequence("android.text")?.toString() ?: ""

        Log.d(TAG, "=== Notification Posted ===")
        Log.d(TAG, "Package: ${sbn.packageName}")
        Log.d(TAG, "Title: $title")
        Log.d(TAG, "Text: $text")
        Log.d(TAG, "Post Time: ${sbn.postTime}")
        Log.d(TAG, "==========================")

        if (DexcomNotificationParser.isDexcomNotification(sbn)) {
            Log.i(TAG, "✓ DEXCOM notification detected: ${sbn.packageName}")
            handleDexcomNotification(sbn)
        } else {
            // Log if it looks like it might be Dexcom but with different package
            if (sbn.packageName.contains("dexcom", ignoreCase = true) ||
                title.contains("dexcom", ignoreCase = true) ||
                text.contains("mmol", ignoreCase = true) ||
                text.contains("mg/dl", ignoreCase = true)) {
                Log.w(TAG, "⚠ Potential Dexcom notification with unknown package: ${sbn.packageName}")
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        super.onNotificationRemoved(sbn)
        // We don't need to do anything when notifications are removed
    }

    private fun handleDexcomNotification(sbn: StatusBarNotification) {
        serviceScope.launch {
            try {
                Log.d(TAG, "Parsing Dexcom notification...")
                val bgSample = DexcomNotificationParser.parseNotification(sbn)

                if (bgSample != null) {
                    Log.i(TAG, "✓ SUCCESS! Parsed BG Sample:")
                    Log.i(TAG, "  BG Value: ${bgSample.bgMmol} mmol/L")
                    Log.i(TAG, "  Trend: ${bgSample.trend} (${bgSample.getTrendArrow().symbol})")
                    Log.i(TAG, "  Patient: ${bgSample.patientName}")
                    Log.i(TAG, "  Timestamp: ${bgSample.timestamp}")

                    // Save to repository
                    val rowId = repository.insert(bgSample)
                    Log.d(TAG, "Saved to repository with ID: $rowId")

                    // Update foreground service notification
                    updateForegroundServiceNotification(bgSample)
                    Log.d(TAG, "Updated foreground service notification")

                    // Optionally send push update to watch
                    sendUpdateToWatch(bgSample)

                    Log.i(TAG, "=== Notification processing complete ===")
                } else {
                    Log.e(TAG, "✗ FAILED to parse Dexcom notification")
                    Log.e(TAG, "  Check notification format and package name")

                    // Log raw notification data for debugging
                    val notification = sbn.notification
                    val extras = notification?.extras
                    Log.e(TAG, "  Raw Title: ${extras?.getCharSequence("android.title")}")
                    Log.e(TAG, "  Raw Text: ${extras?.getCharSequence("android.text")}")
                    Log.e(TAG, "  Raw BigText: ${extras?.getCharSequence("android.bigText")}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "✗ Exception handling Dexcom notification", e)
                e.printStackTrace()
            }
        }
    }

    private fun startForegroundService() {
        val intent = Intent(this, BgForegroundService::class.java)
        startService(intent)
    }

    private suspend fun updateForegroundServiceNotification(bgSample: com.bgbridge.model.BgSample) {
        // Send broadcast to update the foreground service notification
        val intent = Intent(BgForegroundService.ACTION_UPDATE_NOTIFICATION)
        intent.putExtra("bgMmol", bgSample.bgMmol)
        intent.putExtra("trend", bgSample.trend)
        intent.putExtra("timestamp", bgSample.timestamp)
        sendBroadcast(intent)
    }

    private suspend fun sendUpdateToWatch(bgSample: com.bgbridge.model.BgSample) {
        // This will be implemented when we add Wear Engine integration
        // For now, just log
        Log.d(TAG, "Would send update to watch: $bgSample")
    }

    companion object {
        private const val TAG = "DexcomNotifListener"
    }
}
