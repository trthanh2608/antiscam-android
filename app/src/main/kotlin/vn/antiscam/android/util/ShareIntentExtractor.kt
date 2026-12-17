package vn.antiscam.android.util

import vn.antiscam.core.security.util.TextNormalizer

/**
 * Extracts and sanitizes shared text from Android ACTION_SEND intents (e.g., Zalo, Chrome, SMS).
 */
object ShareIntentExtractor {

    fun extractSharedText(action: String?, mimeType: String?, extraText: String?): String? {
        if (action != "android.intent.action.SEND") return null
        if (mimeType == null || !mimeType.startsWith("text/")) return null
        val trimmed = extraText?.trim().orEmpty()
        if (trimmed.isBlank()) return null
        return TextNormalizer.clampInput(trimmed)
    }
}
