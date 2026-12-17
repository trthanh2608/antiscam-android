package vn.antiscam.android.service

import java.security.MessageDigest
import vn.antiscam.core.security.util.TextNormalizer

/**
 * In-memory 5-minute cooldown tracker keyed by SHA-256(packageName|normalizedText).
 * Raw message text is never stored in memory beyond the immediate check.
 */
class NotificationCooldownTracker(
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES
) {

    private val lock = Any()
    private val recentHashes = LinkedHashMap<String, Long>(maxEntries, 0.75f, true)

    fun shouldProcess(packageName: String, content: String): Boolean {
        val normalized = TextNormalizer.foldVietnamese(content)
        if (normalized.isBlank()) return false

        val digestKey = sha256Hex("$packageName|$normalized")
        val now = nowMs()

        synchronized(lock) {
            pruneExpired(now)
            val lastSeen = recentHashes[digestKey]
            if (lastSeen != null && (now - lastSeen) < cooldownMs) {
                return false
            }
            recentHashes[digestKey] = now
            while (recentHashes.size > maxEntries) {
                val eldestKey = recentHashes.entries.firstOrNull()?.key ?: break
                recentHashes.remove(eldestKey)
            }
            return true
        }
    }

    private fun pruneExpired(now: Long) {
        val iterator = recentHashes.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if ((now - entry.value) >= cooldownMs) {
                iterator.remove()
            }
        }
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val DEFAULT_COOLDOWN_MS = 5 * 60 * 1_000L
        const val DEFAULT_MAX_ENTRIES = 200
    }
}
