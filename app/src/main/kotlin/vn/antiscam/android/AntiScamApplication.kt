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
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return

        val alertChannel = NotificationChannel(
            CHANNEL_SCAM_ALERTS,
            "Cảnh báo lừa đảo",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Thông báo ưu tiên khi phát hiện tin nhắn hoặc " +
                "đường link nghi ngờ lừa đảo."
        }

        val statusChannel = NotificationChannel(
            CHANNEL_PROTECTION_STATUS,
            "Trạng thái bảo vệ",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Hiển thị khi ứng dụng đang giám sát tệp .apk và ứng dụng mới cài."
        }

        manager.createNotificationChannel(alertChannel)
        manager.createNotificationChannel(statusChannel)
    }

    companion object {
        const val CHANNEL_SCAM_ALERTS = "scam_alerts_high"
        const val CHANNEL_PROTECTION_STATUS = "protection_status"
    }
}
