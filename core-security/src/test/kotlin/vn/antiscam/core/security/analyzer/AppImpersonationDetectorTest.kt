package vn.antiscam.core.security.analyzer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.antiscam.core.security.model.InstallSourceCategory
import vn.antiscam.core.security.model.PackageAuditInput
import vn.antiscam.core.security.model.RiskLevel
import vn.antiscam.core.security.registry.OfficialAppCategory
import vn.antiscam.core.security.registry.OfficialVnAppEntry
import vn.antiscam.core.security.registry.OfficialVnAppsRegistry

class AppImpersonationDetectorTest {

    private val defaultRegistry = OfficialVnAppsRegistry()
    private val defaultAuditor = PackageSecurityAuditor()

    @Test
    fun `default registry covers government, EVN utilities, and at least 15 banks or wallets`() {
        val ids = defaultRegistry.entries.map { it.id }.toSet()
        val bankAndWalletCount = defaultRegistry.entries.count {
            it.category == OfficialAppCategory.BANKING ||
                it.category == OfficialAppCategory.EWALLET
        }

        assertTrue(ids.contains("vneid"))
        assertTrue(ids.contains("vssid"))
        assertTrue(ids.contains("etax"))
        assertTrue(ids.any { it.startsWith("evn") })
        assertTrue(
            bankAndWalletCount >= 15,
            "Expected >= 15 banks/wallets, got $bankAndWalletCount"
        )
    }

    @Test
    fun `flags fake VNeID display name with wrong package and lookalike as CRITICAL`() {
        val fakeVneid = PackageAuditInput(
            packageName = "com.fake.vneid.update",
            appLabel = "VNeID Dịch vụ công",
            installSourceCategory = InstallSourceCategory.SIDELOAD_BROWSER_OR_CHAT,
            installerPackageName = "com.zing.zalo"
        )

        val report = defaultAuditor.audit(fakeVneid)

        assertEquals(RiskLevel.CRITICAL, report.level)
        assertTrue(report.score >= 85)
        assertTrue(report.triggeredSignalIds.contains("IMP-01"))
        assertTrue(report.triggeredSignalIds.contains("IMP-03"))
        assertTrue(report.reasons.any { it.contains("Nghi vấn ứng dụng giả mạo") })
    }

    @Test
    fun `flags matching package with mismatched SHA-256 certificate even when user trusted`() {
        val validDigest = "AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:" +
            "AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99"
        val wrongDigest = "1122334455667788990011223344556677889900112233445566778899001122"

        val pinnedRegistry = OfficialVnAppsRegistry(
            entries = listOf(
                OfficialVnAppEntry(
                    id = "vneid",
                    appName = "VNeID",
                    aliases = listOf("VNeID"),
                    officialPackageName = "com.vnid",
                    sha256CertDigests = setOf(validDigest),
                    category = OfficialAppCategory.GOVERNMENT
                )
            )
        )
        val auditor = PackageSecurityAuditor(
            impersonationDetector = AppImpersonationDetector(pinnedRegistry)
        )

        val repackaged = PackageAuditInput(
            packageName = "com.vnid",
            appLabel = "VNeID",
            installSourceCategory = InstallSourceCategory.PLAY_STORE,
            signingSha256Digests = setOf(wrongDigest),
            isUserTrusted = true
        )
        val badReport = auditor.audit(repackaged)
        assertEquals(RiskLevel.CRITICAL, badReport.level)
        assertTrue(badReport.score >= 90)
        assertTrue(badReport.triggeredSignalIds.contains("IMP-02"))
        assertTrue(badReport.reasons.any { it.contains("Nghi vấn ứng dụng giả mạo") })

        val genuine = repackaged.copy(
            signingSha256Digests = setOf(OfficialVnAppsRegistry.normalizeSha256(validDigest)),
            isUserTrusted = false
        )
        val goodReport = auditor.audit(genuine)
        assertEquals(0, goodReport.score)
        assertEquals(RiskLevel.SAFE, goodReport.level)
    }

    @Test
    fun `flags sideloaded gov keyword app (IMP-04) and preinstall apk archive (IMP-05)`() {
        val govKeywordApp = PackageAuditInput(
            packageName = "com.helper.localtool",
            appLabel = "Công an hỗ trợ định danh",
            installSourceCategory = InstallSourceCategory.SIDELOAD_BROWSER_OR_CHAT
        )
        val imp04Signals = AppImpersonationDetector(defaultRegistry).detect(govKeywordApp)
        assertTrue(imp04Signals.any { it.id == "IMP-04" })

        val preinstallFake = PackageAuditInput(
            packageName = "com.dropper.app",
            appLabel = "VNeID Cập Nhật",
            installSourceCategory = InstallSourceCategory.SIDELOAD_UNKNOWN,
            isPreinstallApkArchive = true
        )
        val report = defaultAuditor.audit(preinstallFake)
        assertEquals(RiskLevel.CRITICAL, report.level)
        assertTrue(report.score >= 85)
        assertTrue(report.triggeredSignalIds.contains("IMP-05"))
    }

    @Test
    fun `does not false-positive on unrelated display names containing short alias substrings`() {
        assertNull(defaultRegistry.findByDisplayName("Seven Eleven"))
        assertNull(defaultRegistry.findByDisplayName("MacBook Guide"))
        assertNull(defaultRegistry.findByDisplayName("Note Pad"))

        val benignApp = PackageAuditInput(
            packageName = "com.example.seveneleven",
            appLabel = "Seven Eleven",
            installSourceCategory = InstallSourceCategory.PLAY_STORE
        )
        assertEquals(RiskLevel.SAFE, defaultAuditor.audit(benignApp).level)
    }

    @Test
    fun `flags fake bank display name with wrong package as IMP-01`() {
        val fakeBank = PackageAuditInput(
            packageName = "com.evil.wallet",
            appLabel = "Vietcombank Digibank",
            installSourceCategory = InstallSourceCategory.SIDELOAD_BROWSER_OR_CHAT
        )
        val signals = AppImpersonationDetector(defaultRegistry).detect(fakeBank)
        assertTrue(signals.any { it.id == "IMP-01" })
    }

    @Test
    fun `flags lookalike package name without matching display name as IMP-03`() {
        val lookalike = PackageAuditInput(
            packageName = "com.vneid.helper",
            appLabel = "Tien ich moi",
            installSourceCategory = InstallSourceCategory.SIDELOAD_UNKNOWN
        )
        val signals = AppImpersonationDetector(defaultRegistry).detect(lookalike)
        assertTrue(signals.any { it.id == "IMP-03" })
    }

    @Test
    fun `does not flag IMP-05 for preinstall apk with verified pinned SHA-256`() {
        val validDigest = "AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:" +
            "AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99"
        val pinnedRegistry = OfficialVnAppsRegistry(
            entries = listOf(
                OfficialVnAppEntry(
                    id = "vneid",
                    appName = "VNeID",
                    aliases = listOf("VNeID"),
                    officialPackageName = "com.vnid",
                    sha256CertDigests = setOf(validDigest),
                    category = OfficialAppCategory.GOVERNMENT
                )
            )
        )
        val detector = AppImpersonationDetector(pinnedRegistry)
        val verifiedApk = PackageAuditInput(
            packageName = "com.vnid",
            appLabel = "VNeID",
            installSourceCategory = InstallSourceCategory.SIDELOAD_UNKNOWN,
            isPreinstallApkArchive = true,
            signingSha256Digests = setOf(OfficialVnAppsRegistry.normalizeSha256(validDigest))
        )
        val signals = detector.detect(verifiedApk)
        assertTrue(signals.none { it.id == "IMP-05" || it.id == "IMP-02" })
    }

    @Test
    fun `skips impersonation checks for system apps`() {
        val systemApp = PackageAuditInput(
            packageName = "com.fake.vneid",
            appLabel = "VNeID",
            installSourceCategory = InstallSourceCategory.SYSTEM_APP,
            isSystemApp = true
        )
        assertTrue(AppImpersonationDetector(defaultRegistry).detect(systemApp).isEmpty())
    }
}
