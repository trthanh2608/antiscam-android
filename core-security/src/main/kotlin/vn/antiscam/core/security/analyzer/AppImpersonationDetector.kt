package vn.antiscam.core.security.analyzer

import vn.antiscam.core.security.model.InstallSourceCategory
import vn.antiscam.core.security.model.PackageAuditInput
import vn.antiscam.core.security.model.SignalCategory
import vn.antiscam.core.security.model.TriggeredSignal
import vn.antiscam.core.security.registry.OfficialVnAppEntry
import vn.antiscam.core.security.registry.OfficialVnAppsRegistry
import vn.antiscam.core.security.util.TextNormalizer

/**
 * Detects fake or repackaged Vietnamese government, utility, and banking apps
 * (IMP-01..IMP-05) against OfficialVnAppsRegistry and optional pinned SHA-256 digests.
 */
class AppImpersonationDetector(
    private val registry: OfficialVnAppsRegistry = OfficialVnAppsRegistry()
) {

    fun detect(input: PackageAuditInput): List<TriggeredSignal> {
        if (input.isSystemApp) return emptyList()

        val signals = mutableListOf<TriggeredSignal>()
        val exactPkgMatch = registry.findByPackageName(input.packageName)
        val displayMatch = registry.findByDisplayName(input.appLabel)
        val lookalikeMatch = registry.findLookalikePackage(input.packageName)

        val isSideloaded = input.installSourceCategory in SIDELOAD_CATEGORIES

        if (exactPkgMatch != null) {
            checkCertificateMismatch(input, exactPkgMatch, signals)
        } else if (displayMatch != null) {
            signals.add(
                TriggeredSignal(
                    id = "IMP-01",
                    category = SignalCategory.IMPERSONATION,
                    weight = 50,
                    reasonVi = "Nghi vấn ứng dụng giả mạo ${displayMatch.appName} " +
                        "(khác mã gói ứng dụng chính chủ)."
                )
            )
        }

        if (lookalikeMatch != null) {
            signals.add(
                TriggeredSignal(
                    id = "IMP-03",
                    category = SignalCategory.IMPERSONATION,
                    weight = 35,
                    reasonVi = "Mã gói ứng dụng cố tình bắt chước tên của " +
                        "${lookalikeMatch.appName}."
                )
            )
        }

        if (exactPkgMatch == null &&
            displayMatch == null &&
            (isSideloaded || input.isPreinstallApkArchive) &&
            containsGovAgencyKeyword(input.appLabel)
        ) {
            signals.add(
                TriggeredSignal(
                    id = "IMP-04",
                    category = SignalCategory.IMPERSONATION,
                    weight = 25,
                    reasonVi = "Ứng dụng cài ngoài dùng tên giống cơ quan nhà nước " +
                        "hoặc tiện ích công."
                )
            )
        }

        if (input.isPreinstallApkArchive) {
            checkPreinstallApkImpersonation(input, exactPkgMatch, displayMatch, signals)
        }

        return signals.distinctBy { it.id }
    }

    private fun checkCertificateMismatch(
        input: PackageAuditInput,
        official: OfficialVnAppEntry,
        signals: MutableList<TriggeredSignal>
    ) {
        val pinned = official.sha256CertDigests
            .map { OfficialVnAppsRegistry.normalizeSha256(it) }
            .filter { it.isNotBlank() }
            .toSet()
        if (pinned.isEmpty()) return

        val actual = input.signingSha256Digests
            .map { OfficialVnAppsRegistry.normalizeSha256(it) }
            .filter { it.isNotBlank() }
            .toSet()

        if (actual.isEmpty() || actual.none { it in pinned }) {
            signals.add(
                TriggeredSignal(
                    id = "IMP-02",
                    category = SignalCategory.IMPERSONATION,
                    weight = 60,
                    reasonVi = "Nghi vấn ứng dụng giả mạo ${official.appName} " +
                        "(chữ ký gốc không khớp bản chính thức)."
                )
            )
        }
    }

    private fun checkPreinstallApkImpersonation(
        input: PackageAuditInput,
        exactPkgMatch: OfficialVnAppEntry?,
        displayMatch: OfficialVnAppEntry?,
        signals: MutableList<TriggeredSignal>
    ) {
        val matchedApp = exactPkgMatch ?: displayMatch ?: return
        val hasVerifiedOfficialCert = exactPkgMatch != null &&
            isSignatureVerified(input.signingSha256Digests, matchedApp.sha256CertDigests)

        if (!hasVerifiedOfficialCert) {
            signals.add(
                TriggeredSignal(
                    id = "IMP-05",
                    category = SignalCategory.IMPERSONATION,
                    weight = 50,
                    reasonVi = "Tệp .apk chưa cài nghi vấn giả mạo ${matchedApp.appName} " +
                        "với chữ ký chưa được xác thực."
                )
            )
        }
    }

    private fun isSignatureVerified(
        actualDigests: Set<String>,
        pinnedDigests: Set<String>
    ): Boolean {
        val pinned = pinnedDigests
            .map { OfficialVnAppsRegistry.normalizeSha256(it) }
            .filter { it.isNotBlank() }
            .toSet()
        if (pinned.isEmpty()) return false

        val actual = actualDigests
            .map { OfficialVnAppsRegistry.normalizeSha256(it) }
            .filter { it.isNotBlank() }
            .toSet()
        return actual.any { it in pinned }
    }

    private fun containsGovAgencyKeyword(appLabel: String): Boolean {
        val folded = TextNormalizer.foldVietnamese(appLabel)
        return GOV_KEYWORDS.any { folded.contains(it) }
    }

    companion object {
        private val SIDELOAD_CATEGORIES = setOf(
            InstallSourceCategory.SIDELOAD_BROWSER_OR_CHAT,
            InstallSourceCategory.SIDELOAD_ADB,
            InstallSourceCategory.SIDELOAD_UNKNOWN
        )

        private val GOV_KEYWORDS = listOf(
            "cong an",
            "dich vu cong",
            "dinh danh",
            "tong cuc thue",
            "dien luc",
            "bao hiem xa hoi",
            "vien kiem sat",
            "toa an"
        )
    }
}
