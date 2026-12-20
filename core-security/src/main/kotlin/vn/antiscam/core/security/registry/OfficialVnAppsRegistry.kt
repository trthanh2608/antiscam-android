package vn.antiscam.core.security.registry

import vn.antiscam.core.security.util.TextNormalizer

/**
 * Category of a protected Vietnamese official application.
 */
enum class OfficialAppCategory {
    GOVERNMENT,
    UTILITY,
    BANKING,
    EWALLET
}

/**
 * Registry record describing a legitimate Vietnamese app, its official package name,
 * optional pinned SHA-256 signing certificate digests, and official domains.
 */
data class OfficialVnAppEntry(
    val id: String,
    val appName: String,
    val aliases: List<String>,
    val officialPackageName: String,
    val sha256CertDigests: Set<String> = emptySet(),
    val category: OfficialAppCategory,
    val officialDomains: List<String> = emptyList()
)

/**
 * Offline registry of 23 official Vietnamese government, utility, banking, and e-wallet apps.
 *
 * SHA-256 digests are intentionally left empty by default until extracted from genuine
 * Google Play releases via apksigner/keytool (no fabricated hashes). Callers or signed
 * rulepacks (v1.1+) may supply pinned SHA-256 digests to enable strict IMP-02 checks.
 */
class OfficialVnAppsRegistry(
    val entries: List<OfficialVnAppEntry> = DEFAULT_ENTRIES
) {

    fun findByPackageName(packageName: String): OfficialVnAppEntry? =
        entries.firstOrNull { it.officialPackageName == packageName }

    /**
     * Matches an app display label against official app names/aliases using accent-folded
     * word boundaries so short aliases (evn, acb, shb, vib) do not match inside unrelated words.
     */
    fun findByDisplayName(appLabel: String): OfficialVnAppEntry? {
        val foldedLabel = TextNormalizer.foldVietnamese(appLabel)
        if (foldedLabel.isBlank()) return null

        val paddedTokens = " ${TOKEN_SPLIT_REGEX.replace(foldedLabel, " ").trim()} "
        return entries.firstOrNull { entry ->
            val candidates = (listOf(entry.appName) + entry.aliases)
                .map { TextNormalizer.foldVietnamese(it) }
                .filter { it.isNotBlank() }

            candidates.any { alias ->
                val normalizedAlias = TOKEN_SPLIT_REGEX.replace(alias, " ").trim()
                normalizedAlias.isNotBlank() && paddedTokens.contains(" $normalizedAlias ")
            }
        }
    }

    /**
     * Detects non-official package names imitating a protected brand token
     * (e.g., com.vneid.update, vn.gov.vneid.fix, com.evn.hoadon.apk).
     */
    fun findLookalikePackage(packageName: String): OfficialVnAppEntry? {
        val lowerPkg = packageName.lowercase().trim()
        if (lowerPkg.isBlank()) return null
        if (findByPackageName(packageName) != null) return null

        val segments = lowerPkg.split('.', '_', '-')
            .filter { it.isNotBlank() }
        if (segments.isEmpty()) return null

        return entries.firstOrNull { entry ->
            val brandTokens = buildPackageBrandTokens(entry)
            segments.any { seg ->
                brandTokens.any { token ->
                    seg == token || (token.length >= 5 && seg.contains(token))
                }
            }
        }
    }

    private fun buildPackageBrandTokens(entry: OfficialVnAppEntry): Set<String> {
        val tokens = mutableSetOf<String>()
        val idLower = entry.id.lowercase()
        if (idLower.length >= 3) {
            tokens.add(idLower)
        }
        val compactName = TextNormalizer.foldVietnamese(entry.appName)
            .replace(" ", "")
            .replace("mobile", "")
        if (compactName.length >= 4) {
            tokens.add(compactName)
        }
        return tokens
    }

    companion object {
        private val TOKEN_SPLIT_REGEX = Regex("[^a-z0-9]+")

        fun normalizeSha256(digest: String): String =
            digest.lowercase().replace(":", "").replace(" ", "").trim()

        val DEFAULT_ENTRIES: List<OfficialVnAppEntry> = listOf(
            // Government (3)
            OfficialVnAppEntry(
                id = "vneid",
                appName = "VNeID",
                aliases = listOf("VNeID", "Dinh danh dien tu", "Bo Cong An VNeID"),
                officialPackageName = "com.vnid",
                category = OfficialAppCategory.GOVERNMENT,
                officialDomains = listOf("vneid.gov.vn", "dichvucong.gov.vn")
            ),
            OfficialVnAppEntry(
                id = "vssid",
                appName = "VssID",
                aliases = listOf("VssID", "BHXH so", "Bao hiem xa hoi"),
                officialPackageName = "com.bhxhapp",
                category = OfficialAppCategory.GOVERNMENT,
                officialDomains = listOf("baohiemxahoi.gov.vn")
            ),
            OfficialVnAppEntry(
                id = "etax",
                appName = "eTax Mobile",
                aliases = listOf("eTax", "eTax Mobile", "Thue dien tu"),
                officialPackageName = "com.etax.mobile",
                category = OfficialAppCategory.GOVERNMENT,
                officialDomains = listOf("thuedientu.gdt.gov.vn", "gdt.gov.vn")
            ),
            // EVN Regional Utilities (5)
            OfficialVnAppEntry(
                id = "evnspc",
                appName = "EVNSPC CSKH",
                aliases = listOf("EVNSPC", "CSKH EVNSPC", "Dien luc mien Nam"),
                officialPackageName = "com.evnspc.cskh",
                category = OfficialAppCategory.UTILITY,
                officialDomains = listOf("evnspc.vn", "evn.com.vn")
            ),
            OfficialVnAppEntry(
                id = "evnhcmc",
                appName = "EVNHCMC CSKH",
                aliases = listOf("EVNHCMC", "CSKH EVNHCMC", "Dien luc TP HCM"),
                officialPackageName = "com.evnhcmc.cskh",
                category = OfficialAppCategory.UTILITY,
                officialDomains = listOf("evnhcmc.vn", "evn.com.vn")
            ),
            OfficialVnAppEntry(
                id = "evnnpc",
                appName = "EVNNPC CSKH",
                aliases = listOf("EVNNPC", "CSKH EVNNPC", "Dien luc mien Bac"),
                officialPackageName = "com.evnnpc.cskh",
                category = OfficialAppCategory.UTILITY,
                officialDomains = listOf("evnnpc.com.vn", "evn.com.vn")
            ),
            OfficialVnAppEntry(
                id = "evncpc",
                appName = "EVNCPC CSKH",
                aliases = listOf("EVNCPC", "CSKH EVNCPC", "Dien luc mien Trung"),
                officialPackageName = "vn.cpc.cskh",
                category = OfficialAppCategory.UTILITY,
                officialDomains = listOf("evncpc.vn", "evn.com.vn")
            ),
            OfficialVnAppEntry(
                id = "evnhanoi",
                appName = "EVNHANOI",
                aliases = listOf("EVNHANOI", "EVN", "Dien luc Ha Noi"),
                officialPackageName = "com.evnhanoi.cskh",
                category = OfficialAppCategory.UTILITY,
                officialDomains = listOf("evnhanoi.vn", "evn.com.vn")
            ),
            // Major Vietnamese Banks & E-Wallets (15)
            OfficialVnAppEntry(
                id = "vietcombank",
                appName = "Vietcombank",
                aliases = listOf("VCB Digibank", "VCB"),
                officialPackageName = "com.VCB",
                category = OfficialAppCategory.BANKING,
                officialDomains = listOf("vietcombank.com.vn")
            ),
            OfficialVnAppEntry(
                id = "bidv",
                appName = "BIDV SmartBanking",
                aliases = listOf("BIDV"),
                officialPackageName = "com.vnpay.bidv",
                category = OfficialAppCategory.BANKING,
                officialDomains = listOf("bidv.com.vn")
            ),
            OfficialVnAppEntry(
                id = "vietinbank",
                appName = "VietinBank iPay",
                aliases = listOf("VietinBank", "iPay Mobile"),
                officialPackageName = "com.vietinbank.ipay",
                category = OfficialAppCategory.BANKING,
                officialDomains = listOf("vietinbank.vn")
            ),
            OfficialVnAppEntry(
                id = "agribank",
                appName = "Agribank Plus",
                aliases = listOf("Agribank", "Agribank E-Mobile Banking"),
                officialPackageName = "com.vnpay.Agribank3g",
                category = OfficialAppCategory.BANKING,
                officialDomains = listOf("agribank.com.vn")
            ),
            OfficialVnAppEntry(
                id = "techcombank",
                appName = "Techcombank Mobile",
                aliases = listOf("Techcombank", "TCB Mobile"),
                officialPackageName = "vn.com.techcombank.bb.app",
                category = OfficialAppCategory.BANKING,
                officialDomains = listOf("techcombank.com", "techcombank.com.vn")
            ),
            OfficialVnAppEntry(
                id = "mbbank",
                appName = "MB Bank",
                aliases = listOf("MBBank", "App MB"),
                officialPackageName = "com.mbmobile",
                category = OfficialAppCategory.BANKING,
                officialDomains = listOf("mbbank.com.vn")
            ),
            OfficialVnAppEntry(
                id = "acb",
                appName = "ACB ONE",
                aliases = listOf("ACB"),
                officialPackageName = "mobile.acb.com.vn",
                category = OfficialAppCategory.BANKING,
                officialDomains = listOf("acb.com.vn")
            ),
            OfficialVnAppEntry(
                id = "vpbank",
                appName = "VPBank NEO",
                aliases = listOf("VPBank"),
                officialPackageName = "com.vnpay.vpbankonline",
                category = OfficialAppCategory.BANKING,
                officialDomains = listOf("vpbank.com.vn")
            ),
            OfficialVnAppEntry(
                id = "tpbank",
                appName = "TPBank Mobile",
                aliases = listOf("TPBank", "TPB"),
                officialPackageName = "com.tpb.mb.gprsandroid",
                category = OfficialAppCategory.BANKING,
                officialDomains = listOf("tpb.vn")
            ),
            OfficialVnAppEntry(
                id = "sacombank",
                appName = "Sacombank Pay",
                aliases = listOf("Sacombank", "mBanking Sacombank"),
                officialPackageName = "com.sacombank.ewallet",
                category = OfficialAppCategory.BANKING,
                officialDomains = listOf("sacombank.com.vn")
            ),
            OfficialVnAppEntry(
                id = "vib",
                appName = "MyVIB",
                aliases = listOf("VIB", "MyVIB 2.0"),
                officialPackageName = "com.vib.myvib2",
                category = OfficialAppCategory.BANKING,
                officialDomains = listOf("vib.com.vn")
            ),
            OfficialVnAppEntry(
                id = "hdbank",
                appName = "HDBank",
                aliases = listOf("HDBank Mobile"),
                officialPackageName = "com.vnpay.hdbank",
                category = OfficialAppCategory.BANKING,
                officialDomains = listOf("hdbank.com.vn")
            ),
            OfficialVnAppEntry(
                id = "shb",
                appName = "SHB SAHA",
                aliases = listOf("SHB", "SHB Mobile"),
                officialPackageName = "vn.shb.mbanking",
                category = OfficialAppCategory.BANKING,
                officialDomains = listOf("shb.com.vn")
            ),
            OfficialVnAppEntry(
                id = "momo",
                appName = "MoMo",
                aliases = listOf("Vi MoMo", "MoMo E-Wallet"),
                officialPackageName = "com.mservice.momotransfer",
                category = OfficialAppCategory.EWALLET,
                officialDomains = listOf("momo.vn")
            ),
            OfficialVnAppEntry(
                id = "zalopay",
                appName = "ZaloPay",
                aliases = listOf("Vi ZaloPay"),
                officialPackageName = "vn.com.vng.zalopay",
                category = OfficialAppCategory.EWALLET,
                officialDomains = listOf("zalopay.vn")
            )
        )
    }
}
