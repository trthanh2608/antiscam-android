package vn.antiscam.core.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Hashes and verifies the 4-digit caregiver PIN using salted PBKDF2WithHmacSHA256.
 * Plaintext PINs are never persisted.
 */
object PinHasher {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class SaltedHash(
        val hashBase64: String,
        val saltBase64: String
    )

    fun hashPin(pin: String): SaltedHash {
        require(pin.length == 4 && pin.all { it.isDigit() }) {
            "PIN must be exactly 4 digits"
        }
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val derived = deriveKey(pin, salt)
        return SaltedHash(
            hashBase64 = Base64.getEncoder().encodeToString(derived),
            saltBase64 = Base64.getEncoder().encodeToString(salt)
        )
    }

    fun verifyPin(pin: String, expectedHashBase64: String, saltBase64: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) return false
        val salt = runCatching {
            Base64.getDecoder().decode(saltBase64)
        }.getOrNull() ?: return false
        val expectedHash = runCatching {
            Base64.getDecoder().decode(expectedHashBase64)
        }.getOrNull() ?: return false
        val actualHash = deriveKey(pin, salt)
        return MessageDigest.isEqual(actualHash, expectedHash)
    }

    private fun deriveKey(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
