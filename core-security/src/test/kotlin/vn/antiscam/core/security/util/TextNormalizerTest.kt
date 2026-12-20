package vn.antiscam.core.security.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TextNormalizerTest {

    @Test
    fun `clampInput truncates strings exceeding MAX_INPUT_LENGTH`() {
        val longInput = "a".repeat(TextNormalizer.MAX_INPUT_LENGTH + 500)
        assertEquals(TextNormalizer.MAX_INPUT_LENGTH, TextNormalizer.clampInput(longInput).length)
    }

    @Test
    fun `clampInput leaves shorter input unchanged`() {
        val short = "Xin chao Viet Nam"
        assertEquals(short, TextNormalizer.clampInput(short))
    }

    @Test
    fun `normalizeUnicode applies NFC and collapses whitespace`() {
        val decomposed = "e\u0301   a\u0300\n\t  b"
        assertEquals("\u00E9 \u00E0 b", TextNormalizer.normalizeUnicode(decomposed))
    }

    @Test
    fun `foldVietnamese strips diacritics and maps d-stroke`() {
        val text = "  Cảnh báo: Định danh ĐT   lừa đảo  "
        assertEquals("canh bao: dinh danh dt lua dao", TextNormalizer.foldVietnamese(text))
    }

    @Test
    fun `normalizeConfusables maps cyrillic, greek, digits, and rn digraph`() {
        assertEquals("vneld", TextNormalizer.normalizeConfusables("vn\u04351d"))
        assertEquals("momo", TextNormalizer.normalizeConfusables("rn\u043Em0"))
        assertEquals("alpha", TextNormalizer.normalizeConfusables("\u03B1lpha"))
    }

    @Test
    fun `containsMixedScripts detects Latin mixed with Cyrillic or Greek`() {
        assertTrue(TextNormalizer.containsMixedScripts("vn\u0435id.gov.vn"))
        assertTrue(TextNormalizer.containsMixedScripts("m\u03BFmo.vn"))
        assertFalse(TextNormalizer.containsMixedScripts("vneid.gov.vn"))
        assertFalse(TextNormalizer.containsMixedScripts("12345.67890"))
    }

    @Test
    fun `levenshteinDistance handles identical and empty strings`() {
        assertEquals(0, TextNormalizer.levenshteinDistance("vneid", "vneid"))
        assertEquals(5, TextNormalizer.levenshteinDistance("", "vneid"))
        assertEquals(4, TextNormalizer.levenshteinDistance("evn", "evnhcmc"))
    }

    @Test
    fun `levenshteinDistance computes edit distance for typosquatting`() {
        assertEquals(2, TextNormalizer.levenshteinDistance("vneid", "vnied"))
        assertEquals(1, TextNormalizer.levenshteinDistance("vneid", "vne1d"))
        assertEquals(2, TextNormalizer.levenshteinDistance("vietcombank", "vietc0nbank"))
    }
}
