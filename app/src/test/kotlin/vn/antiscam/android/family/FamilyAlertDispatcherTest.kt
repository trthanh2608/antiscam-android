package vn.antiscam.android.family

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.antiscam.core.data.local.entity.FamilyGuardianEntity
import vn.antiscam.core.security.family.EncryptedFamilyPayload
import vn.antiscam.core.security.family.FamilyAlertPayloadBuilder
import vn.antiscam.core.security.family.FamilyPairingProtocol
import vn.antiscam.core.security.model.RiskLevel

class FamilyAlertDispatcherTest {

    private fun sampleGuardian(alertsEnabled: Boolean = true): FamilyGuardianEntity {
        val token = FamilyPairingProtocol.generateToken("Máy bố mẹ")
        return FamilyGuardianEntity(
            id = 1,
            displayName = "Con trai Minh",
            phoneNumber = "0909123456",
            sharedSecretBase64 = token.sessionSecretBase64,
            pairedAtEpochMs = 1_000L,
            alertsEnabled = alertsEnabled
        )
    }

    private fun sampleSummary(level: RiskLevel) = FamilyAlertPayloadBuilder.buildMinimalSummary(
        alertId = "10",
        riskLevel = level,
        score = if (level == RiskLevel.CRITICAL) 90 else 40,
        sourceType = "NOTIFICATION",
        reasons = listOf("Nghi vấn link giả mạo VNeID."),
        timestampEpochMs = 2_000L
    )

    @Test
    fun `skips dispatch when opt-in consent is OFF`() = runBlocking<Unit> {
        val dispatcher = FamilyAlertDispatcher(
            relayClient = object : FamilyRelayClient {
                override suspend fun postEncrypted(
                    endpointUrl: String,
                    payload: EncryptedFamilyPayload
                ) = true
            }
        )

        val result = dispatcher.dispatch(
            summary = sampleSummary(RiskLevel.CRITICAL),
            guardians = listOf(sampleGuardian()),
            optInEnabled = false,
            smsFallbackEnabled = true,
            relayEndpointUrl = "https://relay.example.com/alerts"
        )
        assertTrue(result is FamilyDispatchResult.Skipped)
    }

    @Test
    fun `skips dispatch for SAFE and CAUTION alerts`() = runBlocking<Unit> {
        val dispatcher = FamilyAlertDispatcher()
        val res = dispatcher.dispatch(
            summary = sampleSummary(RiskLevel.CAUTION),
            guardians = listOf(sampleGuardian()),
            optInEnabled = true,
            smsFallbackEnabled = true
        )
        assertTrue(res is FamilyDispatchResult.Skipped)
    }

    @Test
    fun `encrypts and sends HIGH or CRITICAL alert via HTTPS relay`() = runBlocking<Unit> {
        val guardian = sampleGuardian()
        var captured: EncryptedFamilyPayload? = null
        val dispatcher = FamilyAlertDispatcher(
            relayClient = object : FamilyRelayClient {
                override suspend fun postEncrypted(
                    endpointUrl: String,
                    payload: EncryptedFamilyPayload
                ): Boolean {
                    captured = payload
                    return true
                }
            }
        )

        val summary = sampleSummary(RiskLevel.CRITICAL)
        val result = dispatcher.dispatch(
            summary = summary,
            guardians = listOf(guardian),
            optInEnabled = true,
            smsFallbackEnabled = true,
            relayEndpointUrl = "https://relay.example.com/alerts"
        )

        assertEquals(FamilyDispatchResult.SentViaRelay(1), result)
        val decrypted = FamilyAlertPayloadBuilder.decryptFromRelay(
            captured!!,
            guardian.sharedSecretBase64
        )
        assertEquals(summary, decrypted)
    }

    @Test
    fun `falls back to offline SMS draft when relay fails and fallback is enabled`() =
        runBlocking<Unit> {
            val dispatcher = FamilyAlertDispatcher(
                relayClient = object : FamilyRelayClient {
                    override suspend fun postEncrypted(
                        endpointUrl: String,
                        payload: EncryptedFamilyPayload
                    ) = false
                }
            )

            val result = dispatcher.dispatch(
                summary = sampleSummary(RiskLevel.CRITICAL),
                guardians = listOf(sampleGuardian()),
                optInEnabled = true,
                smsFallbackEnabled = true,
                relayEndpointUrl = "https://relay.example.com/alerts"
            )

            assertTrue(result is FamilyDispatchResult.SmsFallbackReady)
            val fallback = result as FamilyDispatchResult.SmsFallbackReady
            assertEquals(listOf("0909123456"), fallback.phones)
            assertTrue(fallback.smsBody.contains("NGUY CƠ RẤT CAO"))
        }
}
