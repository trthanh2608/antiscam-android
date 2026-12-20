package vn.antiscam.android.privacy

import org.junit.Assert.assertTrue
import org.junit.Test

class OemAutoStartGuideTest {

    @Test
    fun `provides auto-start guides for major Vietnamese OEMs`() {
        val ids = OemAutoStartGuide.GUIDES.map { it.id }.toSet()

        assertTrue(ids.containsAll(setOf("samsung", "xiaomi", "oppo", "vivo", "generic")))
        OemAutoStartGuide.GUIDES.forEach { guide ->
            assertTrue(
                "Guide ${guide.id} must have at least 2 clear steps",
                guide.steps.size >= 2
            )
        }
    }
}
