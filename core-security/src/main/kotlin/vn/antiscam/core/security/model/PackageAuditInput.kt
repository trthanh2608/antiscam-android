package vn.antiscam.core.security.model

/**
 * Classification of where an installed Android package originated from.
 */
enum class InstallSourceCategory {
    PLAY_STORE,
    OEM_APP_STORE,
    SIDELOAD_BROWSER_OR_CHAT,
    SIDELOAD_ADB,
    SIDELOAD_UNKNOWN,
    SYSTEM_APP
}

/**
 * Pure Kotlin representation of an installed app or pre-install .apk archive
 * mapped from Android PackageManager (API 26-35).
 */
data class PackageAuditInput(
    val packageName: String,
    val appLabel: String,
    val installSourceCategory: InstallSourceCategory,
    val installerPackageName: String? = null,
    val requestedPermissions: Set<String> = emptySet(),
    val hasAccessibilityService: Boolean = false,
    val hasDeviceAdminReceiver: Boolean = false,
    val hasLauncherActivity: Boolean = true,
    val isDebuggable: Boolean = false,
    val isSystemApp: Boolean = false,
    val isPreinstallApkArchive: Boolean = false,
    val signingSha256Digests: Set<String> = emptySet(),
    val isUserTrusted: Boolean = false
)
