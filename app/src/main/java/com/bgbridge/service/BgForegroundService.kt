package com.bgbridge.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.bgbridge.R
// import com.bgbridge.db.BgDatabase
import com.bgbridge.repository.BgSampleRepository
import com.bgbridge.model.TrendArrow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BgForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var repository: BgSampleRepository
    private lateinit var notificationManager: NotificationManager

    private val updateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_UPDATE_NOTIFICATION) {
                val bgMmol = intent.getDoubleExtra("bgMmol", 0.0)
                val trend = intent.getStringExtra("trend") ?: ""
                val timestamp = intent.getLongExtra("timestamp", System.currentTimeMillis())

                if (bgMmol > 0) {
                    updateNotification(bgMmol, trend, timestamp)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = BgSampleRepository.getInstance(this)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        createNotificationChannel()

        // Register broadcast receiver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(updateReceiver, IntentFilter(ACTION_UPDATE_NOTIFICATION),
                RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(updateReceiver, IntentFilter(ACTION_UPDATE_NOTIFICATION))
        }

        // Start foreground
        startForeground(NOTIFICATION_ID, createInitialNotification())

        // Observe database for updates
        observeLatestBg()

        Log.d(TAG, "BgForegroundService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "BgForegroundService started")
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(updateReceiver)
        serviceScope.cancel()
        Log.d(TAG, "BgForegroundService destroyed")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Blood Glucose Monitor",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows latest blood glucose reading"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createInitialNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("BG Bridge Active")
            .setContentText("Waiting for Dexcom readings...")
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun observeLatestBg() {
        serviceScope.launch {
            repository.getLatestFlow().collectLatest { sample ->
                if (sample != null) {
                    updateNotification(sample.bgMmol, sample.trend, sample.timestamp)
                }
            }
        }
    }

    private fun updateNotification(bgMmol: Double, trendStr: String, timestamp: Long) {
        val trend = TrendArrow.entries.find { it.name == trendStr } ?: TrendArrow.NONE
        val timeAgo = getTimeAgo(timestamp)

        val bgText = String.format(Locale.US, "%.1f mmol/L %s", bgMmol, trend.symbol)
        val detailText = "Updated $timeAgo"

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(bgText)
            .setContentText(detailText)
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
        Log.d(TAG, "Notification updated: $bgText")
    }

    private fun getTimeAgo(timestamp: Long): String {
        val diff = System.currentTimeMillis() - timestamp
        val minutes = diff / (60 * 1000)
        return when {
            minutes < 1 -> "just now"
            minutes == 1L -> "1 min ago"
            minutes < 60 -> "$minutes mins ago"
            else -> {
                val hours = minutes / 60
                if (hours == 1L) "1 hour ago" else "$hours hours ago"
            }
        }
    }

    companion object {
        private const val TAG = "BgForegroundService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "bg_bridge_channel"
        const val ACTION_UPDATE_NOTIFICATION = "com.bgbridge.UPDATE_NOTIFICATION"
    }
}
