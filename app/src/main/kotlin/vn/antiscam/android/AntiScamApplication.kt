package vn.antiscam.android

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import vn.antiscam.android.di.AppContainer

class AntiScamApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createAlertNotificationChannel()
    }

    private fun createAlertNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_SCAM_ALERTS,
            "Cảnh báo lừa đảo",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Thông báo ưu tiên khi phát hiện tin nhắn hoặc " +
                "đường link nghi ngờ lừa đảo."
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_SCAM_ALERTS = "scam_alerts_high"
    }
}
