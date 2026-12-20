package vn.antiscam.android.rulepack

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.antiscam.core.security.rulepack.SignedRulepackEnvelope

/**
 * Fetches a static rulepack JSON and its detached Ed25519 signature over HTTPS.
 */
interface RulepackFetcher {
    suspend fun fetch(payloadUrl: String, signatureUrl: String): SignedRulepackEnvelope?
}

/**
 * Zero-telemetry HTTPS-only GET fetcher with strict timeouts and size cap (256 KB).
 * Sends zero user identifiers, cookies, or device metadata.
 */
class HttpsRulepackFetcher : RulepackFetcher {

    override suspend fun fetch(payloadUrl: String, signatureUrl: String): SignedRulepackEnvelope? {
        return withContext(Dispatchers.IO) {
            if (!payloadUrl.startsWith("https://") || !signatureUrl.startsWith("https://")) {
                return@withContext null
            }
            val payload = downloadUtf8(payloadUrl, MAX_PAYLOAD_BYTES) ?: return@withContext null
            val signature = downloadUtf8(signatureUrl, MAX_SIGNATURE_BYTES)
                ?: return@withContext null
            SignedRulepackEnvelope(payloadJson = payload, signatureBase64 = signature.trim())
        }
    }

    private fun downloadUtf8(urlString: String, maxBytes: Int): String? = runCatching {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            useCaches = false
            instanceFollowRedirects = true
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(4_096)
            var total = 0
            connection.inputStream.use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return null
                    out.write(buffer, 0, read)
                }
            }
            out.toString(Charsets.UTF_8.name())
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private companion object {
        const val TIMEOUT_MS = 10_000
        const val MAX_PAYLOAD_BYTES = 256 * 1024
        const val MAX_SIGNATURE_BYTES = 4 * 1024
    }
}
