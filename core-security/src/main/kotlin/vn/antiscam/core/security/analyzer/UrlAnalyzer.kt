package vn.antiscam.core.security.analyzer

import java.net.IDN
import vn.antiscam.core.security.model.ExtractedUrl
import vn.antiscam.core.security.model.ScanTextRequest
import vn.antiscam.core.security.model.SignalCategory
import vn.antiscam.core.security.model.TriggeredSignal
import vn.antiscam.core.security.model.UrlAnalysisResult
import vn.antiscam.core.security.registry.OfficialDomainRegistry
import vn.antiscam.core.security.util.TextNormalizer

/**
 * Static offline analyzer for URLs and domains extracted from Vietnamese SMS/chat text.
 * Implements URL-01 through URL-12 as specified in docs/04_DETECTION_SPEC.md.
 */
class UrlAnalyzer {

    fun analyze(
        request: ScanTextRequest,
        hasThreatOrOfferContext: Boolean? = null
    ): UrlAnalysisResult {
        val normalizedText = TextNormalizer.normalizeUnicode(request.text)
        val foldedText = TextNormalizer.foldVietnamese(normalizedText)
        val urls = extractUrls(normalizedText)

        val effectiveThreatOrOffer = hasThreatOrOfferContext
            ?: hasBasicThreatOrOfferCues(foldedText)

        val signals = mutableListOf<TriggeredSignal>()

        checkUserBlacklist(foldedText, urls, request.userBlacklistedEntries, signals)

        var whitelistedCount = 0
        var hasNewsUrl = false

        for (url in urls) {
            val host = url.normalizedHost
            val hasHomograph = TextNormalizer.containsMixedScripts(url.host) ||
                host.contains("xn--")
            if (OfficialDomainRegistry.isNewsDomain(host) &&
                !url.hasUserInfoAtSign &&
                !hasHomograph
            ) {
                hasNewsUrl = true
            }

            if (OfficialDomainRegistry.isWhitelistedDomain(host, request.userWhitelistedDomains) &&
                !url.hasUserInfoAtSign &&
                !hasHomograph
            ) {
                whitelistedCount++
                continue
            }

            analyzeSingleUrl(url, effectiveThreatOrOffer, signals)
        }

        val distinctSignals = signals.distinctBy { it.id }
        val isAllWhitelisted = urls.isNotEmpty() &&
            whitelistedCount == urls.size &&
            distinctSignals.none { it.id == "URL-12" }

        val hasSuspiciousUrl = distinctSignals.any { it.id != "URL-11" } ||
            distinctSignals.any { it.id == "URL-11" }

        return UrlAnalysisResult(
            extractedUrls = urls,
            signals = distinctSignals,
            hasSuspiciousUrl = hasSuspiciousUrl,
            isAllUrlsWhitelisted = isAllWhitelisted,
            hasWhitelistedNewsUrl = hasNewsUrl && isAllWhitelisted
        )
    }

    internal fun extractUrls(text: String): List<ExtractedUrl> {
        val results = mutableListOf<ExtractedUrl>()
        val seenRawBounds = mutableListOf<IntRange>()

        for (match in SCHEME_URL_REGEX.findAll(text)) {
            val cleaned = trimTrailingPunctuation(match.value)
            parseUrlToken(cleaned)?.let {
                results.add(it)
                seenRawBounds.add(match.range)
            }
        }

        for (match in BARE_URL_REGEX.findAll(text)) {
            val insideExisting = seenRawBounds.any { range ->
                match.range.first >= range.first && match.range.last <= range.last
            }
            if (insideExisting) continue
            val prefixIndex = match.range.first - 1
            if (prefixIndex >= 0 && text[prefixIndex] == '@') continue

            val cleaned = trimTrailingPunctuation(match.value)
            parseUrlToken("https://$cleaned", explicitScheme = "")?.let {
                results.add(it)
            }
        }

        return results.distinctBy { "${it.host}|${it.pathAndQuery}" }
    }

    private fun parseUrlToken(token: String, explicitScheme: String? = null): ExtractedUrl? {
        val schemeSeparator = token.indexOf("://")
        if (schemeSeparator <= 0) return null

        val scheme = explicitScheme ?: token.substring(0, schemeSeparator).lowercase()
        val afterScheme = token.substring(schemeSeparator + 3)
        val pathStart = afterScheme.indexOfAny(charArrayOf('/', '?', '#'))
        val authority = if (pathStart >= 0) afterScheme.substring(0, pathStart) else afterScheme
        val pathAndQuery = if (pathStart >= 0) afterScheme.substring(pathStart) else ""

        if (authority.isBlank()) return null

        val hasAtSign = authority.contains('@')
        val hostAndPort = if (hasAtSign) authority.substringAfterLast('@') else authority
        val rawHost = extractHostWithoutPort(hostAndPort).lowercase()
        if (rawHost.isBlank() || !rawHost.contains('.')) return null

        val asciiHost = runCatching { IDN.toASCII(rawHost, IDN.ALLOW_UNASSIGNED) }
            .getOrDefault(rawHost)
            .lowercase()

        return ExtractedUrl(
            raw = token,
            scheme = scheme,
            host = rawHost,
            normalizedHost = asciiHost,
            pathAndQuery = pathAndQuery.lowercase(),
            hasUserInfoAtSign = hasAtSign
        )
    }

    private fun extractHostWithoutPort(hostAndPort: String): String {
        if (hostAndPort.startsWith("[")) {
            val endBracket = hostAndPort.indexOf(']')
            return if (endBracket > 0) hostAndPort.substring(1, endBracket) else hostAndPort
        }
        val colonIndex = hostAndPort.indexOf(':')
        return if (colonIndex > 0) hostAndPort.substring(0, colonIndex) else hostAndPort
    }

    private fun analyzeSingleUrl(
        url: ExtractedUrl,
        hasThreatOrOfferContext: Boolean,
        signals: MutableList<TriggeredSignal>
    ) {
        val rawHost = url.host
        val host = url.normalizedHost
        val path = url.pathAndQuery

        if (TextNormalizer.containsMixedScripts(rawHost) || host.contains("xn--")) {
            signals.add(
                TriggeredSignal(
                    id = "URL-03",
                    category = SignalCategory.URL,
                    weight = 30,
                    reasonVi = "Link dùng ký tự đánh lừa mắt nhìn giống tên trang web thật."
                )
            )
        }

        if (isFakeGovDomain(host)) {
            signals.add(
                TriggeredSignal(
                    id = "URL-02",
                    category = SignalCategory.URL,
                    weight = 40,
                    reasonVi = "Đường link giả mạo trang web cơ quan nhà nước " +
                        "(không phải đuôi .gov.vn chuẩn)."
                )
            )
        }

        if (isTyposquatting(rawHost, host)) {
            signals.add(
                TriggeredSignal(
                    id = "URL-01",
                    category = SignalCategory.URL,
                    weight = 35,
                    reasonVi = "Đường link cố tình viết gần giống trang web chính thức để đánh lừa."
                )
            )
        }

        if (APK_DOWNLOAD_REGEX.containsMatchIn(path)) {
            signals.add(
                TriggeredSignal(
                    id = "URL-04",
                    category = SignalCategory.URL,
                    weight = 45,
                    reasonVi = "Link tải trực tiếp tệp cài đặt ứng dụng (.apk) ngoài Google Play."
                )
            )
        }

        if (isPublicRawIp(host)) {
            signals.add(
                TriggeredSignal(
                    id = "URL-05",
                    category = SignalCategory.URL,
                    weight = 30,
                    reasonVi = "Đường link dùng dãy số IP lạ thay vì tên trang web chính thức."
                )
            )
        }

        val tld = host.substringAfterLast('.', "")
        if (tld in OfficialDomainRegistry.HIGH_RISK_TLDS) {
            signals.add(
                TriggeredSignal(
                    id = "URL-06",
                    category = SignalCategory.URL,
                    weight = 18,
                    reasonVi = "Đường link dùng đuôi tên miền lạ (.$tld) hay bị kẻ gian lạm dụng."
                )
            )
        }

        if (isUrlShortener(host)) {
            signals.add(
                TriggeredSignal(
                    id = "URL-07",
                    category = SignalCategory.URL,
                    weight = 15,
                    reasonVi = "Dùng link rút gọn che giấu địa chỉ trang web thật bên trong."
                )
            )
        }

        if (url.scheme == "http" &&
            OfficialDomainRegistry.SENSITIVE_HTTP_PATH_KEYWORDS.any { path.contains(it) }
        ) {
            signals.add(
                TriggeredSignal(
                    id = "URL-08",
                    category = SignalCategory.URL,
                    weight = 15,
                    reasonVi = "Trang web yêu cầu xác minh nhưng không có bảo mật (http://)."
                )
            )
        }

        val dotCount = host.count { it == '.' }
        if (url.hasUserInfoAtSign || (!isIpAddress(host) && dotCount >= 4)) {
            signals.add(
                TriggeredSignal(
                    id = "URL-09",
                    category = SignalCategory.URL,
                    weight = 20,
                    reasonVi = "Đường link bị làm rối hoặc chứa ký tự @ đánh lừa người đọc."
                )
            )
        }

        if (hasBrandInForeignHostOrPath(host, path)) {
            signals.add(
                TriggeredSignal(
                    id = "URL-10",
                    category = SignalCategory.URL,
                    weight = 25,
                    reasonVi = "Tên cơ quan/ngân hàng nằm trong một địa chỉ web lạ không chính chủ."
                )
            )
        }

        if (OfficialDomainRegistry.isRedirectMessagingDomain(host) && hasThreatOrOfferContext) {
            signals.add(
                TriggeredSignal(
                    id = "URL-11",
                    category = SignalCategory.URL,
                    weight = 15,
                    reasonVi = "Link dẫn sang ứng dụng nhắn tin kèm nội dung gây áp lực hoặc dụ dỗ."
                )
            )
        }
    }

    private fun checkUserBlacklist(
        foldedText: String,
        urls: List<ExtractedUrl>,
        blacklist: Set<String>,
        signals: MutableList<TriggeredSignal>
    ) {
        if (blacklist.isEmpty()) return
        val normalizedEntries = blacklist.map { TextNormalizer.foldVietnamese(it) }
            .filter { it.isNotBlank() }

        val matched = normalizedEntries.any { entry ->
            foldedText.contains(entry) ||
                urls.any { it.normalizedHost == entry || it.normalizedHost.endsWith(".$entry") }
        }

        if (matched) {
            signals.add(
                TriggeredSignal(
                    id = "URL-12",
                    category = SignalCategory.URL,
                    weight = 60,
                    reasonVi = "Địa chỉ hoặc số điện thoại này nằm trong danh sách bạn đã chặn."
                )
            )
        }
    }

    private fun isFakeGovDomain(host: String): Boolean {
        if (host.endsWith(".gov.vn")) return false
        return OfficialDomainRegistry.GOV_IMPERSONATION_KEYWORDS.any { kw ->
            host.contains(kw)
        }
    }

    private fun isTyposquatting(rawHost: String, asciiHost: String): Boolean {
        if (isIpAddress(asciiHost)) return false

        val confusableNormalizedHost = TextNormalizer.normalizeConfusables(rawHost)
        for (target in OfficialDomainRegistry.PROTECTED_TARGET_DOMAINS) {
            if (asciiHost == target) continue
            val distAscii = TextNormalizer.levenshteinDistance(asciiHost, target)
            val distConfusable =
                TextNormalizer.levenshteinDistance(confusableNormalizedHost, target)
            if (distAscii in 1..2 || distConfusable in 0..2) {
                return true
            }
        }

        val labels = rawHost.split('.')
            .filter { it.isNotBlank() }
        val candidateLabels = if (labels.size >= 2) {
            listOf(labels[0], labels[labels.size - 2])
        } else {
            labels
        }

        for (rawLabel in candidateLabels) {
            val foldedLabel = TextNormalizer.normalizeConfusables(rawLabel)
            for (brand in OfficialDomainRegistry.PROTECTED_BRAND_LABELS) {
                val maxDist = if (brand.length <= 5) 1 else 2
                val d = TextNormalizer.levenshteinDistance(foldedLabel, brand)
                if (d in 1..maxDist) return true
                val isUnlisted = !OfficialDomainRegistry.isWhitelistedDomain(asciiHost)
                if (foldedLabel == brand && isUnlisted) {
                    return true
                }
            }
        }
        return false
    }

    private fun isPublicRawIp(host: String): Boolean {
        if (!IPV4_REGEX.matches(host)) return host.contains(':')
        val parts = host.split('.').mapNotNull { it.toIntOrNull() }
        if (parts.size != 4 || parts.any { it !in 0..255 }) return false
        val isPrivate = parts[0] == 10 ||
            parts[0] == 127 ||
            (parts[0] == 192 && parts[1] == 168) ||
            (parts[0] == 172 && parts[1] in 16..31)
        return !isPrivate
    }

    private fun isIpAddress(host: String): Boolean = IPV4_REGEX.matches(host) || host.contains(':')

    private fun isUrlShortener(host: String): Boolean =
        OfficialDomainRegistry.URL_SHORTENERS.any { shortener ->
            host == shortener || host.endsWith(".$shortener")
        }

    private fun hasBrandInForeignHostOrPath(host: String, path: String): Boolean {
        if (OfficialDomainRegistry.isNewsDomain(host)) return false
        if (OfficialDomainRegistry.isRedirectMessagingDomain(host)) return false
        return OfficialDomainRegistry.PROTECTED_BRAND_LABELS.any { brand ->
            host.contains(brand) || path.contains(brand)
        }
    }

    private fun hasBasicThreatOrOfferCues(foldedText: String): Boolean {
        val cues = listOf(
            "trung thuong",
            "viec nhe",
            "hoa hong",
            "chot don",
            "nhiem vu",
            "khoi to",
            "cong an",
            "cat dien",
            "khoa tai khoan",
            "nhan qua"
        )
        return cues.any { foldedText.contains(it) }
    }

    private fun trimTrailingPunctuation(raw: String): String {
        var end = raw.length
        while (end > 0 && raw[end - 1] in TRAILING_PUNCTUATION) {
            end--
        }
        return raw.substring(0, end)
    }

    private companion object {
        val TRAILING_PUNCTUATION = setOf('.', ',', ';', ':', '!', '?', ')', ']', '"', '\'')
        val SCHEME_URL_REGEX = Regex("""https?://[^\s<>"'\)\]]+""", RegexOption.IGNORE_CASE)
        val BARE_URL_REGEX = Regex(
            """\b(?:(?:[\p{L}0-9](?:[\p{L}0-9-]{0,61}[\p{L}0-9])?\.)+""" +
                """(?:vn|com|net|org|top|xyz|click|icu|vip|cc|tk|ml|cfd|""" +
                """shop|buzz|pw|gq|me|ly|gl|at|so|info|biz|app|io|co)|""" +
                """(?:\d{1,3}\.){3}\d{1,3})(?::\d{1,5})?(?:/[^\s<>"'\)\]]*)?""",
            RegexOption.IGNORE_CASE
        )
        val IPV4_REGEX = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
        val APK_DOWNLOAD_REGEX = Regex("""(\.apk(\?|$)|download=[^&]*\.apk)""")
    }
}
