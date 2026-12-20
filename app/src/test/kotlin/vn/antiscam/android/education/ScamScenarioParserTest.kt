package vn.antiscam.android.education

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScamScenarioParserTest {

    private fun loadAssetJson(): String {
        val candidates = listOf(
            File("src/main/assets/scam_education_scenarios.json"),
            File("app/src/main/assets/scam_education_scenarios.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate scam_education_scenarios.json")
        return file.readText(Charsets.UTF_8)
    }

    @Test
    fun `parses 20 unique Vietnamese scenarios covering all 6 categories`() {
        val scenarios = ScamScenarioParser.parseList(loadAssetJson())

        assertEquals(20, scenarios.size)
        val expectedIds = (1..20).map { "EDU-${it.toString().padStart(2, '0')}" }.toSet()
        assertEquals(expectedIds, scenarios.map { it.id }.toSet())

        val scamCount = scenarios.count { it.isScam }
        val safeCount = scenarios.count { !it.isScam }
        assertTrue("Expected >= 12 scam scenarios, got $scamCount", scamCount >= 12)
        assertTrue("Expected >= 5 legitimate scenarios, got $safeCount", safeCount >= 5)

        val categories = scenarios.map { it.category }.toSet()
        assertEquals(EducationCategory.entries.toSet(), categories)

        val channels = scenarios.map { it.channel }.toSet()
        assertTrue(channels.contains("SMS"))
        assertTrue(channels.contains("Zalo"))
    }

    @Test
    fun `every scenario has exact highlight substrings, 2-3 clues, and safe action`() {
        val scenarios = ScamScenarioParser.parseList(loadAssetJson())

        for (scenario in scenarios) {
            assertTrue("${scenario.id} sender blank", scenario.senderName.isNotBlank())
            assertTrue("${scenario.id} message blank", scenario.messageText.isNotBlank())
            assertTrue("${scenario.id} title blank", scenario.explanationTitle.isNotBlank())
            assertTrue("${scenario.id} safeAction blank", scenario.safeAction.isNotBlank())
            assertTrue(
                "${scenario.id} clueBullets size=${scenario.clueBullets.size}",
                scenario.clueBullets.size in 2..3
            )
            assertTrue(
                "${scenario.id} needs at least 1 highlight",
                scenario.suspiciousHighlights.isNotEmpty()
            )
            for (highlight in scenario.suspiciousHighlights) {
                assertTrue(
                    "${scenario.id} highlight '$highlight' not found in messageText",
                    scenario.messageText.contains(highlight)
                )
            }
        }
    }
}
