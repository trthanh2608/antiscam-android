package vn.antiscam.core.security.analyzer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.antiscam.core.security.model.InstallSourceCategory
import vn.antiscam.core.security.model.PackageAuditInput
import vn.antiscam.core.security.model.RiskLevel
import vn.antiscam.core.security.registry.InstallSourceClassifier

class PackageSecurityAuditorTest {

    private val auditor = PackageSecurityAuditor()

    @Test
    fun `classifies Play Store, OEM stores, browser or chat sideload, ADB, and unknown`() {
        assertEquals(
            InstallSourceCategory.PLAY_STORE,
            InstallSourceClassifier.classify("com.android.vending")
        )
        assertEquals(
            InstallSourceCategory.OEM_APP_STORE,
            InstallSourceClassifier.classify("com.sec.android.app.samsungapps")
        )
        assertEquals(
            InstallSourceCategory.SIDELOAD_BROWSER_OR_CHAT,
            InstallSourceClassifier.classify(
                installerPackageName = "com.google.android.packageinstaller",
                initiatingPackageName = "com.zing.zalo"
            )
        )
        assertEquals(
            InstallSourceCategory.SIDELOAD_ADB,
            InstallSourceClassifier.classify("com.android.shell")
        )
        assertEquals(
            InstallSourceCategory.SIDELOAD_UNKNOWN,
            InstallSourceClassifier.classify(null)
        )
    }

    @Test
    fun `flags sideloaded banking trojan lethal combo as CRITICAL`() {
        val trojan = PackageAuditInput(
            packageName = "com.fake.vneid",
            appLabel = "Cap nhat VNeID",
            installSourceCategory = InstallSourceCategory.SIDELOAD_BROWSER_OR_CHAT,
            installerPackageName = "com.zing.zalo",
            requestedPermissions = setOf(
                PackageSecurityAuditor.PERM_SYSTEM_ALERT_WINDOW,
                PackageSecurityAuditor.PERM_READ_SMS,
                PackageSecurityAuditor.PERM_REQUEST_INSTALL_PACKAGES
            ),
            hasAccessibilityService = true,
            hasDeviceAdminReceiver = true,
            hasLauncherActivity = false
        )

        val report = auditor.audit(trojan)

        assertEquals(RiskLevel.CRITICAL, report.level)
        assertTrue(report.score >= 85)
        assertTrue(report.triggeredSignalIds.contains("APK-01"))
        assertTrue(report.triggeredSignalIds.contains("APK-03"))
        assertTrue(report.triggeredSignalIds.contains("APK-08"))
    }

    @Test
    fun `flags pre-install apk archive with dangerous permissions`() {
        val apkArchive = PackageAuditInput(
            packageName = "com.evil.dropper",
            appLabel = "eTax Update",
            installSourceCategory = InstallSourceCategory.SIDELOAD_UNKNOWN,
            isPreinstallApkArchive = true,
            requestedPermissions = setOf(
                PackageSecurityAuditor.PERM_SYSTEM_ALERT_WINDOW,
                PackageSecurityAuditor.PERM_READ_SMS
            ),
            hasAccessibilityService = true
        )

        val report = auditor.audit(apkArchive)

        assertEquals(RiskLevel.CRITICAL, report.level)
        assertTrue(report.triggeredSignalIds.contains("APK-02"))
        assertTrue(report.triggeredSignalIds.contains("APK-08"))
        assertTrue(report.recommendedActions.first().contains("KHÔNG bấm cài đặt"))
    }

    @Test
    fun `Play Store app with no dangerous permissions is SAFE`() {
        val playApp = PackageAuditInput(
            packageName = "vn.com.techcombank.bb.app",
            appLabel = "Techcombank Mobile",
            installSourceCategory = InstallSourceCategory.PLAY_STORE,
            installerPackageName = "com.android.vending",
            requestedPermissions = setOf("android.permission.CAMERA")
        )

        val report = auditor.audit(playApp)

        assertEquals(0, report.score)
        assertEquals(RiskLevel.SAFE, report.level)
    }

    @Test
    fun `system apps and user-trusted apps are marked SAFE`() {
        val systemSms = PackageAuditInput(
            packageName = "com.google.android.apps.messaging",
            appLabel = "Messages",
            installSourceCategory = InstallSourceCategory.SYSTEM_APP,
            isSystemApp = true,
            requestedPermissions = setOf(PackageSecurityAuditor.PERM_READ_SMS)
        )
        assertEquals(RiskLevel.SAFE, auditor.audit(systemSms).level)

        val trustedSideload = PackageAuditInput(
            packageName = "org.example.custom",
            appLabel = "Custom Tool",
            installSourceCategory = InstallSourceCategory.SIDELOAD_ADB,
            isUserTrusted = true
        )
        assertEquals(RiskLevel.SAFE, auditor.audit(trustedSideload).level)
    }
}
