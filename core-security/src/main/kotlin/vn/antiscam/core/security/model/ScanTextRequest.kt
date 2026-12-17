package vn.antiscam.core.security.model

/**
 * Input contract for text and URL scam analysis. Pure Kotlin, no Android dependencies.
 */
data class ScanTextRequest(
    val text: String,
    val sender: String? = null,
    val userWhitelistedDomains: Set<String> = emptySet(),
    val userBlacklistedEntries: Set<String> = emptySet()
)

/**
 * Structured representation of an extracted URL or bare domain from raw message text.
 */
data class ExtractedUrl(
    val raw: String,
    val scheme: String,
    val host: String,
    val normalizedHost: String,
    val pathAndQuery: String,
    val hasUserInfoAtSign: Boolean
)

/**
 * Output of the static URL analysis layer (Task 1.1.1).
 */
data class UrlAnalysisResult(
    val extractedUrls: List<ExtractedUrl>,
    val signals: List<TriggeredSignal>,
    val hasSuspiciousUrl: Boolean,
    val isAllUrlsWhitelisted: Boolean,
    val hasWhitelistedNewsUrl: Boolean
)
