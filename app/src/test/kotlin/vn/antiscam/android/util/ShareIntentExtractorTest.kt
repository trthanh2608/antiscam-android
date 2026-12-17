package vn.antiscam.android.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShareIntentExtractorTest {

    @Test
    fun `extracts and trims valid ACTION_SEND text`() {
        val extracted = ShareIntentExtractor.extractSharedText(
            action = "android.intent.action.SEND",
            mimeType = "text/plain",
            extraText = "  Kiem tra link https://vneid-gov.vn  "
        )

        assertEquals("Kiem tra link https://vneid-gov.vn", extracted)
    }

    @Test
    fun `ignores unsupported action, mime type, or blank text`() {
        assertNull(
            ShareIntentExtractor.extractSharedText(
                action = "android.intent.action.VIEW",
                mimeType = "text/plain",
                extraText = "hello"
            )
        )
        assertNull(
            ShareIntentExtractor.extractSharedText(
                action = "android.intent.action.SEND",
                mimeType = "image/png",
                extraText = "hello"
            )
        )
        assertNull(
            ShareIntentExtractor.extractSharedText(
                action = "android.intent.action.SEND",
                mimeType = "text/plain",
                extraText = "   "
            )
        )
    }

    @Test
    fun `clamps oversized shared text to 4000 characters`() {
        val oversized = "a".repeat(5_500)
        val extracted = ShareIntentExtractor.extractSharedText(
            action = "android.intent.action.SEND",
            mimeType = "text/plain",
            extraText = oversized
        )

        assertEquals(4_000, extracted?.length)
    }
}
