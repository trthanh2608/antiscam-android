package vn.antiscam.android.guardian

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import java.security.MessageDigest
import vn.antiscam.core.security.model.InstallSourceCategory
import vn.antiscam.core.security.model.PackageAuditInput
import vn.antiscam.core.security.registry.InstallSourceClassifier

/**
 * Maps Android PackageManager metadata (API 26-35) into pure Kotlin PackageAuditInput.
 * Supports both installed packages and pre-install .apk archive files.
 */
object AndroidPackageAuditMapper {

    fun fromInstalledPackage(context: Context, packageName: String): PackageAuditInput? {
        val pm = context.packageManager
        val pkgInfo = getInstalledPackageInfo(pm, packageName) ?: return null
        val appInfo = pkgInfo.applicationInfo ?: return null

        val isSystem = (appInfo.flags and SYSTEM_FLAGS) != 0
        val (installer, initiator) = queryInstallSource(pm, packageName)
        val sourceCategory = InstallSourceClassifier.classify(
            installerPackageName = installer,
            initiatingPackageName = initiator,
            isSystemApp = isSystem
        )

        val appLabel = appInfo.loadLabel(pm).toString().ifBlank { packageName }
        val hasLauncher = pm.getLaunchIntentForPackage(packageName) != null

        return buildAuditInput(
            pkgInfo = pkgInfo,
            appInfo = appInfo,
            appLabel = appLabel,
            sourceCategory = sourceCategory,
            installerPackageName = installer ?: initiator,
            hasLauncherActivity = hasLauncher,
            isSystemApp = isSystem,
            isPreinstallApkArchive = false
        )
    }

    fun fromApkFile(context: Context, apkPath: String): PackageAuditInput? {
        val pm = context.packageManager
        val pkgInfo = getArchivePackageInfo(pm, apkPath) ?: return null
        val appInfo = pkgInfo.applicationInfo ?: return null
        appInfo.sourceDir = apkPath
        appInfo.publicSourceDir = apkPath

        val appLabel = runCatching { appInfo.loadLabel(pm).toString() }
            .getOrDefault("")
            .ifBlank { pkgInfo.packageName }

        return buildAuditInput(
            pkgInfo = pkgInfo,
            appInfo = appInfo,
            appLabel = appLabel,
            sourceCategory = InstallSourceCategory.SIDELOAD_UNKNOWN,
            installerPackageName = null,
            hasLauncherActivity = true,
            isSystemApp = false,
            isPreinstallApkArchive = true
        )
    }

    private fun buildAuditInput(
        pkgInfo: PackageInfo,
        appInfo: ApplicationInfo,
        appLabel: String,
        sourceCategory: InstallSourceCategory,
        installerPackageName: String?,
        hasLauncherActivity: Boolean,
        isSystemApp: Boolean,
        isPreinstallApkArchive: Boolean
    ): PackageAuditInput {
        val requestedPerms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        val hasAccessibility = pkgInfo.services?.any {
            it.permission == Manifest.permission.BIND_ACCESSIBILITY_SERVICE
        } ?: false
        val hasDeviceAdmin = pkgInfo.receivers?.any {
            it.permission == Manifest.permission.BIND_DEVICE_ADMIN
        } ?: false
        val isDebuggable = (appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

        return PackageAuditInput(
            packageName = pkgInfo.packageName,
            appLabel = appLabel,
            installSourceCategory = sourceCategory,
            installerPackageName = installerPackageName,
            requestedPermissions = requestedPerms,
            hasAccessibilityService = hasAccessibility,
            hasDeviceAdminReceiver = hasDeviceAdmin,
            hasLauncherActivity = hasLauncherActivity,
            isDebuggable = isDebuggable,
            isSystemApp = isSystemApp,
            isPreinstallApkArchive = isPreinstallApkArchive,
            signingSha256Digests = extractSha256Digests(pkgInfo)
        )
    }

    private fun queryInstallSource(
        pm: PackageManager,
        packageName: String
    ): Pair<String?, String?> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val info = pm.getInstallSourceInfo(packageName)
            info.installingPackageName to info.initiatingPackageName
        } else {
            @Suppress("DEPRECATION")
            pm.getInstallerPackageName(packageName) to null
        }
    }.getOrDefault(null to null)

    private fun getInstalledPackageInfo(pm: PackageManager, packageName: String): PackageInfo? {
        val flags = auditPackageFlags()
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, flags)
            }
        }.getOrNull()
    }

    private fun getArchivePackageInfo(pm: PackageManager, apkPath: String): PackageInfo? {
        val flags = auditPackageFlags()
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkPath,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkPath, flags)
            }
        }.getOrNull()
    }

    private fun auditPackageFlags(): Int {
        val signingFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        return PackageManager.GET_PERMISSIONS or
            PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or
            signingFlag
    }

    private fun extractSha256Digests(pkgInfo: PackageInfo): Set<String> {
        val signatures: Array<Signature> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = pkgInfo.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            } ?: emptyArray()
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.signatures ?: emptyArray()
        }

        val digest = MessageDigest.getInstance("SHA-256")
        return signatures.map { sig ->
            digest.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    private const val SYSTEM_FLAGS =
        ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
}
