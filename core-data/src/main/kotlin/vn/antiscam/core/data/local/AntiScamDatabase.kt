package vn.antiscam.core.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import vn.antiscam.core.data.local.dao.AlertHistoryDao
import vn.antiscam.core.data.local.dao.TrustedAppDao
import vn.antiscam.core.data.local.entity.AlertHistoryEntity
import vn.antiscam.core.data.local.entity.TrustedAppEntity

@Database(
    entities = [AlertHistoryEntity::class, TrustedAppEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AntiScamDatabase : RoomDatabase() {
    abstract fun alertHistoryDao(): AlertHistoryDao
    abstract fun trustedAppDao(): TrustedAppDao

    companion object {
        fun create(context: Context): AntiScamDatabase = Room.databaseBuilder(
            context.applicationContext,
            AntiScamDatabase::class.java,
            "antiscam.db"
        )
            .fallbackToDestructiveMigration()
            .build()
    }
}
