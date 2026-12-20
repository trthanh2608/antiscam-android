package vn.antiscam.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import vn.antiscam.core.data.local.entity.TrustedAppEntity

@Dao
interface TrustedAppDao {
    @Query("SELECT * FROM trusted_apps ORDER BY appLabel ASC")
    fun observeAll(): Flow<List<TrustedAppEntity>>

    @Query("SELECT packageName FROM trusted_apps")
    suspend fun getAllPackageNames(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TrustedAppEntity)

    @Query("DELETE FROM trusted_apps WHERE packageName = :packageName")
    suspend fun deleteByPackageName(packageName: String)

    @Query("DELETE FROM trusted_apps")
    suspend fun deleteAll()
}
