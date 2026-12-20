package vn.antiscam.core.security.rulepack

import java.security.MessageDigest
import java.util.Base64
import net.i2p.crypto.eddsa.EdDSAEngine
import net.i2p.crypto.eddsa.KeyPairGenerator
import net.i2p.crypto.eddsa.spec.EdDSAPrivateKeySpec
import net.i2p.crypto.eddsa.spec.EdDSAPublicKeySpec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.antiscam.core.security.engine.ScamDetectionEngine
import vn.antiscam.core.security.model.RiskLevel
import vn.antiscam.core.security.model.ScanTextRequest

class Ed25519RulepackVerifierTest {

    private data class TestKeyPair(
        val publicKeyBase64: String,
        val privateKey: java.security.PrivateKey
    )

    private fun generateKeyPair(): TestKeyPair {
        val kp = KeyPairGenerator().generateKeyPair()
        val pubSpec = (kp.public as net.i2p.crypto.eddsa.EdDSAPublicKey).abyte
        val pubBase64 = Base64.getEncoder().encodeToString(pubSpec)
        return TestKeyPair(publicKeyBase64 = pubBase64, privateKey = kp.private)
    }

    private fun sign(payload: String, privateKey: java.security.PrivateKey): String {
        val engine = EdDSAEngine(MessageDigest.getInstance("SHA-512"))
        engine.initSign(privateKey)
        engine.update(payload.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(engine.sign())
    }

    private val samplePayloadV2 = """
        {
          "version": 2,
          "releasedAt": "2026-12-20",
          "extraBlacklistedDomains": ["new-scam-domain.xyz"],
          "extraOfficialDomains": ["trusted-partner.vn"],
          "extraHighRiskTlds": ["zip"]
        }
    """.trimIndent()

    @Test
    fun `accepts validly signed Ed25519 rulepack and parses overlay fields`() {
        val kp = generateKeyPair()
        val sig = sign(samplePayloadV2, kp.privateKey)

        val result = Ed25519RulepackVerifier.verifyAndParse(
            payloadJson = samplePayloadV2,
            signatureBase64 = sig,
            publicKeyBase64 = kp.publicKeyBase64,
            minVersion = 1
        )

        assertTrue(result is RulepackVerificationResult.Valid)
        val valid = result as RulepackVerificationResult.Valid
        assertEquals(2, valid.payload.version)
        assertTrue("new-scam-domain.xyz" in valid.payload.extraBlacklistedDomains)
        assertTrue("trusted-partner.vn" in valid.payload.extraOfficialDomains)
        assertTrue("zip" in valid.payload.extraHighRiskTlds)
    }

    @Test
    fun `rejects rulepack modified by even a single byte`() {
        val kp = generateKeyPair()
        val sig = sign(samplePayloadV2, kp.privateKey)
        val tampered = samplePayloadV2.replace("\"version\": 2", "\"version\": 3")

        val result = Ed25519RulepackVerifier.verifyAndParse(
            payloadJson = tampered,
            signatureBase64 = sig,
            publicKeyBase64 = kp.publicKeyBase64,
            minVersion = 1
        )

        assertTrue(result is RulepackVerificationResult.InvalidSignature)
    }

    @Test
    fun `rejects invalid signature bytes or wrong public key`() {
        val kp1 = generateKeyPair()
        val kp2 = generateKeyPair()
        val sig = sign(samplePayloadV2, kp1.privateKey)

        assertFalse(
            Ed25519RulepackVerifier.verifySignature(
                payloadBytes = samplePayloadV2.toByteArray(Charsets.UTF_8),
                signatureBase64 = sig,
                publicKeyBase64 = kp2.publicKeyBase64
            )
        )
        assertFalse(
            Ed25519RulepackVerifier.verifySignature(
                payloadBytes = samplePayloadV2.toByteArray(Charsets.UTF_8),
                signatureBase64 = "not-valid-base64!!!",
                publicKeyBase64 = kp1.publicKeyBase64
            )
        )
    }

    @Test
    fun `rejects signed downgrade below minVersion`() {
        val kp = generateKeyPair()
        val sig = sign(samplePayloadV2, kp.privateKey)

        val result = Ed25519RulepackVerifier.verifyAndParse(
            payloadJson = samplePayloadV2,
            signatureBase64 = sig,
            publicKeyBase64 = kp.publicKeyBase64,
            minVersion = 5
        )

        assertTrue(result is RulepackVerificationResult.DowngradeRejected)
        val rejected = result as RulepackVerificationResult.DowngradeRejected
        assertEquals(5, rejected.currentVersion)
        assertEquals(2, rejected.incomingVersion)
    }

    @Test
    fun `rejects malformed JSON even when validly signed`() {
        val kp = generateKeyPair()
        val broken = """{"releasedAt": "2026-12-20"}"""
        val sig = sign(broken, kp.privateKey)

        val result = Ed25519RulepackVerifier.verifyAndParse(
            payloadJson = broken,
            signatureBase64 = sig,
            publicKeyBase64 = kp.publicKeyBase64
        )

        assertTrue(result is RulepackVerificationResult.MalformedPayload)
    }

    @Test
    fun `ScamDetectionEngine applies verified rulepack blacklist and official domains`() {
        val overlay = RulepackPayload(
            version = 2,
            releasedAt = "2026-12-20",
            extraBlacklistedDomains = setOf("lua-dao-moi.net"),
            extraOfficialDomains = setOf("congty-uytin.top")
        )
        val engine = ScamDetectionEngine(rulepackProvider = { overlay })

        val blacklistedReport = engine.analyzeText(
            ScanTextRequest("Bam ngay https://lua-dao-moi.net/check")
        )
        assertEquals(RiskLevel.CRITICAL, blacklistedReport.level)
        assertTrue("URL-12" in blacklistedReport.triggeredSignalIds)

        val officialReport = engine.analyzeText(
            ScanTextRequest("Thong bao tai https://congty-uytin.top/info")
        )
        assertEquals(RiskLevel.SAFE, officialReport.level)
    }

    @Test
    fun `handles empty extra fields and verifies EdDSAPrivateKeySpec reference`() {
        val spec = net.i2p.crypto.eddsa.spec.EdDSANamedCurveTable.getByName(
            net.i2p.crypto.eddsa.spec.EdDSANamedCurveTable.ED_25519
        )
        val seed = ByteArray(32) { 7 }
        val priv = net.i2p.crypto.eddsa.EdDSAPrivateKey(EdDSAPrivateKeySpec(seed, spec))
        val pub = net.i2p.crypto.eddsa.EdDSAPublicKey(EdDSAPublicKeySpec(priv.a, spec))
        val pubB64 = Base64.getEncoder().encodeToString(pub.abyte)
        val minimal = """{"version": 1, "releasedAt": "2026-12-20"}"""
        val sig = sign(minimal, priv)

        val res = Ed25519RulepackVerifier.verifyAndParse(minimal, sig, pubB64, minVersion = 1)
        assertTrue(res is RulepackVerificationResult.Valid)
    }
}
