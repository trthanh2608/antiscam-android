package vn.antiscam.android.guardian

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import vn.antiscam.android.AntiScamApplication
import vn.antiscam.android.MainActivity
import vn.antiscam.android.alert.CriticalAlertLauncher
import vn.antiscam.android.alert.FullScreenAlertPayload
import vn.antiscam.android.util.PermissionChecker
import vn.antiscam.core.security.model.RiskLevel
import vn.antiscam.core.security.model.RiskReport

/**
 * Posts high-priority local notifications for HIGH risky apps, and launches the full-screen
 * red alert + Vietnamese TTS warning immediately for CRITICAL detections.
 */
object GuardianAlertNotifier {

    private const val NOTIFICATION_ID_BASE = 3000

    fun notifyRiskyApp(
        context: Context,
        appLabel: String,
        report: RiskReport,
        isPreinstallApk: Boolean,
        packageName: String? = null
    ) {
        if (report.level == RiskLevel.CRITICAL) {
            val title = if (isPreinstallApk) {
                "CẢNH BÁO TỆP CÀI ĐẶT NGUY HIỂM: $appLabel"
            } else {
                "CẢNH BÁO ỨNG DỤNG GIẢ MẠO: $appLabel"
            }
            CriticalAlertLauncher.launchCriticalAlert(
                context = context,
                payload = FullScreenAlertPayload(
                    title = title,
                    score = report.score,
                    reasons = report.reasons,
                    potentialImpact = report.potentialImpact,
                    sourceType = if (isPreinstallApk) "APK_DOWNLOAD" else "PACKAGE_ADDED",
                    targetPackageName = if (isPreinstallApk) null else packageName,
                    isPreinstallApk = isPreinstallApk
                )
            )
            return
        }

        if (report.level != RiskLevel.HIGH) return
        if (!PermissionChecker.isPostNotificationsGranted(context)) return

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_BASE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subject = if (isPreinstallApk) "tệp .apk vừa tải" else "ứng dụng mới cài"
        val title = "Cảnh báo $subject: $appLabel (${report.score}/100)"
        val reason = report.reasons.firstOrNull()
            ?: "Phát hiện dấu hiệu ứng dụng không an toàn."

        val notification = NotificationCompat.Builder(
            context,
            AntiScamApplication.CHANNEL_SCAM_ALERTS
        )
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(reason)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reason))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(
            NOTIFICATION_ID_BASE + ((System.currentTimeMillis() % 999).toInt()),
            notification
        )
    }
}
