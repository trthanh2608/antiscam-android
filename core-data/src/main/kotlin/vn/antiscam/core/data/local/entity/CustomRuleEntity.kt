package vn.antiscam.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * User-configured URL, domain, or phone number entry for local BLACKLIST or WHITELIST rules.
 */
@Entity(tableName = "custom_rules")
data class CustomRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val ruleType: String,
    val value: String,
    val createdAtEpochMs: Long
)
