package vn.antiscam.android.family

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.antiscam.core.data.local.entity.FamilyGuardianEntity
import vn.antiscam.core.security.family.EncryptedFamilyPayload
import vn.antiscam.core.security.family.FamilyAlertPayloadBuilder
import vn.antiscam.core.security.family.FamilyAlertSummary
import vn.antiscam.core.security.model.RiskLevel

/**
 * Minimal relay transport interface carrying only opaque AES-256-GCM encrypted envelopes.
 */
interface FamilyRelayClient {
    suspend fun postEncrypted(endpointUrl: String, payload: EncryptedFamilyPayload): Boolean
}

/**
 * HTTPS-only POST relay client (zero plaintext message data, strict 10s timeouts).
 */
class HttpsFamilyRelayClient : FamilyRelayClient {

    override suspend fun postEncrypted(
        endpointUrl: String,
        payload: EncryptedFamilyPayload
    ): Boolean {
        return withContext(Dispatchers.IO) {
            if (!endpointUrl.startsWith("https://")) return@withContext false
            runCatching {
                val json = """{"alg":"${payload.algorithm}",""" +
                    """"iv":"${payload.ivBase64}",""" +
                    """"ct":"${payload.ciphertextBase64}"}"""
                val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                try {
                    conn.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    conn.responseCode in 200..299
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(false)
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000
    }
}

sealed interface FamilyDispatchResult {
    data class SentViaRelay(val count: Int) : FamilyDispatchResult
    data class SmsFallbackReady(
        val phones: List<String>,
        val smsBody: String
    ) : FamilyDispatchResult
    data class Skipped(val reason: String) : FamilyDispatchResult
}

/**
 * Enforces explicit Opt-in consent, minimal metadata, AES-256-GCM encryption, and
 * offline SMS fallback draft creation (ACTION_SENDTO, never silent SEND_SMS).
 */
class FamilyAlertDispatcher(
    private val relayClient: FamilyRelayClient = HttpsFamilyRelayClient()
) {

    suspend fun dispatch(
        summary: FamilyAlertSummary,
        guardians: List<FamilyGuardianEntity>,
        optInEnabled: Boolean,
        smsFallbackEnabled: Boolean,
        relayEndpointUrl: String = ""
    ): FamilyDispatchResult {
        if (!optInEnabled) {
            return FamilyDispatchResult.Skipped("Chưa bật chia sẻ cảnh báo gia đình (Opt-in).")
        }
        if (summary.riskLevel != RiskLevel.HIGH && summary.riskLevel != RiskLevel.CRITICAL) {
            return FamilyDispatchResult.Skipped("Chỉ chia sẻ cảnh báo mức CAO hoặc RẤT CAO.")
        }
        val activeGuardians = guardians.filter { it.alertsEnabled }
        if (activeGuardians.isEmpty()) {
            return FamilyDispatchResult.Skipped("Chưa có người thân nào được bật nhận cảnh báo.")
        }

        if (relayEndpointUrl.startsWith("https://")) {
            var delivered = 0
            for (guardian in activeGuardians) {
                val encrypted = runCatching {
                    FamilyAlertPayloadBuilder.encryptForRelay(
                        summary = summary,
                        sharedSecretBase64 = guardian.sharedSecretBase64
                    )
                }.getOrNull() ?: continue
                if (relayClient.postEncrypted(relayEndpointUrl, encrypted)) {
                    delivered++
                }
            }
            if (delivered > 0) {
                return FamilyDispatchResult.SentViaRelay(delivered)
            }
        }

        if (smsFallbackEnabled) {
            val phones = activeGuardians.map { it.phoneNumber.trim() }.filter { it.isNotBlank() }
            if (phones.isNotEmpty()) {
                val smsBody = FamilyAlertPayloadBuilder.buildFallbackSmsText(summary)
                return FamilyDispatchResult.SmsFallbackReady(phones = phones, smsBody = smsBody)
            }
        }

        return FamilyDispatchResult.Skipped("Chưa cấu hình relay hoặc SMS dự phòng.")
    }
}
