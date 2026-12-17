package eu.kanade.tachiyomi.ui.security

import eu.kanade.tachiyomi.core.security.SecurityPreferences
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * In-app PIN for devices without a system lock, which is most televisions.
 * Only a salted hash of the PIN is stored.
 */
class PinLock(private val preferences: SecurityPreferences) {

    val isSet: Boolean
        get() = preferences.pinLock().get().isNotEmpty()

    fun set(pin: String) {
        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        val encoder = Base64.getEncoder()
        preferences.pinLock().set("${encoder.encodeToString(salt)}:${encoder.encodeToString(hash(pin, salt))}")
    }

    fun verify(pin: String): Boolean {
        val parts = preferences.pinLock().get().split(':')
        if (parts.size != 2) return false
        val decoder = Base64.getDecoder()
        return MessageDigest.isEqual(decoder.decode(parts[1]), hash(pin, decoder.decode(parts[0])))
    }

    fun clear() {
        preferences.pinLock().delete()
    }

    private fun hash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, HASH_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    companion object {
        const val MIN_LENGTH = 4
        const val MAX_LENGTH = 8
        private const val SALT_BYTES = 16
        private const val ITERATIONS = 20_000
        private const val HASH_BITS = 256
    }
}
