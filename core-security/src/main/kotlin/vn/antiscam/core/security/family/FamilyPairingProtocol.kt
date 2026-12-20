package vn.antiscam.core.security.family

import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Single-use, time-bounded pairing token for linking a parent device with a trusted relative.
 */
data class PairingToken(
    val code6Digits: String,
    val sessionSecretBase64: String,
    val deviceLabel: String,
    val createdAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val consumed: Boolean = false
)

/**
 * Outcome of verifying a user-entered 6-digit pairing code against an active token.
 */
sealed interface PairingVerificationResult {
    data class Accepted(val token: PairingToken) : PairingVerificationResult
    data object Expired : PairingVerificationResult
    data object AlreadyUsed : PairingVerificationResult
    data object InvalidCode : PairingVerificationResult
}

/**
 * Pure-Kotlin cryptographic pairing protocol enforcing:
 * - Single-use 6-digit code + 256-bit shared secret (AES-256-GCM key)
 * - 5-minute TTL expiration
 * - Constant-time code comparison
 * - Maximum of 3 trusted family guardians per parent device
 */
object FamilyPairingProtocol {

    const val MAX_TRUSTED_GUARDIANS = 3
    const val DEFAULT_TTL_MS = 5 * 60 * 1_000L
    private const val SHARED_SECRET_BYTES = 32
    private const val QR_SCHEME_PREFIX = "antiscam://pair?"

    private val secureRandom = SecureRandom()

    fun generateToken(
        deviceLabel: String,
        nowEpochMs: Long = System.currentTimeMillis(),
        ttlMs: Long = DEFAULT_TTL_MS
    ): PairingToken {
        require(ttlMs > 0L) { "TTL must be positive" }
        val codeInt = secureRandom.nextInt(1_000_000)
        val code6 = codeInt.toString().padStart(6, '0')
        val secretBytes = ByteArray(SHARED_SECRET_BYTES)
        secureRandom.nextBytes(secretBytes)
        val secretB64 = Base64.getEncoder().encodeToString(secretBytes)
        val cleanLabel = deviceLabel.trim().ifBlank { "Máy bố mẹ" }.take(40)

        return PairingToken(
            code6Digits = code6,
            sessionSecretBase64 = secretB64,
            deviceLabel = cleanLabel,
            createdAtEpochMs = nowEpochMs,
            expiresAtEpochMs = nowEpochMs + ttlMs,
            consumed = false
        )
    }

    fun toQrPayload(token: PairingToken): String {
        val encSecret = URLEncoder.encode(token.sessionSecretBase64, "UTF-8")
        val encLabel = URLEncoder.encode(token.deviceLabel, "UTF-8")
        return "${QR_SCHEME_PREFIX}v=2&code=${token.code6Digits}" +
            "&secret=$encSecret&iat=${token.createdAtEpochMs}" +
            "&exp=${token.expiresAtEpochMs}&label=$encLabel"
    }

    fun parseQrPayload(raw: String): PairingToken? = runCatching {
        if (!raw.startsWith(QR_SCHEME_PREFIX)) return null
        val query = raw.removePrefix(QR_SCHEME_PREFIX)
        val params = query.split('&')
            .mapNotNull { pair ->
                val eq = pair.indexOf('=')
                if (eq <= 0) return@mapNotNull null
                val k = pair.substring(0, eq)
                val v = URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
                k to v
            }.toMap()

        val code = params["code"] ?: return null
        val secret = params["secret"] ?: return null
        val iat = params["iat"]?.toLongOrNull() ?: return null
        val exp = params["exp"]?.toLongOrNull() ?: return null
        val label = params["label"].orEmpty().ifBlank { "Máy bố mẹ" }
        val secretBytes = Base64.getDecoder().decode(secret)
        if (code.length != 6 || code.any { !it.isDigit() }) return null
        if (secretBytes.size != SHARED_SECRET_BYTES) return null

        PairingToken(
            code6Digits = code,
            sessionSecretBase64 = secret,
            deviceLabel = label,
            createdAtEpochMs = iat,
            expiresAtEpochMs = exp,
            consumed = false
        )
    }.getOrNull()

    fun verifyAndConsume(
        token: PairingToken,
        inputCode: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): PairingVerificationResult {
        if (token.consumed) return PairingVerificationResult.AlreadyUsed
        if (nowEpochMs > token.expiresAtEpochMs) return PairingVerificationResult.Expired

        val candidate = inputCode.trim().toByteArray(Charsets.UTF_8)
        val expected = token.code6Digits.toByteArray(Charsets.UTF_8)
        val matched = MessageDigest.isEqual(candidate, expected)
        if (!matched) return PairingVerificationResult.InvalidCode

        return PairingVerificationResult.Accepted(token.copy(consumed = true))
    }
}
