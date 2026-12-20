package vn.antiscam.android.guardian

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.antiscam.core.security.analyzer.PackageSecurityAuditor
import vn.antiscam.core.security.model.InstallSourceCategory
import vn.antiscam.core.security.model.PackageAuditInput
import vn.antiscam.core.security.model.RiskLevel
import vn.antiscam.core.security.model.RiskReport

enum class AppRiskGroup {
    DANGEROUS,
    CAUTION,
    TRUSTED
}

data class AuditedAppItem(
    val input: PackageAuditInput,
    val report: RiskReport,
    val group: AppRiskGroup,
    val sourceLabelVi: String,
    val permissionExplanationsVi: List<String>
)

/**
 * Audits all non-system installed applications off the main thread for AppGuardianScreen.
 */
object InstalledAppsScanner {

    suspend fun scanInstalledApps(
        context: Context,
        auditor: PackageSecurityAuditor,
        trustedPackages: Set<String>
    ): List<AuditedAppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val installedApps = queryInstalledApplications(pm)

        installedApps
            .filter { appInfo ->
                appInfo.packageName != context.packageName &&
                    (appInfo.flags and SYSTEM_FLAGS) == 0
            }
            .mapNotNull { appInfo ->
                val raw = AndroidPackageAuditMapper.fromInstalledPackage(
                    context,
                    appInfo.packageName
                ) ?: return@mapNotNull null

                val input = raw.copy(isUserTrusted = appInfo.packageName in trustedPackages)
                val report = auditor.audit(input)
                val group = when (report.level) {
                    RiskLevel.CRITICAL, RiskLevel.HIGH -> AppRiskGroup.DANGEROUS
                    RiskLevel.CAUTION -> AppRiskGroup.CAUTION
                    RiskLevel.SAFE -> AppRiskGroup.TRUSTED
                }

                AuditedAppItem(
                    input = input,
                    report = report,
                    group = group,
                    sourceLabelVi = describeInstallSourceVi(input.installSourceCategory),
                    permissionExplanationsVi = explainDangerousPermissionsVi(input)
                )
            }
            .sortedWith(
                compareBy<AuditedAppItem> { it.group.ordinal }
                    .thenByDescending { it.report.score }
                    .thenBy { it.input.appLabel.lowercase() }
            )
    }

    private fun queryInstalledApplications(pm: PackageManager): List<ApplicationInfo> =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(0)
            }
        }.getOrDefault(emptyList())

    fun describeInstallSourceVi(category: InstallSourceCategory): String = when (category) {
        InstallSourceCategory.PLAY_STORE -> "Cài từ cửa hàng Google Play"
        InstallSourceCategory.OEM_APP_STORE -> "Cài từ kho ứng dụng hãng máy"
        InstallSourceCategory.SIDELOAD_BROWSER_OR_CHAT -> "Cài từ bên ngoài (Zalo / Trình duyệt)"
        InstallSourceCategory.SIDELOAD_ADB -> "Cài qua máy tính"
        InstallSourceCategory.SIDELOAD_UNKNOWN -> "Cài từ nguồn không rõ"
        InstallSourceCategory.SYSTEM_APP -> "Ứng dụng có sẵn của máy"
    }

    fun explainDangerousPermissionsVi(input: PackageAuditInput): List<String> {
        val perms = input.requestedPermissions
        val explanations = mutableListOf<String>()
        if (input.hasAccessibilityService ||
            PackageSecurityAuditor.PERM_ACCESSIBILITY in perms
        ) {
            explanations.add(
                "Quyền điều khiển màn hình: có thể tự bấm nút chuyển tiền thay bạn."
            )
        }
        if (PackageSecurityAuditor.PERM_SYSTEM_ALERT_WINDOW in perms) {
            explanations.add(
                "Quyền vẽ đè màn hình: có thể che mờ màn hình ngân hàng để lừa thao tác."
            )
        }
        if (PackageSecurityAuditor.PERM_READ_SMS in perms ||
            PackageSecurityAuditor.PERM_RECEIVE_SMS in perms
        ) {
            explanations.add(
                "Quyền đọc tin nhắn SMS: có thể đọc trộm mã OTP ngân hàng."
            )
        }
        if (PackageSecurityAuditor.PERM_REQUEST_INSTALL_PACKAGES in perms &&
            input.installSourceCategory != InstallSourceCategory.PLAY_STORE
        ) {
            explanations.add(
                "Quyền cài ứng dụng khác: có thể tự tải thêm phần mềm độc hại."
            )
        }
        if (input.hasDeviceAdminReceiver ||
            PackageSecurityAuditor.PERM_DEVICE_ADMIN in perms
        ) {
            explanations.add(
                "Quyền quản trị thiết bị: khiến việc gỡ bỏ ứng dụng bị khóa lại."
            )
        }
        return explanations
    }

    private const val SYSTEM_FLAGS =
        ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
}
