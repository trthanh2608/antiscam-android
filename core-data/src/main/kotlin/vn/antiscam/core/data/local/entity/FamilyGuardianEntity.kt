package vn.antiscam.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "family_guardians")
data class FamilyGuardianEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val phoneNumber: String,
    val sharedSecretBase64: String,
    val pairedAtEpochMs: Long,
    val alertsEnabled: Boolean = true
)
