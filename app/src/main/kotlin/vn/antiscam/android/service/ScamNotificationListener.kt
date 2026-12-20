package vn.antiscam.android.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import vn.antiscam.android.AntiScamApplication
import vn.antiscam.android.MainActivity
import vn.antiscam.android.alert.CriticalAlertLauncher
import vn.antiscam.android.alert.FullScreenAlertPayload
import vn.antiscam.android.util.PermissionChecker
import vn.antiscam.core.data.local.entity.AlertHistoryEntity
import vn.antiscam.core.security.model.RiskLevel
import vn.antiscam.core.security.model.RiskReport
import vn.antiscam.core.security.model.ScanTextRequest
import vn.antiscam.core.security.util.TextNormalizer

/**
 * Passive RAM-only scanner for incoming SMS and messaging notifications.
 * Clean notifications (SAFE) are discarded immediately and never persisted or logged.
 */
class ScamNotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn ?: return
        if (notification.isOngoing) return

        val sourcePackage = notification.packageName ?: return
        if (sourcePackage == packageName || sourcePackage !in MONITORED_PACKAGES) return

        val extras = notification.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val body = (
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)
            )?.toString()?.trim().orEmpty()

        val combinedText = TextNormalizer.clampInput(
            listOf(title, body).filter { it.isNotBlank() }.joinToString(": ")
        )
        if (combinedText.isBlank()) return

        val app = application as? AntiScamApplication ?: return
        val container = app.container

        if (!container.cooldownTracker.shouldProcess(sourcePackage, combinedText)) {
            return
        }

        serviceScope.launch {
            val blacklist = container.privacyVaultRepository.getBlacklistedEntries()
            val whitelist = container.privacyVaultRepository.getWhitelistedDomains()

            val report = container.scamDetectionEngine.analyzeText(
                ScanTextRequest(
                    text = combinedText,
                    sender = title.ifBlank { null },
                    userWhitelistedDomains = whitelist,
                    userBlacklistedEntries = blacklist
                )
            )

            // RAM-only guarantee: SAFE notifications are never saved to disk or logged.
            if (report.level == RiskLevel.SAFE) {
                return@launch
            }

            val summaryReason = report.reasons.firstOrNull()
                ?: "Phát hiện nội dung có dấu hiệu lừa đảo."

            container.alertHistoryDao.insert(
                AlertHistoryEntity(
                    sourceType = "NOTIFICATION",
                    riskScore = report.score,
                    riskLevel = report.level.name,
                    summaryReason = summaryReason,
                    triggeredSignalIdsCsv = report.triggeredSignalIds.joinToString(","),
                    createdAtEpochMs = System.currentTimeMillis()
                )
            )

            when (report.level) {
                RiskLevel.CRITICAL -> {
                    CriticalAlertLauncher.launchCriticalAlert(
                        context = this@ScamNotificationListener,
                        payload = FullScreenAlertPayload(
                            title = "CẢNH BÁO TIN NHẮN LỪA ĐẢO",
                            score = report.score,
                            reasons = report.reasons,
                            potentialImpact = report.potentialImpact,
                            sourceType = "NOTIFICATION"
                        )
                    )
                }
                RiskLevel.HIGH -> postHighRiskNotification(report, summaryReason)
                else -> Unit
            }
        }
    }

    private fun postHighRiskNotification(report: RiskReport, summaryReason: String) {
        if (!PermissionChecker.isPostNotificationsGranted(this)) return
        val manager = getSystemService(NotificationManager::class.java) ?: return

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID_BASE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (report.level == RiskLevel.CRITICAL) {
            "CẢNH BÁO LỪA ĐẢO NGUY HIỂM (${report.score}/100)"
        } else {
            "Cảnh báo tin nhắn đáng ngờ (${report.score}/100)"
        }

        val alertNotification = NotificationCompat.Builder(
            this,
            AntiScamApplication.CHANNEL_SCAM_ALERTS
        )
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(summaryReason)
            .setStyle(NotificationCompat.BigTextStyle().bigText(summaryReason))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify((System.currentTimeMillis() % 10_000).toInt(), alertNotification)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID_BASE = 2001

        val MONITORED_PACKAGES: Set<String> = setOf(
            "com.zing.zalo",
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.android.mms",
            "com.facebook.orca",
            "org.telegram.messenger",
            "com.viber.voip"
        )
    }
}
