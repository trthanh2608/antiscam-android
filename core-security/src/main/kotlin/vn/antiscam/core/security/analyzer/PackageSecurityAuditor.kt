package vn.antiscam.core.security.analyzer

import vn.antiscam.core.security.engine.RiskScoreAggregator
import vn.antiscam.core.security.model.InstallSourceCategory
import vn.antiscam.core.security.model.PackageAuditInput
import vn.antiscam.core.security.model.RiskLevel
import vn.antiscam.core.security.model.RiskReport
import vn.antiscam.core.security.model.SignalCategory
import vn.antiscam.core.security.model.TriggeredSignal

/**
 * Evaluates install source, Banking Trojan permission matrix, and suspicious metadata
 * (APK-01..APK-09) in pure Kotlin without Android SDK dependencies.
 */
class PackageSecurityAuditor(
    private val riskScoreAggregator: RiskScoreAggregator = RiskScoreAggregator(),
    private val impersonationDetector: AppImpersonationDetector = AppImpersonationDetector()
) {

    fun audit(
        input: PackageAuditInput,
        additionalSignals: List<TriggeredSignal> = emptyList()
    ): RiskReport {
        val signals = (
            collectSignals(input) +
                impersonationDetector.detect(input) +
                additionalSignals
            ).distinctBy { it.id }
        val aggregated = riskScoreAggregator.aggregate(
            signals = signals,
            isFullyWhitelisted = input.isUserTrusted
        )

        if (aggregated.level == RiskLevel.SAFE) {
            return aggregated
        }

        val hasLethalCombo = signals.any { it.id == "APK-08" }
        val hasImpersonation = signals.any { it.category == SignalCategory.IMPERSONATION }

        val impact = when {
            hasImpersonation ->
                "Ứng dụng này có dấu hiệu giả mạo cơ quan nhà nước hoặc ngân hàng để " +
                    "đánh cắp mật khẩu và mã OTP."
            hasLethalCombo ->
                "Ứng dụng cài từ ngoài này xin tổ hợp quyền chiếm điều khiển màn hình và " +
                    "đọc tin nhắn OTP, rất giống mã độc ngân hàng."
            aggregated.level == RiskLevel.CRITICAL || aggregated.level == RiskLevel.HIGH ->
                "Ứng dụng có thể theo dõi màn hình, đọc trộm tin nhắn hoặc gây khó khăn khi gỡ."
            else ->
                "Ứng dụng cài từ ngoài cửa hàng Google Play hoặc xin quyền nhạy cảm, cần kiểm tra."
        }

        val actions = if (input.isPreinstallApkArchive) {
            listOf(
                "KHÔNG bấm cài đặt tệp .apk này và hãy xóa khỏi thư mục Tải xuống.",
                "Chỉ cài ứng dụng chính thức từ cửa hàng Google Play."
            )
        } else {
            listOf(
                "Mở trang thông tin ứng dụng để tắt các quyền nhạy cảm và Gỡ cài đặt ngay.",
                "Nếu không tự gỡ được, hãy bấm gọi người thân nhờ kiểm tra giúp."
            )
        }

        return aggregated.copy(
            potentialImpact = impact,
            recommendedActions = actions,
            supportGuidance = "Bấm nút Gọi người thân để hỏi lại con cháu " +
                "trước khi giữ lại ứng dụng."
        )
    }

    internal fun collectSignals(input: PackageAuditInput): List<TriggeredSignal> {
        if (input.isSystemApp) return emptyList()

        val signals = mutableListOf<TriggeredSignal>()
        val perms = input.requestedPermissions

        val isSideloaded = !input.isPreinstallApkArchive &&
            input.installSourceCategory in SIDELOAD_CATEGORIES

        if (isSideloaded) {
            signals.add(
                TriggeredSignal(
                    id = "APK-01",
                    category = SignalCategory.APK,
                    weight = 25,
                    reasonVi = "Ứng dụng cài từ ngoài cửa hàng Google Play " +
                        "(${describeSource(input.installSourceCategory)})."
                )
            )
        }

        if (input.isPreinstallApkArchive) {
            signals.add(
                TriggeredSignal(
                    id = "APK-02",
                    category = SignalCategory.APK,
                    weight = 20,
                    reasonVi = "Tệp cài đặt .apk tải từ bên ngoài, chưa qua kiểm duyệt Google Play."
                )
            )
        }

        val hasAccessibility = input.hasAccessibilityService ||
            PERM_ACCESSIBILITY in perms
        if (hasAccessibility) {
            signals.add(
                TriggeredSignal(
                    id = "APK-03",
                    category = SignalCategory.APK,
                    weight = 30,
                    reasonVi = "Xin quyền điều khiển màn hình và bấm nút thay bạn."
                )
            )
        }

        val hasOverlay = PERM_SYSTEM_ALERT_WINDOW in perms
        if (hasOverlay) {
            signals.add(
                TriggeredSignal(
                    id = "APK-04",
                    category = SignalCategory.APK,
                    weight = 20,
                    reasonVi = "Xin quyền vẽ đè lên màn hình ứng dụng khác (dễ che thao tác)."
                )
            )
        }

        val hasReadSms = (PERM_READ_SMS in perms || PERM_RECEIVE_SMS in perms) &&
            input.packageName !in EXEMPT_SMS_PACKAGES
        if (hasReadSms) {
            signals.add(
                TriggeredSignal(
                    id = "APK-05",
                    category = SignalCategory.APK,
                    weight = 25,
                    reasonVi = "Xin quyền đọc tin nhắn SMS (có thể đọc trộm mã OTP ngân hàng)."
                )
            )
        }

        val isTrustedStore = input.installSourceCategory == InstallSourceCategory.PLAY_STORE ||
            input.installSourceCategory == InstallSourceCategory.OEM_APP_STORE
        if (PERM_REQUEST_INSTALL_PACKAGES in perms && !isTrustedStore) {
            signals.add(
                TriggeredSignal(
                    id = "APK-06",
                    category = SignalCategory.APK,
                    weight = 20,
                    reasonVi = "Xin quyền tự động tải và cài đặt thêm ứng dụng khác."
                )
            )
        }

        val hasDeviceAdmin = input.hasDeviceAdminReceiver || PERM_DEVICE_ADMIN in perms
        if (hasDeviceAdmin) {
            signals.add(
                TriggeredSignal(
                    id = "APK-07",
                    category = SignalCategory.APK,
                    weight = 25,
                    reasonVi = "Xin quyền quản trị thiết bị khiến người dùng rất khó gỡ bỏ."
                )
            )
        }

        val hasLethalCombo = (isSideloaded || input.isPreinstallApkArchive) &&
            hasAccessibility &&
            (hasOverlay || hasReadSms || hasDeviceAdmin)
        if (hasLethalCombo) {
            signals.add(
                TriggeredSignal(
                    id = "APK-08",
                    category = SignalCategory.APK,
                    weight = 45,
                    reasonVi = "Tổ hợp quyền nguy hiểm của mã độc ngân hàng: " +
                        "cài ngoài + điều khiển màn hình + đọc OTP/che màn hình."
                )
            )
        }

        if (!input.hasLauncherActivity ||
            input.isDebuggable ||
            isObfuscatedPackageName(input.packageName)
        ) {
            signals.add(
                TriggeredSignal(
                    id = "APK-09",
                    category = SignalCategory.APK,
                    weight = 15,
                    reasonVi = "Ứng dụng ẩn biểu tượng hoặc có cấu trúc bất thường."
                )
            )
        }

        return signals
    }

    private fun describeSource(category: InstallSourceCategory): String = when (category) {
        InstallSourceCategory.SIDELOAD_BROWSER_OR_CHAT -> "Zalo / Trình duyệt"
        InstallSourceCategory.SIDELOAD_ADB -> "cài qua máy tính"
        else -> "nguồn không xác định"
    }

    private fun isObfuscatedPackageName(packageName: String): Boolean {
        val segments = packageName.split('.').filter { it.isNotBlank() }
        if (segments.size < 2) return true
        val last = segments.last()
        return last.length >= 12 && last.none { it in VOWELS }
    }

    companion object {
        const val PERM_ACCESSIBILITY = "android.permission.BIND_ACCESSIBILITY_SERVICE"
        const val PERM_SYSTEM_ALERT_WINDOW = "android.permission.SYSTEM_ALERT_WINDOW"
        const val PERM_READ_SMS = "android.permission.READ_SMS"
        const val PERM_RECEIVE_SMS = "android.permission.RECEIVE_SMS"
        const val PERM_REQUEST_INSTALL_PACKAGES = "android.permission.REQUEST_INSTALL_PACKAGES"
        const val PERM_DEVICE_ADMIN = "android.permission.BIND_DEVICE_ADMIN"

        private val VOWELS = setOf('a', 'e', 'i', 'o', 'u', 'y')

        private val SIDELOAD_CATEGORIES = setOf(
            InstallSourceCategory.SIDELOAD_BROWSER_OR_CHAT,
            InstallSourceCategory.SIDELOAD_ADB,
            InstallSourceCategory.SIDELOAD_UNKNOWN
        )

        private val EXEMPT_SMS_PACKAGES = setOf(
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.android.mms"
        )
    }
}
