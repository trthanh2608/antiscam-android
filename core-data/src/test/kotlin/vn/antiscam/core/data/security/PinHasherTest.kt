package vn.antiscam.core.data.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {

    @Test
    fun `hashPin produces unique salted hashes for same PIN`() {
        val first = PinHasher.hashPin("1357")
        val second = PinHasher.hashPin("1357")

        assertNotEquals(first.saltBase64, second.saltBase64)
        assertNotEquals(first.hashBase64, second.hashBase64)
    }

    @Test
    fun `verifyPin returns true only for matching 4-digit PIN`() {
        val hashed = PinHasher.hashPin("2468")

        assertTrue(PinHasher.verifyPin("2468", hashed.hashBase64, hashed.saltBase64))
        assertFalse(PinHasher.verifyPin("0000", hashed.hashBase64, hashed.saltBase64))
        assertFalse(PinHasher.verifyPin("246", hashed.hashBase64, hashed.saltBase64))
    }
}
