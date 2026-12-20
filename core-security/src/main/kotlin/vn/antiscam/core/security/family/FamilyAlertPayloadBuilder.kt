package vn.antiscam.core.security.family

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import vn.antiscam.core.security.model.RiskLevel

/**
 * Privacy-by-Design minimal alert summary sent to paired family guardians.
 * Deliberately excludes raw SMS/Zalo message bodies and personal identifiers.
 */
data class FamilyAlertSummary(
    val alertId: String,
    val riskLevel: RiskLevel,
    val score: Int,
    val sourceType: String,
    val topReasonVi: String,
    val timestampEpochMs: Long
)

/**
 * Authenticated AES-256-GCM encrypted envelope safe for untrusted relay transport.
 */
data class EncryptedFamilyPayload(
    val ivBase64: String,
    val ciphertextBase64: String,
    val algorithm: String = "AES-256-GCM"
)

/**
 * Constructs minimal risk summaries, encrypts/decrypts them end-to-end with AES-256-GCM,
 * and formats an offline plain-Vietnamese SMS fallback message.
 */
object FamilyAlertPayloadBuilder {

    private const val CIPHER_TRANSFORM = "AES/GCM/NoPadding"
    private const val KEY_BYTES = 32
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val MAX_REASON_LENGTH = 120

    private val secureRandom = SecureRandom()

    fun buildMinimalSummary(
        alertId: String,
        riskLevel: RiskLevel,
        score: Int,
        sourceType: String,
        reasons: List<String>,
        timestampEpochMs: Long
    ): FamilyAlertSummary {
        val cleanReason = reasons.firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.take(MAX_REASON_LENGTH)
            ?: "Phát hiện dấu hiệu rủi ro cần kiểm tra."

        return FamilyAlertSummary(
            alertId = alertId.trim(),
            riskLevel = riskLevel,
            score = score.coerceIn(0, 100),
            sourceType = sourceType.trim().ifBlank { "UNKNOWN" },
            topReasonVi = cleanReason,
            timestampEpochMs = timestampEpochMs
        )
    }

    fun encryptForRelay(
        summary: FamilyAlertSummary,
        sharedSecretBase64: String
    ): EncryptedFamilyPayload {
        val keyBytes = Base64.getDecoder().decode(sharedSecretBase64.trim())
        require(keyBytes.size == KEY_BYTES) { "Expected 32-byte AES-256 shared secret" }

        val iv = ByteArray(GCM_IV_BYTES)
        secureRandom.nextBytes(iv)

        val cipher = Cipher.getInstance(CIPHER_TRANSFORM)
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(keyBytes, "AES"),
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )
        val plaintext = serializeSummary(summary).toByteArray(Charsets.UTF_8)
        val ciphertext = cipher.doFinal(plaintext)

        val encoder = Base64.getEncoder()
        return EncryptedFamilyPayload(
            ivBase64 = encoder.encodeToString(iv),
            ciphertextBase64 = encoder.encodeToString(ciphertext)
        )
    }

    fun decryptFromRelay(
        encrypted: EncryptedFamilyPayload,
        sharedSecretBase64: String
    ): FamilyAlertSummary? = runCatching {
        val decoder = Base64.getDecoder()
        val keyBytes = decoder.decode(sharedSecretBase64.trim())
        if (keyBytes.size != KEY_BYTES) return null

        val iv = decoder.decode(encrypted.ivBase64.trim())
        val ciphertext = decoder.decode(encrypted.ciphertextBase64.trim())
        val cipher = Cipher.getInstance(CIPHER_TRANSFORM)
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(keyBytes, "AES"),
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )
        val plaintext = cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
        deserializeSummary(plaintext)
    }.getOrNull()

    fun buildFallbackSmsText(
        summary: FamilyAlertSummary,
        parentLabel: String = "Máy bố mẹ"
    ): String {
        val levelLabel = when (summary.riskLevel) {
            RiskLevel.CRITICAL -> "NGUY CƠ RẤT CAO"
            RiskLevel.HIGH -> "NGUY CƠ CAO"
            else -> "CẦN LƯU Ý"
        }
        return "[Lá Chắn Gia Đình] $parentLabel gặp cảnh báo $levelLabel " +
            "(${summary.score}/100, nguồn: ${summary.sourceType}). " +
            "Lý do: ${summary.topReasonVi} Hãy gọi kiểm tra giúp bố mẹ ngay."
    }

    private fun serializeSummary(summary: FamilyAlertSummary): String {
        val enc = Base64.getEncoder()
        val reasonB64 = enc.encodeToString(summary.topReasonVi.toByteArray(Charsets.UTF_8))
        val idB64 = enc.encodeToString(summary.alertId.toByteArray(Charsets.UTF_8))
        val srcB64 = enc.encodeToString(summary.sourceType.toByteArray(Charsets.UTF_8))
        return listOf(
            "1",
            idB64,
            summary.riskLevel.name,
            summary.score.toString(),
            srcB64,
            reasonB64,
            summary.timestampEpochMs.toString()
        ).joinToString(separator = "|")
    }

    private fun deserializeSummary(serialized: String): FamilyAlertSummary? {
        val parts = serialized.split('|')
        if (parts.size != 7 || parts[0] != "1") return null
        val dec = Base64.getDecoder()
        return FamilyAlertSummary(
            alertId = dec.decode(parts[1]).toString(Charsets.UTF_8),
            riskLevel = RiskLevel.valueOf(parts[2]),
            score = parts[3].toInt(),
            sourceType = dec.decode(parts[4]).toString(Charsets.UTF_8),
            topReasonVi = dec.decode(parts[5]).toString(Charsets.UTF_8),
            timestampEpochMs = parts[6].toLong()
        )
    }
}
