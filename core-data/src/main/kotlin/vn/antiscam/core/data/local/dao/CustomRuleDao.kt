package vn.antiscam.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import vn.antiscam.core.data.local.entity.CustomRuleEntity

@Dao
interface CustomRuleDao {
    @Query("SELECT * FROM custom_rules WHERE ruleType = :ruleType ORDER BY createdAtEpochMs DESC")
    fun observeByType(ruleType: String): Flow<List<CustomRuleEntity>>

    @Query("SELECT value FROM custom_rules WHERE ruleType = :ruleType")
    suspend fun getValuesByType(ruleType: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CustomRuleEntity): Long

    @Query("DELETE FROM custom_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM custom_rules")
    suspend fun deleteAll()
}
