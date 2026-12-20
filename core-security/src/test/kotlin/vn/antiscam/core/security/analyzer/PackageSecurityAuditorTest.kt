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

    @Test
    fun `flags overlay permission APK-04 on sideloaded app`() {
        val input = PackageAuditInput(
            packageName = "com.example.floating",
            appLabel = "Screen Tool",
            installSourceCategory = InstallSourceCategory.SIDELOAD_UNKNOWN,
            requestedPermissions = setOf(PackageSecurityAuditor.PERM_SYSTEM_ALERT_WINDOW)
        )
        val ids = auditor.audit(input).triggeredSignalIds
        assertTrue(ids.contains("APK-01"))
        assertTrue(ids.contains("APK-04"))
    }

    @Test
    fun `flags READ_SMS APK-05 on non-exempt apps but exempts default SMS clients`() {
        val nonExempt = PackageAuditInput(
            packageName = "com.example.reader",
            appLabel = "Note Reader",
            installSourceCategory = InstallSourceCategory.PLAY_STORE,
            requestedPermissions = setOf(PackageSecurityAuditor.PERM_READ_SMS)
        )
        assertTrue(auditor.audit(nonExempt).triggeredSignalIds.contains("APK-05"))

        val exempt = nonExempt.copy(packageName = "com.google.android.apps.messaging")
        assertTrue("APK-05" !in auditor.audit(exempt).triggeredSignalIds)
    }

    @Test
    fun `flags REQUEST_INSTALL_PACKAGES APK-06 only outside trusted stores`() {
        val sideloaded = PackageAuditInput(
            packageName = "com.example.dropper",
            appLabel = "Helper",
            installSourceCategory = InstallSourceCategory.SIDELOAD_UNKNOWN,
            requestedPermissions = setOf(PackageSecurityAuditor.PERM_REQUEST_INSTALL_PACKAGES)
        )
        assertTrue(auditor.audit(sideloaded).triggeredSignalIds.contains("APK-06"))

        val playStore = sideloaded.copy(installSourceCategory = InstallSourceCategory.PLAY_STORE)
        assertTrue("APK-06" !in auditor.audit(playStore).triggeredSignalIds)
    }

    @Test
    fun `flags device admin APK-07 on non-system app`() {
        val input = PackageAuditInput(
            packageName = "com.example.locker",
            appLabel = "Locker",
            installSourceCategory = InstallSourceCategory.PLAY_STORE,
            hasDeviceAdminReceiver = true
        )
        assertTrue(auditor.audit(input).triggeredSignalIds.contains("APK-07"))
    }

    @Test
    fun `flags APK-09 for obfuscated package name and debuggable flag`() {
        val obfuscated = PackageAuditInput(
            packageName = "com.qwrtpsdfghjklzxc",
            appLabel = "Tool",
            installSourceCategory = InstallSourceCategory.PLAY_STORE
        )
        assertTrue(auditor.audit(obfuscated).triggeredSignalIds.contains("APK-09"))

        val debuggable = PackageAuditInput(
            packageName = "com.example.normal",
            appLabel = "Tool",
            installSourceCategory = InstallSourceCategory.PLAY_STORE,
            isDebuggable = true
        )
        assertTrue(auditor.audit(debuggable).triggeredSignalIds.contains("APK-09"))
    }

    @Test
    fun `InstallSourceClassifier handles additional OEM stores and system flag`() {
        assertEquals(
            InstallSourceCategory.OEM_APP_STORE,
            InstallSourceClassifier.classify("com.xiaomi.market")
        )
        assertEquals(
            InstallSourceCategory.OEM_APP_STORE,
            InstallSourceClassifier.classify("com.heytap.market")
        )
        assertEquals(
            InstallSourceCategory.SYSTEM_APP,
            InstallSourceClassifier.classify("com.example.unknown", isSystemApp = true)
        )
    }
}
