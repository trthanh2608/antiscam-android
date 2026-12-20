package vn.antiscam.android.rulepack

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.io.File
import java.util.concurrent.TimeUnit
import vn.antiscam.core.security.rulepack.Ed25519RulepackVerifier
import vn.antiscam.core.security.rulepack.RulepackJsonParser
import vn.antiscam.core.security.rulepack.RulepackPayload
import vn.antiscam.core.security.rulepack.RulepackVerificationResult

/**
 * Outcome of a single one-way signed rulepack synchronization attempt.
 */
sealed interface RulepackSyncOutcome {
    data class Updated(val version: Int) : RulepackSyncOutcome
    data class UpToDate(val version: Int) : RulepackSyncOutcome
    data class Rejected(val reason: String) : RulepackSyncOutcome
    data class OfflineFallback(val reason: String) : RulepackSyncOutcome
}

/**
 * Manages the active rulepack overlay with fail-closed Ed25519 verification,
 * anti-downgrade checks, bundled default fallback, and opt-in WorkManager scheduling.
 */
class RulepackSyncManager(
    private val storageDir: File,
    private val defaultPayloadProvider: () -> RulepackPayload,
    private val fetcher: RulepackFetcher = HttpsRulepackFetcher(),
    private val publicKeyBase64: String = PINNED_PUBLIC_KEY_BASE64
) {

    @Volatile
    private var cachedRulepack: RulepackPayload? = null

    private val activeFile: File
        get() = File(storageDir, ACTIVE_RULEPACK_FILE)

    fun getActiveRulepack(): RulepackPayload {
        cachedRulepack?.let { return it }
        val loaded = runCatching {
            if (activeFile.exists()) {
                RulepackJsonParser.parsePayload(activeFile.readText(Charsets.UTF_8))
            } else {
                null
            }
        }.getOrNull() ?: defaultPayloadProvider()
        cachedRulepack = loaded
        return loaded
    }

    suspend fun syncFromUrls(
        payloadUrl: String = DEFAULT_RULEPACK_URL,
        signatureUrl: String = DEFAULT_SIGNATURE_URL
    ): RulepackSyncOutcome {
        if (!payloadUrl.startsWith("https://") || !signatureUrl.startsWith("https://")) {
            return RulepackSyncOutcome.Rejected("Chỉ chấp nhận đường dẫn HTTPS bảo mật.")
        }
        if (publicKeyBase64.isBlank()) {
            return RulepackSyncOutcome.OfflineFallback(
                "Chưa cấu hình khóa công khai Ed25519 — giữ nguyên bộ quy tắc gốc."
            )
        }

        val current = getActiveRulepack()
        val envelope = fetcher.fetch(payloadUrl, signatureUrl)
            ?: return RulepackSyncOutcome.OfflineFallback(
                "Không thể kết nối hoặc ngoại tuyến — tiếp tục dùng bộ quy tắc v${current.version}."
            )

        return when (
            val result = Ed25519RulepackVerifier.verifyAndParse(
                payloadJson = envelope.payloadJson,
                signatureBase64 = envelope.signatureBase64,
                publicKeyBase64 = publicKeyBase64,
                minVersion = current.version
            )
        ) {
            is RulepackVerificationResult.Valid -> {
                if (result.payload.version == current.version) {
                    RulepackSyncOutcome.UpToDate(current.version)
                } else {
                    storageDir.mkdirs()
                    activeFile.writeText(result.rawJson, Charsets.UTF_8)
                    cachedRulepack = result.payload
                    RulepackSyncOutcome.Updated(result.payload.version)
                }
            }
            is RulepackVerificationResult.InvalidSignature ->
                RulepackSyncOutcome.Rejected(result.reason)
            is RulepackVerificationResult.DowngradeRejected ->
                RulepackSyncOutcome.Rejected(
                    "Từ chối hạ cấp bộ quy tắc (v${result.incomingVersion} < " +
                        "v${result.currentVersion})."
                )
            is RulepackVerificationResult.MalformedPayload ->
                RulepackSyncOutcome.Rejected(result.reason)
        }
    }

    fun clearDownloadedRulepack() {
        runCatching { if (activeFile.exists()) activeFile.delete() }
        cachedRulepack = null
    }

    companion object {
        private const val ACTIVE_RULEPACK_FILE = "rulepack_active.json"
        private const val DEFAULT_RULEPACK_ASSET = "rulepack_default.json"
        const val WORK_NAME = "antiscam_rulepack_sync"

        // Intentionally blank until an offline Ed25519 keypair is generated with
        // tools/sign_rulepack.py (fail-closed: refuses unpinned network rulepacks).
        const val PINNED_PUBLIC_KEY_BASE64 = ""
        const val DEFAULT_RULEPACK_URL =
            "https://trthanh2608.github.io/antiscam-android/rulepack/rulepack.json"
        const val DEFAULT_SIGNATURE_URL =
            "https://trthanh2608.github.io/antiscam-android/rulepack/rulepack.json.sig"

        fun create(context: Context): RulepackSyncManager {
            val appContext = context.applicationContext
            return RulepackSyncManager(
                storageDir = appContext.filesDir,
                defaultPayloadProvider = { loadBundledDefault(appContext) }
            )
        }

        private fun loadBundledDefault(context: Context): RulepackPayload = runCatching {
            val json = context.assets.open(DEFAULT_RULEPACK_ASSET)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            RulepackJsonParser.parsePayload(json)
        }.getOrElse {
            RulepackPayload(version = 1, releasedAt = "2026-12-20")
        }

        fun schedulePeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<RulepackSyncWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancelPeriodicSync(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_NAME)
        }
    }
}
