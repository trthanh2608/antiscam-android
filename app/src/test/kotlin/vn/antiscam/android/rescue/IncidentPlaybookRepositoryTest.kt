package vn.antiscam.android.rescue

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IncidentPlaybookRepositoryTest {

    @Test
    fun `provides all 4 required incident scenarios with actionable steps`() {
        val ids = IncidentPlaybookRepository.PLAYBOOKS.map { it.id }.toSet()

        assertEquals(IncidentScenarioId.entries.toSet(), ids)
        IncidentPlaybookRepository.PLAYBOOKS.forEach { playbook ->
            assertTrue(
                "Playbook ${playbook.id} should have at least 3 steps",
                playbook.steps.size >= 3
            )
        }
    }

    @Test
    fun `includes police emergency 113 and at least 10 bank hotlines with numeric numbers`() {
        val authorityNumbers = IncidentPlaybookRepository.AUTHORITY_HOTLINES
            .map { it.phoneNumber }
            .toSet()
        assertTrue(authorityNumbers.contains("113"))
        assertTrue(authorityNumbers.contains("156"))

        val bankHotlines = IncidentPlaybookRepository.BANK_HOTLINES
        assertTrue(
            "Expected >= 10 bank hotlines, got ${bankHotlines.size}",
            bankHotlines.size >= 10
        )
        bankHotlines.forEach { hotline ->
            assertTrue(hotline.phoneNumber.all { it.isDigit() } && hotline.phoneNumber.length >= 8)
        }
    }
}
