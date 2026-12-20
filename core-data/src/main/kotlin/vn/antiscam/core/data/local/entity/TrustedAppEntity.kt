package vn.antiscam.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local user-managed whitelist of trusted apps that should be hidden from Module 2 warnings
 * (unless an exact-package SHA-256 certificate mismatch IMP-02 is detected).
 */
@Entity(tableName = "trusted_apps")
data class TrustedAppEntity(
    @PrimaryKey
    val packageName: String,
    val appLabel: String,
    val addedAtEpochMs: Long
)
