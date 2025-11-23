package com.bgbridge.model

import kotlinx.serialization.Serializable

// Room annotations removed for testing (KAPT issues)
// import androidx.room.Entity
// import androidx.room.PrimaryKey

// @Entity(tableName = "bg_samples")
@Serializable
data class BgSample(
    // @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long,
    val bgMmol: Double,
    val trend: String,
    val patientName: String = "BloodyMaja"
) {
    fun getTrendArrow(): TrendArrow {
        return TrendArrow.entries.find { it.name == trend } ?: TrendArrow.NONE
    }
}
