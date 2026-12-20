package vn.antiscam.android.rulepack

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import vn.antiscam.android.AntiScamApplication

/**
 * Opt-in background worker performing one-way HTTPS fetch of Ed25519-signed rulepacks.
 * Strictly zero telemetry: uploads no user data, device ID, or scan history.
 */
class RulepackSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AntiScamApplication ?: return Result.success()
        val container = app.container
        val settings = container.preferencesDataStore.settingsFlow.first()
        if (!settings.rulepackAutoSyncEnabled) {
            return Result.success()
        }

        val outcome = container.rulepackSyncManager.syncFromUrls()
        val statusText = when (outcome) {
            is RulepackSyncOutcome.Updated ->
                "Đã cập nhật bộ quy tắc ký số Ed25519 (v${outcome.version})."
            is RulepackSyncOutcome.UpToDate ->
                "Bộ quy tắc đã mới nhất (v${outcome.version})."
            is RulepackSyncOutcome.Rejected ->
                "Đã từ chối bản cập nhật không hợp lệ: ${outcome.reason}"
            is RulepackSyncOutcome.OfflineFallback -> outcome.reason
        }
        val activeVersion = container.rulepackSyncManager.getActiveRulepack().version
        container.preferencesDataStore.updateRulepackSyncMeta(activeVersion, statusText)
        return Result.success()
    }
}
