package vn.antiscam.android.rulepack

import java.nio.file.Files
import java.security.MessageDigest
import java.util.Base64
import kotlinx.coroutines.runBlocking
import net.i2p.crypto.eddsa.EdDSAEngine
import net.i2p.crypto.eddsa.EdDSAPublicKey
import net.i2p.crypto.eddsa.KeyPairGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.antiscam.core.security.rulepack.RulepackPayload
import vn.antiscam.core.security.rulepack.SignedRulepackEnvelope

class RulepackSyncManagerTest {

    private fun generateKeyPair(): Pair<String, java.security.PrivateKey> {
        val kp = KeyPairGenerator().generateKeyPair()
        val pubBytes = (kp.public as EdDSAPublicKey).abyte
        return Base64.getEncoder().encodeToString(pubBytes) to kp.private
    }

    private fun sign(payload: String, privateKey: java.security.PrivateKey): String {
        val engine = EdDSAEngine(MessageDigest.getInstance("SHA-512"))
        engine.initSign(privateKey)
        engine.update(payload.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(engine.sign())
    }

    private val defaultPayload = RulepackPayload(version = 1, releasedAt = "2026-12-20")

    @Test
    fun `valid signed rulepack updates active overlay and persists to disk`() = runBlocking<Unit> {
        val dir = Files.createTempDirectory("rulepack_ok").toFile()
        val (pubB64, privKey) = generateKeyPair()
        val jsonV2 = """{"version":2,"releasedAt":"2026-12-21",""" +
            """"extraBlacklistedDomains":["evil-new.xyz"]}"""
        val sigV2 = sign(jsonV2, privKey)

        val manager = RulepackSyncManager(
            storageDir = dir,
            defaultPayloadProvider = { defaultPayload },
            fetcher = object : RulepackFetcher {
                override suspend fun fetch(payloadUrl: String, signatureUrl: String) =
                    SignedRulepackEnvelope(jsonV2, sigV2)
            },
            publicKeyBase64 = pubB64
        )

        val outcome = manager.syncFromUrls(
            payloadUrl = "https://example.com/rulepack.json",
            signatureUrl = "https://example.com/rulepack.json.sig"
        )
        assertEquals(RulepackSyncOutcome.Updated(2), outcome)
        assertEquals(2, manager.getActiveRulepack().version)
        assertTrue("evil-new.xyz" in manager.getActiveRulepack().extraBlacklistedDomains)
        dir.deleteRecursively()
    }

    @Test
    fun `tampered payload is rejected and preserves previous rulepack`() = runBlocking<Unit> {
        val dir = Files.createTempDirectory("rulepack_bad").toFile()
        val (pubB64, privKey) = generateKeyPair()
        val cleanV2 = """{"version":2,"releasedAt":"2026-12-21"}"""
        val sigV2 = sign(cleanV2, privKey)
        val tamperedV2 = """{"version":2,"releasedAt":"2026-12-22"}"""

        val manager = RulepackSyncManager(
            storageDir = dir,
            defaultPayloadProvider = { defaultPayload },
            fetcher = object : RulepackFetcher {
                override suspend fun fetch(payloadUrl: String, signatureUrl: String) =
                    SignedRulepackEnvelope(tamperedV2, sigV2)
            },
            publicKeyBase64 = pubB64
        )

        val outcome = manager.syncFromUrls(
            payloadUrl = "https://example.com/rulepack.json",
            signatureUrl = "https://example.com/rulepack.json.sig"
        )
        assertTrue(outcome is RulepackSyncOutcome.Rejected)
        assertEquals(1, manager.getActiveRulepack().version)
        dir.deleteRecursively()
    }

    @Test
    fun `offline fetch failure safely falls back to bundled default`() = runBlocking<Unit> {
        val dir = Files.createTempDirectory("rulepack_offline").toFile()
        val (pubB64, _) = generateKeyPair()

        val manager = RulepackSyncManager(
            storageDir = dir,
            defaultPayloadProvider = { defaultPayload },
            fetcher = object : RulepackFetcher {
                override suspend fun fetch(payloadUrl: String, signatureUrl: String) = null
            },
            publicKeyBase64 = pubB64
        )

        val outcome = manager.syncFromUrls(
            payloadUrl = "https://example.com/rulepack.json",
            signatureUrl = "https://example.com/rulepack.json.sig"
        )
        assertTrue(outcome is RulepackSyncOutcome.OfflineFallback)
        assertEquals(1, manager.getActiveRulepack().version)
        dir.deleteRecursively()
    }

    @Test
    fun `rejects non-HTTPS URL before contacting fetcher`() = runBlocking<Unit> {
        val dir = Files.createTempDirectory("rulepack_http").toFile()
        val (pubB64, _) = generateKeyPair()
        var called = false

        val manager = RulepackSyncManager(
            storageDir = dir,
            defaultPayloadProvider = { defaultPayload },
            fetcher = object : RulepackFetcher {
                override suspend fun fetch(
                    payloadUrl: String,
                    signatureUrl: String
                ): SignedRulepackEnvelope? {
                    called = true
                    return null
                }
            },
            publicKeyBase64 = pubB64
        )

        val outcome = manager.syncFromUrls(
            payloadUrl = "http://example.com/rulepack.json",
            signatureUrl = "http://example.com/rulepack.json.sig"
        )
        assertTrue(outcome is RulepackSyncOutcome.Rejected)
        assertTrue(!called)
        dir.deleteRecursively()
    }
}
