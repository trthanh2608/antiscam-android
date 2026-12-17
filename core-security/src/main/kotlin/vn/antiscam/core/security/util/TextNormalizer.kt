package vn.antiscam.core.security.util

import java.text.Normalizer

/**
 * Text normalization, Vietnamese accent folding, homograph confusable mapping,
 * and string similarity utilities for offline scam detection.
 */
object TextNormalizer {

    const val MAX_INPUT_LENGTH = 4_000

    private val COMBINING_DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val MULTI_WHITESPACE_REGEX = Regex("\\s+")

    // Maps common Cyrillic and Greek homoglyphs to Latin equivalents
    private val CONFUSABLE_CHAR_MAP = mapOf(
        '\u0430' to 'a',
        '\u0435' to 'e',
        '\u043E' to 'o',
        '\u0440' to 'p',
        '\u0441' to 'c',
        '\u0445' to 'x',
        '\u0456' to 'i',
        '\u0443' to 'y',
        '\u0458' to 'j',
        '\u04BB' to 'h',
        '\u0455' to 's',
        '\u04CF' to 'l',
        '\u03B1' to 'a',
        '\u03BF' to 'o',
        '\u03C1' to 'p',
        '\u03B5' to 'e'
    )

    fun clampInput(input: String): String =
        if (input.length > MAX_INPUT_LENGTH) input.substring(0, MAX_INPUT_LENGTH) else input

    fun normalizeUnicode(input: String): String {
        val clamped = clampInput(input)
        val nfc = Normalizer.normalize(clamped, Normalizer.Form.NFC)
        return nfc.replace(MULTI_WHITESPACE_REGEX, " ").trim()
    }

    /**
     * Converts Vietnamese text to lowercase ASCII-folded form (including đ -> d)
     * so accented and unaccented SMS messages are matched uniformly.
     */
    fun foldVietnamese(input: String): String {
        val clamped = clampInput(input)
        val replacedD = clamped.replace('đ', 'd').replace('Đ', 'd')
        val decomposed = Normalizer.normalize(replacedD, Normalizer.Form.NFD)
        return COMBINING_DIACRITICS_REGEX.replace(decomposed, "")
            .lowercase()
            .replace(MULTI_WHITESPACE_REGEX, " ")
            .trim()
    }

    /**
     * Maps Cyrillic/Greek homoglyphs and common digit substitutions (0->o, 1->l, rn->m)
     * in domain labels to catch visual typosquatting.
     */
    fun normalizeConfusables(domainLabel: String): String {
        val sb = StringBuilder(domainLabel.length)
        for (ch in domainLabel.lowercase()) {
            val mapped = CONFUSABLE_CHAR_MAP[ch] ?: when (ch) {
                '0' -> 'o'
                '1' -> 'l'
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString().replace("rn", "m")
    }

    fun containsMixedScripts(host: String): Boolean {
        var hasLatin = false
        var hasNonLatinLetter = false
        for (ch in host) {
            if (!ch.isLetter()) continue
            val script = Character.UnicodeScript.of(ch.code)
            when (script) {
                Character.UnicodeScript.LATIN -> hasLatin = true
                Character.UnicodeScript.CYRILLIC,
                Character.UnicodeScript.GREEK -> hasNonLatinLetter = true
                else -> if (ch.code > 127) hasNonLatinLetter = true
            }
        }
        return hasLatin && hasNonLatinLetter
    }

    fun levenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)

        for (i in a.indices) {
            curr[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                curr[j + 1] = minOf(
                    curr[j] + 1,
                    prev[j + 1] + 1,
                    prev[j] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}
