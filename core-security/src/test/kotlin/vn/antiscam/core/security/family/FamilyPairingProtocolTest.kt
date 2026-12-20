package vn.antiscam.core.security.family

import java.util.Base64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.antiscam.core.security.model.RiskLevel

class FamilyPairingProtocolTest {

    @Test
    fun `generates 6-digit token and round-trips QR payload`() {
        val token = FamilyPairingProtocol.generateToken("Máy mẹ", nowEpochMs = 1_000L)

        assertEquals(6, token.code6Digits.length)
        assertTrue(token.code6Digits.all { it.isDigit() })
        assertEquals(1_000L + FamilyPairingProtocol.DEFAULT_TTL_MS, token.expiresAtEpochMs)

        val qr = FamilyPairingProtocol.toQrPayload(token)
        val parsed = FamilyPairingProtocol.parseQrPayload(qr)

        assertNotNull(parsed)
        assertEquals(token.code6Digits, parsed?.code6Digits)
        assertEquals(token.sessionSecretBase64, parsed?.sessionSecretBase64)
        assertEquals("Máy mẹ", parsed?.deviceLabel)
    }

    @Test
    fun `rejects invalid QR payload`() {
        assertNull(FamilyPairingProtocol.parseQrPayload("https://evil.example/pair"))
        assertNull(FamilyPairingProtocol.parseQrPayload("antiscam://pair?code=123"))
    }

    @Test
    fun `accepts valid code once and enforces single-use and 5-minute expiry`() {
        val token = FamilyPairingProtocol.generateToken("Máy bố", nowEpochMs = 10_000L)

        val wrong = FamilyPairingProtocol.verifyAndConsume(token, "000000", nowEpochMs = 11_000L)
        if (token.code6Digits != "000000") {
            assertEquals(PairingVerificationResult.InvalidCode, wrong)
        }

        val expired = FamilyPairingProtocol.verifyAndConsume(
            token,
            token.code6Digits,
            nowEpochMs = token.expiresAtEpochMs + 1L
        )
        assertEquals(PairingVerificationResult.Expired, expired)

        val accepted = FamilyPairingProtocol.verifyAndConsume(
            token,
            token.code6Digits,
            nowEpochMs = 20_000L
        )
        assertTrue(accepted is PairingVerificationResult.Accepted)
        val consumedToken = (accepted as PairingVerificationResult.Accepted).token
        assertTrue(consumedToken.consumed)

        val reused = FamilyPairingProtocol.verifyAndConsume(
            consumedToken,
            token.code6Digits,
            nowEpochMs = 21_000L
        )
        assertEquals(PairingVerificationResult.AlreadyUsed, reused)
    }

    @Test
    fun `encrypts and decrypts minimal summary with AES-256-GCM`() {
        val token = FamilyPairingProtocol.generateToken("Máy bố mẹ")
        val summary = FamilyAlertPayloadBuilder.buildMinimalSummary(
            alertId = "42",
            riskLevel = RiskLevel.CRITICAL,
            score = 92,
            sourceType = "NOTIFICATION",
            reasons = listOf("Đường link giả mạo trang web cơ quan nhà nước."),
            timestampEpochMs = 1_700_000_000_000L
        )

        val encrypted = FamilyAlertPayloadBuilder.encryptForRelay(
            summary,
            token.sessionSecretBase64
        )
        assertEquals("AES-256-GCM", encrypted.algorithm)

        val decrypted = FamilyAlertPayloadBuilder.decryptFromRelay(
            encrypted,
            token.sessionSecretBase64
        )
        assertEquals(summary, decrypted)
    }

    @Test
    fun `rejects tampered ciphertext or wrong key in AES-256-GCM decryption`() {
        val token1 = FamilyPairingProtocol.generateToken("Máy 1")
        val token2 = FamilyPairingProtocol.generateToken("Máy 2")
        val summary = FamilyAlertPayloadBuilder.buildMinimalSummary(
            alertId = "7",
            riskLevel = RiskLevel.HIGH,
            score = 70,
            sourceType = "APK",
            reasons = listOf("Ứng dụng cài từ ngoài Google Play."),
            timestampEpochMs = 1_700_000_000_000L
        )

        val encrypted = FamilyAlertPayloadBuilder.encryptForRelay(
            summary,
            token1.sessionSecretBase64
        )
        assertNull(
            FamilyAlertPayloadBuilder.decryptFromRelay(encrypted, token2.sessionSecretBase64)
        )

        val rawCipher = Base64.getDecoder().decode(encrypted.ciphertextBase64)
        rawCipher[0] = (rawCipher[0].toInt() xor 0xFF).toByte()
        val tampered = encrypted.copy(
            ciphertextBase64 = Base64.getEncoder().encodeToString(rawCipher)
        )
        assertNull(
            FamilyAlertPayloadBuilder.decryptFromRelay(tampered, token1.sessionSecretBase64)
        )
    }

    @Test
    fun `builds minimal fallback SMS text clamped to 120-char reason`() {
        val longReason = "A".repeat(200)
        val summary = FamilyAlertPayloadBuilder.buildMinimalSummary(
            alertId = "9",
            riskLevel = RiskLevel.CRITICAL,
            score = 95,
            sourceType = "SCANNER",
            reasons = listOf(longReason),
            timestampEpochMs = 1_700_000_000_000L
        )
        assertEquals(120, summary.topReasonVi.length)

        val sms = FamilyAlertPayloadBuilder.buildFallbackSmsText(summary, "Máy bà ngoại")
        assertTrue(sms.contains("Máy bà ngoại"))
        assertTrue(sms.contains("NGUY CƠ RẤT CAO"))
        assertTrue(sms.contains("95/100"))
    }
}
