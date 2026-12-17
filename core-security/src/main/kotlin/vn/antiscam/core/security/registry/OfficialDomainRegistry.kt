package vn.antiscam.core.security.registry

/**
 * Curated offline registry of official Vietnamese government/bank/utility domains,
 * news outlets, high-risk phishing TLDs, and URL shorteners.
 */
object OfficialDomainRegistry {

    val OFFICIAL_ROOT_DOMAINS: Set<String> = setOf(
        "gov.vn",
        "evn.com.vn",
        "evnhcmc.vn",
        "evnnpc.com.vn",
        "evnspc.vn",
        "evncpc.vn",
        "evnhanoi.vn",
        "vietcombank.com.vn",
        "bidv.com.vn",
        "vietinbank.vn",
        "agribank.com.vn",
        "techcombank.com",
        "techcombank.com.vn",
        "mbbank.com.vn",
        "acb.com.vn",
        "vpbank.com.vn",
        "tpb.vn",
        "sacombank.com.vn",
        "vib.com.vn",
        "hdbank.com.vn",
        "shb.com.vn",
        "momo.vn",
        "zalopay.vn",
        "napas.com.vn",
        "shopee.vn",
        "lazada.vn",
        "tiki.vn",
        "ghn.vn",
        "ghtk.vn",
        "viettelpost.com.vn",
        "vnpost.vn",
        "play.google.com"
    )

    val OFFICIAL_NEWS_DOMAINS: Set<String> = setOf(
        "vnexpress.net",
        "tuoitre.vn",
        "thanhnien.vn",
        "dantri.com.vn",
        "vietnamnet.vn",
        "baochinhphu.vn",
        "vtv.vn",
        "laodong.vn",
        "nld.com.vn"
    )

    val PROTECTED_TARGET_DOMAINS: List<String> = listOf(
        "vneid.gov.vn",
        "dichvucong.gov.vn",
        "baohiemxahoi.gov.vn",
        "gdt.gov.vn",
        "thuedientu.gdt.gov.vn",
        "evn.com.vn",
        "vietcombank.com.vn",
        "bidv.com.vn",
        "vietinbank.vn",
        "agribank.com.vn",
        "techcombank.com",
        "mbbank.com.vn",
        "acb.com.vn",
        "vpbank.com.vn",
        "tpb.vn",
        "sacombank.com.vn",
        "vib.com.vn",
        "hdbank.com.vn",
        "shb.com.vn",
        "momo.vn",
        "zalopay.vn"
    )

    val PROTECTED_BRAND_LABELS: List<String> = listOf(
        "vneid",
        "dichvucong",
        "congan",
        "baohiemxahoi",
        "vssid",
        "thuedientu",
        "etax",
        "vietcombank",
        "vietinbank",
        "agribank",
        "techcombank",
        "mbbank",
        "vpbank",
        "sacombank",
        "hdbank",
        "zalopay",
        "viettelpost",
        "vnpost",
        "bidv",
        "momo",
        "evn",
        "ghn",
        "ghtk"
    )

    val GOV_IMPERSONATION_KEYWORDS: List<String> = listOf(
        "gov",
        "vneid",
        "dichvucong",
        "congan",
        "thuenv",
        "thuedientu",
        "etax",
        "vssid",
        "bhxh",
        "bokehoach",
        "bocongan"
    )

    val HIGH_RISK_TLDS: Set<String> = setOf(
        "top",
        "xyz",
        "click",
        "icu",
        "vip",
        "cc",
        "tk",
        "ml",
        "cfd",
        "shop",
        "buzz",
        "pw",
        "gq",
        "ga",
        "cf"
    )

    val URL_SHORTENERS: Set<String> = setOf(
        "bit.ly",
        "tinyurl.com",
        "bom.so",
        "by.com.vn",
        "s.net.vn",
        "t.ly",
        "rb.gy",
        "cutt.ly",
        "shorturl.at",
        "rebrand.ly",
        "is.gd",
        "goo.gl"
    )

    val REDIRECT_MESSAGING_DOMAINS: Set<String> = setOf(
        "zalo.me",
        "t.me",
        "telegram.me"
    )

    val SENSITIVE_HTTP_PATH_KEYWORDS: List<String> = listOf(
        "/login",
        "/otp",
        "/verify",
        "/vneid",
        "/bank",
        "/xacminh",
        "/capnhat",
        "/dangnhap",
        "/sinhtrachoc",
        "/kyc"
    )

    fun isWhitelistedDomain(host: String, userWhitelist: Set<String> = emptySet()): Boolean {
        val cleanHost = host.lowercase().trimEnd('.')
        if (cleanHost.isBlank()) return false
        val allTrusted = OFFICIAL_ROOT_DOMAINS + OFFICIAL_NEWS_DOMAINS +
            userWhitelist.map { it.lowercase().trim().trimEnd('.') }
        return allTrusted.any { trusted ->
            trusted.isNotBlank() &&
                (cleanHost == trusted || cleanHost.endsWith(".$trusted"))
        }
    }

    fun isNewsDomain(host: String): Boolean {
        val cleanHost = host.lowercase().trimEnd('.')
        return OFFICIAL_NEWS_DOMAINS.any { news ->
            cleanHost == news || cleanHost.endsWith(".$news")
        }
    }

    fun isRedirectMessagingDomain(host: String): Boolean {
        val cleanHost = host.lowercase().trimEnd('.')
        return REDIRECT_MESSAGING_DOMAINS.any { domain ->
            cleanHost == domain || cleanHost.endsWith(".$domain")
        }
    }
}
