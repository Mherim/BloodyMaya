package com.bgbridge.repository

import android.content.Context
import android.util.Log
import com.bgbridge.model.BgSample
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.math.abs

/**
 * Simple repository with JSON persistence
 * Includes deduplication logic to prevent duplicate entries
 */
class BgSampleRepository private constructor(private val context: Context) {
    private val samples = mutableListOf<BgSample>()
    private var nextId = 1L
    private val storageFile = File(context.filesDir, "bg_samples.json")

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    // StateFlow for reactive updates
    private val samplesFlow = MutableStateFlow<List<BgSample>>(emptyList())

    companion object {
        private const val TAG = "BgSampleRepository"
        private const val DUPLICATE_THRESHOLD_MS = 5000L // 5 seconds

        @Volatile
        private var INSTANCE: BgSampleRepository? = null

        fun getInstance(context: Context): BgSampleRepository {
            return INSTANCE ?: synchronized(this) {
                val instance = BgSampleRepository(context.applicationContext)
                instance.loadFromFile()
                INSTANCE = instance
                instance
            }
        }

        // Backward compatibility for existing code
        fun getInstance(): BgSampleRepository {
            return INSTANCE ?: throw IllegalStateException(
                "Repository not initialized. Call getInstance(context) first."
            )
        }
    }

    init {
        loadFromFile()
    }

    fun insert(sample: BgSample): Long {
        synchronized(samples) {
            // Check for duplicates
            if (isDuplicate(sample)) {
                Log.d(TAG, "Skipping duplicate sample: $sample")
                return -1L
            }

            val sampleWithId = sample.copy(id = nextId++)
            samples.add(0, sampleWithId) // Add to beginning (newest first)
            samplesFlow.value = samples.toList()
            saveToFile()
            return sampleWithId.id
        }
    }

    private fun isDuplicate(newSample: BgSample): Boolean {
        return samples.any { existing ->
            // Same patient, BG value, and trend
            existing.patientName == newSample.patientName &&
            existing.bgMmol == newSample.bgMmol &&
            existing.trend == newSample.trend &&
            // Timestamps within threshold
            abs(existing.timestamp - newSample.timestamp) < DUPLICATE_THRESHOLD_MS
        }
    }

    fun getRecent(limit: Int): List<BgSample> {
        synchronized(samples) {
            return samples.take(limit)
        }
    }

    fun getLatest(): BgSample? {
        synchronized(samples) {
            return samples.firstOrNull()
        }
    }

    fun getLatestFlow(): Flow<BgSample?> {
        return samplesFlow.map { it.firstOrNull() }
    }

    fun getRecentFlow(limit: Int): Flow<List<BgSample>> {
        return samplesFlow.map { it.take(limit) }
    }

    fun getCount(): Int {
        synchronized(samples) {
            return samples.size
        }
    }

    fun clear() {
        synchronized(samples) {
            samples.clear()
            samplesFlow.value = emptyList()
            saveToFile()
        }
    }

    private fun saveToFile() {
        try {
            @Serializable
            data class StorageWrapper(
                val samples: List<BgSample>,
                val nextId: Long
            )

            val wrapper = StorageWrapper(samples.toList(), nextId)
            val jsonString = json.encodeToString(wrapper)
            storageFile.writeText(jsonString)
            Log.d(TAG, "Saved ${samples.size} samples to ${storageFile.absolutePath}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save samples to file", e)
        }
    }

    private fun loadFromFile() {
        try {
            if (!storageFile.exists()) {
                Log.d(TAG, "No existing data file found")
                return
            }

            @Serializable
            data class StorageWrapper(
                val samples: List<BgSample>,
                val nextId: Long
            )

            val jsonString = storageFile.readText()
            val wrapper = json.decodeFromString<StorageWrapper>(jsonString)

            synchronized(samples) {
                samples.clear()
                samples.addAll(wrapper.samples)
                nextId = wrapper.nextId
                samplesFlow.value = samples.toList()
            }

            Log.d(TAG, "Loaded ${samples.size} samples from ${storageFile.absolutePath}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load samples from file", e)
        }
    }
}
