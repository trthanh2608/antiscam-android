package vn.antiscam.android.service

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import vn.antiscam.android.AntiScamApplication
import vn.antiscam.android.guardian.ApkDownloadWatcher
import vn.antiscam.android.receiver.PackageAddedReceiver

/**
 * Android 14/15 compliant specialUse foreground service keeping ApkDownloadWatcher
 * and dynamic PackageAddedReceiver active for real-time sideload and APK protection.
 */
class ProtectionForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var apkWatcher: ApkDownloadWatcher? = null
    private var packageReceiver: PackageAddedReceiver? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundSafely()
        startProtectionWatchers()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundSafely()
        if (apkWatcher == null) {
            startProtectionWatchers()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        apkWatcher?.stop()
        apkWatcher = null
        packageReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
        }
        packageReceiver = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundSafely() {
        val notification = buildStatusNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startProtectionWatchers() {
        val debouncer = (application as? AntiScamApplication)?.container?.apkScanDebouncer
        val watcher = if (debouncer != null) {
            ApkDownloadWatcher(applicationContext, serviceScope, debouncer)
        } else {
            ApkDownloadWatcher(applicationContext, serviceScope)
        }
        watcher.start()
        apkWatcher = watcher

        if (packageReceiver == null) {
            val receiver = PackageAddedReceiver()
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addDataScheme("package")
            }
            ContextCompat.registerReceiver(
                this,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            packageReceiver = receiver
        }
    }

    private fun buildStatusNotification(): Notification =
        NotificationCompat.Builder(this, AntiScamApplication.CHANNEL_PROTECTION_STATUS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("Lá Chắn Gia Đình đang bảo vệ")
            .setContentText("Đang giám sát tệp .apk tải về và ứng dụng mới cài (100% offline).")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()

    companion object {
        private const val NOTIFICATION_ID = 1001

        fun startSafely(context: Context) {
            val intent = Intent(context, ProtectionForegroundService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }
    }
}
