package com.bgbridge.service

import android.service.notification.StatusBarNotification
import com.bgbridge.model.BgSample
import com.bgbridge.model.TrendArrow
import java.util.regex.Pattern

object DexcomNotificationParser {
    private const val DEXCOM_FOLLOW_PACKAGE = "com.dexcom.follow.region1.mmol"
    private const val DEXCOM_FOLLOW_PACKAGE_MGDL = "com.dexcom.follow"

    // Regex patterns to extract BG value in mmol/L
    // Examples: "6.0", "5.7 ↑", "BloodyMaja 6.2 →"
    private val BG_MMOL_PATTERN = Pattern.compile("(\\d+\\.\\d+)")
    private val BG_MGDL_PATTERN = Pattern.compile("(\\d+)(?!\\.)") // Match integers without decimals

    // Known Dexcom packages
    private val DEXCOM_PACKAGES = setOf(
        DEXCOM_FOLLOW_PACKAGE,
        DEXCOM_FOLLOW_PACKAGE_MGDL,
        "com.dexcom.follow.region2",
        "com.dexcom.follow.region3"
    )

    fun isDexcomNotification(sbn: StatusBarNotification): Boolean {
        return sbn.packageName in DEXCOM_PACKAGES
    }

    fun parseNotification(sbn: StatusBarNotification): BgSample? {
        if (!isDexcomNotification(sbn)) return null

        val notification = sbn.notification ?: return null
        val extras = notification.extras ?: return null

        val title = extras.getCharSequence("android.title")?.toString() ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        val bigText = extras.getCharSequence("android.bigText")?.toString() ?: text

        // Combine all text for parsing
        val fullText = "$title $text $bigText"

        // Extract patient name (usually in title)
        val patientName = extractPatientName(title) ?: "BloodyMaja"

        // Extract BG value
        val bgValue = extractBgValue(fullText) ?: return null

        // Extract trend arrow
        val trend = extractTrendArrow(fullText)

        return BgSample(
            timestamp = sbn.postTime,
            bgMmol = bgValue,
            trend = trend.name,
            patientName = patientName
        )
    }

    private fun extractPatientName(title: String): String? {
        // Dexcom Follow typically shows: "PatientName" or "PatientName BG"
        // Extract the first word if it's not a number
        val parts = title.trim().split(" ")
        return if (parts.isNotEmpty() && !parts[0].matches(Regex("\\d+.*"))) {
            parts[0]
        } else {
            null
        }
    }

    private fun extractBgValue(text: String): Double? {
        // Try mmol/L pattern first (e.g., "6.0", "5.7")
        val mmolMatcher = BG_MMOL_PATTERN.matcher(text)
        if (mmolMatcher.find()) {
            val value = mmolMatcher.group(1)?.toDoubleOrNull()
            // Validate it's in reasonable mmol/L range (2.0 - 22.0)
            if (value != null && value in 2.0..22.0) {
                return value
            }
        }

        // Try mg/dL pattern and convert to mmol/L
        val mgdlMatcher = BG_MGDL_PATTERN.matcher(text)
        if (mgdlMatcher.find()) {
            val value = mgdlMatcher.group(1)?.toIntOrNull()
            // Validate it's in reasonable mg/dL range (40 - 400)
            if (value != null && value in 40..400) {
                // Convert mg/dL to mmol/L (divide by 18.018)
                return value / 18.018
            }
        }

        return null
    }

    private fun extractTrendArrow(text: String): TrendArrow {
        return when {
            text.contains("⇈") || text.contains("↑↑") -> TrendArrow.DOUBLE_UP
            text.contains("↑") -> TrendArrow.SINGLE_UP
            text.contains("↗") -> TrendArrow.FORTY_FIVE_UP
            text.contains("→") -> TrendArrow.FLAT
            text.contains("↘") -> TrendArrow.FORTY_FIVE_DOWN
            text.contains("↓") && !text.contains("↓↓") -> TrendArrow.SINGLE_DOWN
            text.contains("⇊") || text.contains("↓↓") -> TrendArrow.DOUBLE_DOWN
            text.contains("?") -> TrendArrow.NOT_COMPUTABLE
            text.contains("⚠") -> TrendArrow.RATE_OUT_OF_RANGE
            else -> TrendArrow.FLAT
        }
    }
}
