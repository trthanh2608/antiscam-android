package vn.antiscam.android.guardian

/**
 * Pure Kotlin debouncer preventing duplicate scans when MediaStore and FileObserver
 * fire simultaneously for the same downloaded .apk file path.
 */
class ApkScanDebouncer(
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val debounceMs: Long = DEFAULT_DEBOUNCE_MS,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES
) {

    private val lock = Any()
    private val lastScanByPath = LinkedHashMap<String, Long>(maxEntries, 0.75f, true)

    fun shouldScan(path: String): Boolean {
        val normalized = path.trim()
        if (normalized.isEmpty()) return false
        val now = nowMs()

        synchronized(lock) {
            pruneExpired(now)
            val previous = lastScanByPath[normalized]
            if (previous != null && (now - previous) < debounceMs) {
                return false
            }
            lastScanByPath[normalized] = now
            while (lastScanByPath.size > maxEntries) {
                val eldest = lastScanByPath.entries.firstOrNull()?.key ?: break
                lastScanByPath.remove(eldest)
            }
            return true
        }
    }

    private fun pruneExpired(now: Long) {
        val iterator = lastScanByPath.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if ((now - entry.value) >= debounceMs) {
                iterator.remove()
            }
        }
    }

    companion object {
        const val DEFAULT_DEBOUNCE_MS = 10_000L
        const val DEFAULT_MAX_ENTRIES = 100
    }
}
