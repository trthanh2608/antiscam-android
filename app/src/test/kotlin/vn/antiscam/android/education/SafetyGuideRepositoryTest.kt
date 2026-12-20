package vn.antiscam.android.education

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafetyGuideRepositoryTest {

    private val forbiddenJargon = listOf(
        "phishing",
        "trojan",
        "malware",
        "punycode",
        "homograph",
        "sideload"
    )

    @Test
    fun `contains 9 unique guide cards covering all 6 categories with 3 bullets each`() {
        val guides = SafetyGuideRepository.getAllGuides()

        assertEquals(9, guides.size)
        assertEquals(9, guides.map { it.id }.toSet().size)
        assertEquals(EducationCategory.entries.toSet(), guides.map { it.category }.toSet())

        for (card in guides) {
            assertTrue("${card.id} title blank", card.title.isNotBlank())
            assertTrue("${card.id} warningSign blank", card.warningSign.isNotBlank())
            assertTrue("${card.id} rememberRule blank", card.rememberRule.isNotBlank())
            assertEquals("${card.id} must have 3 bullets", 3, card.tips.size)
        }
    }

    @Test
    fun `uses plain Vietnamese without IT jargon`() {
        for (card in SafetyGuideRepository.getAllGuides()) {
            val combined = buildString {
                append(card.title).append(' ')
                append(card.warningSign).append(' ')
                append(card.tips.joinToString(" ")).append(' ')
                append(card.rememberRule)
            }.lowercase()

            for (term in forbiddenJargon) {
                assertFalse("${card.id} contains jargon '$term'", combined.contains(term))
            }
        }
    }

    @Test
    fun `filters by category and builds Vietnamese speech text`() {
        val all = SafetyGuideRepository.getByCategory(null)
        assertEquals(9, all.size)

        val banking = SafetyGuideRepository.getByCategory(EducationCategory.BANKING_OTP)
        assertEquals(2, banking.size)
        assertTrue(banking.all { it.category == EducationCategory.BANKING_OTP })

        val speech = SafetyGuideRepository.buildGuideSpeech(banking.first())
        assertTrue(speech.contains(banking.first().title))
        assertTrue(speech.contains(banking.first().rememberRule))
    }
}
