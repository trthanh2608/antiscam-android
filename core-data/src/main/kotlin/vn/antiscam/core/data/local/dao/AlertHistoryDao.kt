package vn.antiscam.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import vn.antiscam.core.data.local.entity.AlertHistoryEntity

@Dao
interface AlertHistoryDao {
    @Query("SELECT * FROM alert_history ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<AlertHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AlertHistoryEntity): Long

    @Query("DELETE FROM alert_history")
    suspend fun deleteAll()
}
