package vn.antiscam.core.security.rulepack

import java.security.MessageDigest
import java.util.Base64
import net.i2p.crypto.eddsa.EdDSAEngine
import net.i2p.crypto.eddsa.EdDSAPublicKey
import net.i2p.crypto.eddsa.spec.EdDSANamedCurveTable
import net.i2p.crypto.eddsa.spec.EdDSAPublicKeySpec

/**
 * Verifies detached RFC 8032 Ed25519 signatures over raw rulepack JSON bytes before
 * parsing or activating any rule overlay (supply-chain integrity + anti-downgrade).
 */
object Ed25519RulepackVerifier {

    private const val ED25519_PUBLIC_KEY_BYTES = 32
    private const val ED25519_SIGNATURE_BYTES = 64

    fun verifySignature(
        payloadBytes: ByteArray,
        signatureBase64: String,
        publicKeyBase64: String
    ): Boolean = runCatching {
        val decoder = Base64.getDecoder()
        val pubKeyBytes = decoder.decode(publicKeyBase64.trim())
        val sigBytes = decoder.decode(signatureBase64.trim())
        if (pubKeyBytes.size != ED25519_PUBLIC_KEY_BYTES) return false
        if (sigBytes.size != ED25519_SIGNATURE_BYTES) return false

        val spec = EdDSANamedCurveTable.getByName(EdDSANamedCurveTable.ED_25519)
        val publicKey = EdDSAPublicKey(EdDSAPublicKeySpec(pubKeyBytes, spec))
        val engine = EdDSAEngine(MessageDigest.getInstance("SHA-512"))
        engine.initVerify(publicKey)
        engine.update(payloadBytes)
        engine.verify(sigBytes)
    }.getOrDefault(false)

    fun verifyAndParse(
        payloadJson: String,
        signatureBase64: String,
        publicKeyBase64: String,
        minVersion: Int = 1
    ): RulepackVerificationResult {
        val isAuthentic = verifySignature(
            payloadBytes = payloadJson.toByteArray(Charsets.UTF_8),
            signatureBase64 = signatureBase64,
            publicKeyBase64 = publicKeyBase64
        )
        if (!isAuthentic) {
            return RulepackVerificationResult.InvalidSignature(
                "Chữ ký số Ed25519 không hợp lệ hoặc tệp quy tắc đã bị chỉnh sửa."
            )
        }

        val payload = runCatching {
            RulepackJsonParser.parsePayload(payloadJson)
        }.getOrElse { err ->
            return RulepackVerificationResult.MalformedPayload(
                err.message ?: "Cấu trúc tệp quy tắc không hợp lệ."
            )
        }

        if (payload.version < minVersion) {
            return RulepackVerificationResult.DowngradeRejected(
                currentVersion = minVersion,
                incomingVersion = payload.version
            )
        }

        return RulepackVerificationResult.Valid(payload = payload, rawJson = payloadJson)
    }
}
