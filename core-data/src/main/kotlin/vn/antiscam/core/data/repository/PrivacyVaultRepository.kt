package vn.antiscam.core.data.repository

import kotlinx.coroutines.flow.Flow
import vn.antiscam.core.data.local.dao.AlertHistoryDao
import vn.antiscam.core.data.local.dao.CustomRuleDao
import vn.antiscam.core.data.local.dao.FamilyGuardianDao
import vn.antiscam.core.data.local.dao.TrustedAppDao
import vn.antiscam.core.data.local.entity.AlertHistoryEntity
import vn.antiscam.core.data.local.entity.CustomRuleEntity
import vn.antiscam.core.data.local.entity.TrustedAppEntity
import vn.antiscam.core.data.preferences.SecurityPreferencesDataStore

/**
 * Local privacy vault facade coordinating alert history, custom blacklist/whitelist rules,
 * trusted apps, and full one-tap data wipe (Room + DataStore).
 */
class PrivacyVaultRepository(
    private val alertHistoryDao: AlertHistoryDao,
    private val trustedAppDao: TrustedAppDao,
    private val customRuleDao: CustomRuleDao,
    private val preferencesDataStore: SecurityPreferencesDataStore,
    private val familyGuardianDao: FamilyGuardianDao? = null
) {

    fun observeAlerts(): Flow<List<AlertHistoryEntity>> = alertHistoryDao.observeAll()

    fun observeBlacklist(): Flow<List<CustomRuleEntity>> =
        customRuleDao.observeByType(TYPE_BLACKLIST)

    fun observeWhitelist(): Flow<List<CustomRuleEntity>> =
        customRuleDao.observeByType(TYPE_WHITELIST)

    fun observeTrustedApps(): Flow<List<TrustedAppEntity>> = trustedAppDao.observeAll()

    suspend fun getBlacklistedEntries(): Set<String> =
        customRuleDao.getValuesByType(TYPE_BLACKLIST).toSet()

    suspend fun getWhitelistedDomains(): Set<String> =
        customRuleDao.getValuesByType(TYPE_WHITELIST).toSet()

    suspend fun addCustomRule(ruleType: String, rawValue: String): Boolean {
        require(ruleType == TYPE_BLACKLIST || ruleType == TYPE_WHITELIST) {
            "Unsupported ruleType: $ruleType"
        }
        val normalized = normalizeRuleValue(rawValue)
        if (normalized.isBlank()) return false

        customRuleDao.insert(
            CustomRuleEntity(
                ruleType = ruleType,
                value = normalized,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
        return true
    }

    suspend fun deleteCustomRule(id: Long) {
        customRuleDao.deleteById(id)
    }

    suspend fun removeTrustedApp(packageName: String) {
        trustedAppDao.deleteByPackageName(packageName)
    }

    /**
     * Permanently deletes all local Room tables and clears DataStore preferences.
     */
    suspend fun wipeAllData() {
        alertHistoryDao.deleteAll()
        trustedAppDao.deleteAll()
        customRuleDao.deleteAll()
        familyGuardianDao?.deleteAll()
        preferencesDataStore.clearAll()
    }

    private fun normalizeRuleValue(rawValue: String): String = rawValue
        .trim()
        .lowercase()
        .removePrefix("https://")
        .removePrefix("http://")
        .trimEnd('/')

    companion object {
        const val TYPE_BLACKLIST = "BLACKLIST"
        const val TYPE_WHITELIST = "WHITELIST"
    }
}
