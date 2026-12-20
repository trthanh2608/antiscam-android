package vn.antiscam.android.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import vn.antiscam.android.AntiScamApplication
import vn.antiscam.android.guardian.AndroidPackageAuditMapper
import vn.antiscam.android.guardian.GuardianAlertNotifier
import vn.antiscam.core.data.local.entity.AlertHistoryEntity
import vn.antiscam.core.security.model.RiskLevel

/**
 * Audits newly installed or updated packages via ACTION_PACKAGE_ADDED / ACTION_PACKAGE_REPLACED.
 */
class PackageAddedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_PACKAGE_ADDED && action != Intent.ACTION_PACKAGE_REPLACED) {
            return
        }
        val pkgName = intent.data?.schemeSpecificPart ?: return
        if (pkgName == context.packageName) return

        val app = context.applicationContext as? AntiScamApplication ?: return
        val container = app.container
        if (!container.apkScanDebouncer.shouldScan("pkg:$pkgName")) {
            return
        }
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val trustedSet = container.trustedAppDao.getAllPackageNames().toSet()
                val rawInput = AndroidPackageAuditMapper.fromInstalledPackage(context, pkgName)
                    ?: return@launch
                val auditInput = rawInput.copy(isUserTrusted = pkgName in trustedSet)
                val report = container.packageSecurityAuditor.audit(auditInput)

                if (report.level == RiskLevel.SAFE) return@launch

                val summaryReason = report.reasons.firstOrNull()
                    ?: "Ứng dụng mới cài đặt có dấu hiệu không an toàn."

                container.alertHistoryDao.insert(
                    AlertHistoryEntity(
                        sourceType = "PACKAGE_ADDED",
                        riskScore = report.score,
                        riskLevel = report.level.name,
                        summaryReason = "${auditInput.appLabel}: $summaryReason",
                        triggeredSignalIdsCsv = report.triggeredSignalIds.joinToString(","),
                        createdAtEpochMs = System.currentTimeMillis()
                    )
                )

                GuardianAlertNotifier.notifyRiskyApp(
                    context = context,
                    appLabel = auditInput.appLabel,
                    report = report,
                    isPreinstallApk = false,
                    packageName = pkgName
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
