package vn.antiscam.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores only flagged alerts (CAUTION/HIGH/CRITICAL). Clean messages are RAM-only and never persisted.
 */
@Entity(tableName = "alert_history")
data class AlertHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sourceType: String,
    val riskScore: Int,
    val riskLevel: String,
    val summaryReason: String,
    val triggeredSignalIdsCsv: String,
    val createdAtEpochMs: Long,
)
