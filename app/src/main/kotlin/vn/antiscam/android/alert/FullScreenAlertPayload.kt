package vn.antiscam.android.alert

import android.content.Intent

/**
 * Serializable alert payload passed via Intent extras into FullScreenAlertActivity.
 */
data class FullScreenAlertPayload(
    val title: String,
    val score: Int,
    val reasons: List<String>,
    val potentialImpact: String,
    val sourceType: String,
    val targetPackageName: String? = null,
    val isPreinstallApk: Boolean = false
) {

    fun putIntoIntent(intent: Intent) {
        intent.putExtra(EXTRA_TITLE, title)
        intent.putExtra(EXTRA_SCORE, score)
        intent.putStringArrayListExtra(EXTRA_REASONS, ArrayList(reasons))
        intent.putExtra(EXTRA_IMPACT, potentialImpact)
        intent.putExtra(EXTRA_SOURCE_TYPE, sourceType)
        if (!targetPackageName.isNullOrBlank()) {
            intent.putExtra(EXTRA_TARGET_PACKAGE, targetPackageName)
        }
        intent.putExtra(EXTRA_IS_PREINSTALL_APK, isPreinstallApk)
    }

    companion object {
        private const val EXTRA_TITLE = "alert_title"
        private const val EXTRA_SCORE = "alert_score"
        private const val EXTRA_REASONS = "alert_reasons"
        private const val EXTRA_IMPACT = "alert_impact"
        private const val EXTRA_SOURCE_TYPE = "alert_source_type"
        private const val EXTRA_TARGET_PACKAGE = "alert_target_package"
        private const val EXTRA_IS_PREINSTALL_APK = "alert_is_preinstall_apk"

        fun fromIntent(intent: Intent?): FullScreenAlertPayload {
            val title = intent?.getStringExtra(EXTRA_TITLE)
                ?: "CẢNH BÁO NGUY CƠ LỪA ĐẢO RẤT CAO"
            val score = intent?.getIntExtra(EXTRA_SCORE, 90) ?: 90
            val reasons = intent?.getStringArrayListExtra(EXTRA_REASONS)?.toList()
                ?.takeIf { it.isNotEmpty() }
                ?: listOf("Phát hiện dấu hiệu giả mạo hoặc chiếm quyền thiết bị.")
            val impact = intent?.getStringExtra(EXTRA_IMPACT)
                ?: "Kẻ gian có thể đọc trộm mã OTP hoặc lấy tiền trong tài khoản ngân hàng."
            val sourceType = intent?.getStringExtra(EXTRA_SOURCE_TYPE) ?: "CRITICAL"
            val targetPackage = intent?.getStringExtra(EXTRA_TARGET_PACKAGE)
            val isPreinstall = intent?.getBooleanExtra(EXTRA_IS_PREINSTALL_APK, false) ?: false

            return FullScreenAlertPayload(
                title = title,
                score = score,
                reasons = reasons,
                potentialImpact = impact,
                sourceType = sourceType,
                targetPackageName = targetPackage,
                isPreinstallApk = isPreinstall
            )
        }
    }
}
