package vn.antiscam.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import vn.antiscam.core.data.local.dao.AlertHistoryDao
import vn.antiscam.core.data.local.entity.AlertHistoryEntity

@Database(
    entities = [AlertHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AntiScamDatabase : RoomDatabase() {
    abstract fun alertHistoryDao(): AlertHistoryDao
}
