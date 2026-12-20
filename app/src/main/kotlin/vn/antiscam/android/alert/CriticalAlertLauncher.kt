package vn.antiscam.android.alert

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import vn.antiscam.android.AntiScamApplication
import vn.antiscam.android.ui.alert.FullScreenAlertActivity
import vn.antiscam.android.util.PermissionChecker

/**
 * Triggers FullScreenAlertActivity immediately for CRITICAL alerts via full-screen intent
 * notification plus a safe direct startActivity attempt so it appears within <= 2 seconds.
 */
object CriticalAlertLauncher {

    private const val FULL_SCREEN_NOTIFICATION_ID = 4001

    fun launchCriticalAlert(context: Context, payload: FullScreenAlertPayload) {
        val alertIntent = Intent(context, FullScreenAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            payload.putIntoIntent(this)
        }

        if (PermissionChecker.isPostNotificationsGranted(context)) {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (manager != null) {
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    FULL_SCREEN_NOTIFICATION_ID,
                    alertIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val summary = payload.reasons.firstOrNull()
                    ?: "Phát hiện nguy cơ lừa đảo rất cao."
                val notification = NotificationCompat.Builder(
                    context,
                    AntiScamApplication.CHANNEL_SCAM_ALERTS
                )
                    .setSmallIcon(android.R.drawable.ic_dialog_alert)
                    .setContentTitle("🚨 ${payload.title} (${payload.score}/100)")
                    .setContentText(summary)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setAutoCancel(true)
                    .setFullScreenIntent(pendingIntent, true)
                    .setContentIntent(pendingIntent)
                    .build()

                manager.notify(FULL_SCREEN_NOTIFICATION_ID, notification)
            }
        }

        // Best-effort direct launch for immediate visibility when app/screen is interactive
        runCatching {
            context.startActivity(alertIntent)
        }
    }
}
