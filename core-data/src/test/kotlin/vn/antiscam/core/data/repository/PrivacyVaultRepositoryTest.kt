package vn.antiscam.core.data.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.antiscam.core.data.local.dao.AlertHistoryDao
import vn.antiscam.core.data.local.dao.CustomRuleDao
import vn.antiscam.core.data.local.dao.FamilyGuardianDao
import vn.antiscam.core.data.local.dao.TrustedAppDao
import vn.antiscam.core.data.local.entity.CustomRuleEntity
import vn.antiscam.core.data.preferences.SecurityPreferencesDataStore

class PrivacyVaultRepositoryTest {

    private val alertHistoryDao = mockk<AlertHistoryDao>(relaxed = true)
    private val trustedAppDao = mockk<TrustedAppDao>(relaxed = true)
    private val customRuleDao = mockk<CustomRuleDao>(relaxed = true)
    private val familyGuardianDao = mockk<FamilyGuardianDao>(relaxed = true)
    private val preferencesDataStore = mockk<SecurityPreferencesDataStore>(relaxed = true)

    private val repository = PrivacyVaultRepository(
        alertHistoryDao = alertHistoryDao,
        trustedAppDao = trustedAppDao,
        customRuleDao = customRuleDao,
        preferencesDataStore = preferencesDataStore,
        familyGuardianDao = familyGuardianDao
    )

    @Test
    fun `wipeAllData clears all Room DAOs and DataStore preferences`() = runTest {
        repository.wipeAllData()

        coVerify(exactly = 1) { alertHistoryDao.deleteAll() }
        coVerify(exactly = 1) { trustedAppDao.deleteAll() }
        coVerify(exactly = 1) { customRuleDao.deleteAll() }
        coVerify(exactly = 1) { familyGuardianDao.deleteAll() }
        coVerify(exactly = 1) { preferencesDataStore.clearAll() }
    }

    @Test
    fun `addCustomRule normalizes URLs and rejects blank input`() = runTest {
        val insertedSlot = slot<CustomRuleEntity>()
        coEvery { customRuleDao.insert(capture(insertedSlot)) } returns 1L

        val rejected = repository.addCustomRule(PrivacyVaultRepository.TYPE_BLACKLIST, "   ")
        assertFalse(rejected)
        coVerify(exactly = 0) { customRuleDao.insert(any()) }

        val accepted = repository.addCustomRule(
            PrivacyVaultRepository.TYPE_BLACKLIST,
            "  HTTPS://Scam-Site.TOP/  "
        )
        assertTrue(accepted)
        assertEquals(PrivacyVaultRepository.TYPE_BLACKLIST, insertedSlot.captured.ruleType)
        assertEquals("scam-site.top", insertedSlot.captured.value)
    }
}
