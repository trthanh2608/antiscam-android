package vn.antiscam.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import vn.antiscam.core.data.local.entity.FamilyGuardianEntity

@Dao
interface FamilyGuardianDao {
    @Query("SELECT * FROM family_guardians ORDER BY pairedAtEpochMs ASC")
    fun observeAll(): Flow<List<FamilyGuardianEntity>>

    @Query("SELECT * FROM family_guardians ORDER BY pairedAtEpochMs ASC")
    suspend fun getAll(): List<FamilyGuardianEntity>

    @Query("SELECT COUNT(*) FROM family_guardians")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FamilyGuardianEntity): Long

    @Query("UPDATE family_guardians SET alertsEnabled = :enabled WHERE id = :id")
    suspend fun updateAlertsEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM family_guardians WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM family_guardians")
    suspend fun deleteAll()
}
