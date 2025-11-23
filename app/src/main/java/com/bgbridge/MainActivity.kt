package com.bgbridge

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
// import com.bgbridge.db.BgDatabase
import com.bgbridge.repository.BgSampleRepository
import com.bgbridge.model.BgSample
import com.bgbridge.service.BgForegroundService
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var repository: BgSampleRepository
    private lateinit var statusText: TextView
    private lateinit var latestBgText: TextView
    private lateinit var timestampText: TextView
    private lateinit var debugInfoText: TextView
    private lateinit var sampleCountText: TextView
    private lateinit var enableNotificationButton: Button
    private lateinit var startServiceButton: Button
    private lateinit var viewLogsButton: Button
    private lateinit var samplesRecyclerView: RecyclerView
    private lateinit var samplesAdapter: BgSamplesAdapter
    private lateinit var settingsFab: FloatingActionButton
    private lateinit var setupSection: LinearLayout
    private lateinit var capturedReadingsHeader: LinearLayout
    private lateinit var capturedReadingsContent: LinearLayout
    private lateinit var expandCollapseIcon: TextView
    private lateinit var watchStatusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repository = BgSampleRepository.getInstance(this)

        setupViews()
        setupObservers()
        startForegroundService()

        Log.d(TAG, "MainActivity created - ready to capture Dexcom notifications")
    }

    private fun setupViews() {
        statusText = findViewById(R.id.statusText)
        latestBgText = findViewById(R.id.latestBgText)
        timestampText = findViewById(R.id.timestampText)
        debugInfoText = findViewById(R.id.debugInfoText)
        sampleCountText = findViewById(R.id.sampleCountText)
        enableNotificationButton = findViewById(R.id.enableNotificationButton)
        startServiceButton = findViewById(R.id.startServiceButton)
        viewLogsButton = findViewById(R.id.viewLogsButton)
        samplesRecyclerView = findViewById(R.id.samplesRecyclerView)
        settingsFab = findViewById(R.id.settingsFab)
        setupSection = findViewById(R.id.setupSection)
        capturedReadingsHeader = findViewById(R.id.capturedReadingsHeader)
        capturedReadingsContent = findViewById(R.id.capturedReadingsContent)
        expandCollapseIcon = findViewById(R.id.expandCollapseIcon)
        watchStatusText = findViewById(R.id.watchStatusText)

        // Set initial watch status
        // Note: Wear Engine SDK is currently disabled - will show "Not connected"
        // When Wear Engine is re-enabled, this will check actual watch connection
        watchStatusText.text = "Watch: Not connected"
        watchStatusText.setTextColor(getColor(android.R.color.darker_gray))

        // Setup RecyclerView for samples list
        samplesAdapter = BgSamplesAdapter()
        samplesRecyclerView.layoutManager = LinearLayoutManager(this)
        samplesRecyclerView.adapter = samplesAdapter

        enableNotificationButton.setOnClickListener {
            openNotificationListenerSettings()
        }

        startServiceButton.setOnClickListener {
            startForegroundService()
        }

        viewLogsButton.setOnClickListener {
            showDebugLogs()
        }

        // Settings FAB - toggle setup section
        settingsFab.setOnClickListener {
            toggleSetupSection()
        }

        // Collapsible captured readings
        capturedReadingsHeader.setOnClickListener {
            toggleCapturedReadings()
        }
    }

    private fun toggleSetupSection() {
        if (setupSection.visibility == View.VISIBLE) {
            setupSection.visibility = View.GONE
        } else {
            setupSection.visibility = View.VISIBLE
        }
    }

    private fun toggleCapturedReadings() {
        if (capturedReadingsContent.visibility == View.VISIBLE) {
            capturedReadingsContent.visibility = View.GONE
            expandCollapseIcon.text = "▼"
        } else {
            capturedReadingsContent.visibility = View.VISIBLE
            expandCollapseIcon.text = "▲"
        }
    }

    private fun setupObservers() {
        // Observe latest sample
        lifecycleScope.launch {
            repository.getLatestFlow().collectLatest { sample ->
                if (sample != null) {
                    val bgText = String.format(
                        Locale.US,
                        "%.1f mmol/L %s",
                        sample.bgMmol,
                        sample.getTrendArrow().symbol
                    )
                    latestBgText.text = bgText

                    val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                    val timeText = dateFormat.format(Date(sample.timestamp))
                    timestampText.text = "Updated at $timeText"

                    statusText.text = "Status: Active - Capturing ✓"

                    // Update debug info
                    debugInfoText.text = "Patient: ${sample.patientName}\nTrend: ${sample.getTrendArrow().displayName}"
                } else {
                    latestBgText.text = "No readings yet"
                    timestampText.text = "Waiting for Dexcom notifications..."
                    statusText.text = "Status: Waiting for data..."
                    debugInfoText.text = "Debug: Ready to capture"
                }
            }
        }

        // Observe recent samples list
        lifecycleScope.launch {
            repository.getRecentFlow(20).collectLatest { samples ->
                samplesAdapter.submitList(samples)
                sampleCountText.text = "Captured ${samples.size} readings"

                Log.d(TAG, "Displaying ${samples.size} captured samples")
            }
        }

        // Get total count
        lifecycleScope.launch {
            val count = repository.getCount()
            Log.d(TAG, "Total samples in repository: $count")
        }
    }

    private fun openNotificationListenerSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        startActivity(intent)
        Log.d(TAG, "Opening notification listener settings")
    }

    private fun startForegroundService() {
        val intent = Intent(this, BgForegroundService::class.java)
        startService(intent)
        Log.d(TAG, "Starting foreground service")
    }

    private fun showDebugLogs() {
        lifecycleScope.launch {
            val allSamples = repository.getRecent(100)
            val logText = allSamples.joinToString("\n") { sample ->
                val date = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(sample.timestamp))
                val arrow = sample.getTrendArrow()
                "$date - ${sample.bgMmol} mmol/L ${arrow.symbol} ${arrow.displayName}"
            }
            Log.d(TAG, "=== All Captured Samples ===\n$logText")
            debugInfoText.text = "Logged ${allSamples.size} samples to Logcat (tag: BloodyMaya)"
        }
    }

    companion object {
        private const val TAG = "BgBridge"
    }
}
