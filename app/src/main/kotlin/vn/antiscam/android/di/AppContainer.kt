package vn.antiscam.android.di

import android.content.Context
import vn.antiscam.android.education.ScamEducationRepository
import vn.antiscam.android.guardian.ApkScanDebouncer
import vn.antiscam.android.rulepack.RulepackSyncManager
import vn.antiscam.android.service.NotificationCooldownTracker
import vn.antiscam.core.data.local.AntiScamDatabase
import vn.antiscam.core.data.preferences.SecurityPreferencesDataStore
import vn.antiscam.core.data.repository.PrivacyVaultRepository
import vn.antiscam.core.security.analyzer.PackageSecurityAuditor
import vn.antiscam.core.security.engine.ScamDetectionEngine

/**
 * Lightweight manual dependency container keeping all dependencies explicit and offline.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AntiScamDatabase by lazy { AntiScamDatabase.create(appContext) }
    val alertHistoryDao by lazy { database.alertHistoryDao() }
    val trustedAppDao by lazy { database.trustedAppDao() }
    val customRuleDao by lazy { database.customRuleDao() }
    val familyGuardianDao by lazy { database.familyGuardianDao() }
    val preferencesDataStore: SecurityPreferencesDataStore by lazy {
        SecurityPreferencesDataStore(appContext)
    }
    val privacyVaultRepository: PrivacyVaultRepository by lazy {
        PrivacyVaultRepository(
            alertHistoryDao = alertHistoryDao,
            trustedAppDao = trustedAppDao,
            customRuleDao = customRuleDao,
            preferencesDataStore = preferencesDataStore,
            familyGuardianDao = familyGuardianDao
        )
    }
    val rulepackSyncManager: RulepackSyncManager by lazy {
        RulepackSyncManager.create(appContext)
    }
    val scamDetectionEngine: ScamDetectionEngine by lazy {
        ScamDetectionEngine(rulepackProvider = { rulepackSyncManager.getActiveRulepack() })
    }
    val packageSecurityAuditor: PackageSecurityAuditor by lazy { PackageSecurityAuditor() }
    val scamEducationRepository: ScamEducationRepository by lazy {
        ScamEducationRepository(appContext)
    }
    val apkScanDebouncer: ApkScanDebouncer by lazy { ApkScanDebouncer() }
    val cooldownTracker: NotificationCooldownTracker by lazy { NotificationCooldownTracker() }
}
