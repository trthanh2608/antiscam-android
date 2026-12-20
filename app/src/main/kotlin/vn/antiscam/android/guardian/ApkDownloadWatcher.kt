package vn.antiscam.android.guardian

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.FileObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import vn.antiscam.android.AntiScamApplication
import vn.antiscam.core.data.local.entity.AlertHistoryEntity
import vn.antiscam.core.security.model.RiskLevel

/**
 * Watches the Downloads directory (FileObserver + MediaStore.Downloads observer on API 29+)
 * to inspect newly downloaded .apk archives before the user taps Install.
 */
class ApkDownloadWatcher(
    private val context: Context,
    private val scope: CoroutineScope,
    private val debouncer: ApkScanDebouncer = ApkScanDebouncer()
) {

    private var fileObserver: FileObserver? = null
    private var mediaObserver: ContentObserver? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun start() {
        startFileObserver()
        startMediaStoreObserver()
    }

    fun stop() {
        runCatching { fileObserver?.stopWatching() }
        fileObserver = null
        mediaObserver?.let { observer ->
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
        mediaObserver = null
    }

    private fun startFileObserver() {
        val downloadsDir = Environment.getExternalStoragePublicDirectory(
            Environment.DIRECTORY_DOWNLOADS
        ) ?: return
        if (!downloadsDir.exists() || !downloadsDir.isDirectory) return

        val mask = FileObserver.CLOSE_WRITE or FileObserver.MOVED_TO
        val observer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            object : FileObserver(downloadsDir, mask) {
                override fun onEvent(event: Int, path: String?) {
                    handleCandidateFile(downloadsDir, path)
                }
            }
        } else {
            @Suppress("DEPRECATION")
            object : FileObserver(downloadsDir.absolutePath, mask) {
                override fun onEvent(event: Int, path: String?) {
                    handleCandidateFile(downloadsDir, path)
                }
            }
        }

        runCatching {
            observer.startWatching()
            fileObserver = observer
        }
    }

    private fun startMediaStoreObserver() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return

        val observer = object : ContentObserver(mainHandler) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                scope.launch(Dispatchers.IO) {
                    queryLatestApkFromMediaStore(uri)
                }
            }
        }

        runCatching {
            context.contentResolver.registerContentObserver(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                true,
                observer
            )
            mediaObserver = observer
        }
    }

    private fun handleCandidateFile(baseDir: File, relativeName: String?) {
        if (relativeName.isNullOrBlank()) return
        if (!relativeName.lowercase().endsWith(".apk")) return

        val apkFile = File(baseDir, relativeName)
        if (!apkFile.isFile) return
        scope.launch(Dispatchers.IO) {
            inspectApkPath(apkFile.absolutePath)
        }
    }

    private suspend fun queryLatestApkFromMediaStore(changedUri: Uri?) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return

        val targetUri = changedUri ?: MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.MediaColumns.DATA,
            MediaStore.MediaColumns.DISPLAY_NAME
        )

        val candidatePath: String? = runCatching {
            context.contentResolver.query(
                targetUri,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_ADDED} DESC"
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val dataIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                val nameIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val displayName = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                val filePath = if (dataIdx >= 0) cursor.getString(dataIdx) else null
                val isApk = filePath?.lowercase()?.endsWith(".apk") == true ||
                    displayName?.lowercase()?.endsWith(".apk") == true
                if (filePath != null && isApk) filePath else null
            }
        }.getOrNull()

        if (candidatePath != null) {
            inspectApkPath(candidatePath)
        }
    }

    private suspend fun inspectApkPath(apkPath: String) {
        if (!debouncer.shouldScan(apkPath)) return
        val file = File(apkPath)
        if (!file.exists() || !file.isFile) return

        val app = context.applicationContext as? AntiScamApplication ?: return
        val container = app.container
        val auditInput = AndroidPackageAuditMapper.fromApkFile(context, apkPath) ?: return
        val report = container.packageSecurityAuditor.audit(auditInput)

        if (report.level == RiskLevel.SAFE) return

        val summaryReason = report.reasons.firstOrNull()
            ?: "Phát hiện tệp cài đặt .apk có dấu hiệu rủi ro."

        container.alertHistoryDao.insert(
            AlertHistoryEntity(
                sourceType = "APK_DOWNLOAD",
                riskScore = report.score,
                riskLevel = report.level.name,
                summaryReason = "${auditInput.appLabel}: $summaryReason",
                triggeredSignalIdsCsv = report.triggeredSignalIds.joinToString(","),
                createdAtEpochMs = System.currentTimeMillis()
            )
        )

        GuardianAlertNotifier.notifyRiskyApp(
            context = context,
            appLabel = auditInput.appLabel,
            report = report,
            isPreinstallApk = true
        )
    }
}
