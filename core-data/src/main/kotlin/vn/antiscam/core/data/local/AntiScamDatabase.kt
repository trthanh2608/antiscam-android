package vn.antiscam.core.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import vn.antiscam.core.data.local.dao.AlertHistoryDao
import vn.antiscam.core.data.local.dao.CustomRuleDao
import vn.antiscam.core.data.local.dao.FamilyGuardianDao
import vn.antiscam.core.data.local.dao.TrustedAppDao
import vn.antiscam.core.data.local.entity.AlertHistoryEntity
import vn.antiscam.core.data.local.entity.CustomRuleEntity
import vn.antiscam.core.data.local.entity.FamilyGuardianEntity
import vn.antiscam.core.data.local.entity.TrustedAppEntity

@Database(
    entities = [
        AlertHistoryEntity::class,
        TrustedAppEntity::class,
        CustomRuleEntity::class,
        FamilyGuardianEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AntiScamDatabase : RoomDatabase() {
    abstract fun alertHistoryDao(): AlertHistoryDao
    abstract fun trustedAppDao(): TrustedAppDao
    abstract fun customRuleDao(): CustomRuleDao
    abstract fun familyGuardianDao(): FamilyGuardianDao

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
