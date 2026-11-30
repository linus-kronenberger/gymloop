package com.example.gymloop.infrastructure.auth

import com.example.gymloop.domain.auth.PasswordHash
import com.example.gymloop.domain.auth.PasswordHasher
import com.example.gymloop.domain.auth.RawPassword
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class Pbkdf2PasswordHasher(
    private val iterations: Int = DEFAULT_ITERATIONS,
) : PasswordHasher {

    private val secureRandom = SecureRandom()

    override fun hash(password: RawPassword): PasswordHash {
        val salt = ByteArray(SALT_LENGTH_BYTES).also(secureRandom::nextBytes)
        val derived = deriveKey(password.value, salt, iterations)
        val encoder = Base64.getEncoder()
        return PasswordHash("$PREFIX$$iterations$${encoder.encodeToString(salt)}$${encoder.encodeToString(derived)}")
    }

    override fun verify(password: RawPassword, hash: PasswordHash): Boolean {
        val parts = hash.value.split("$")
        if (parts.size != 4 || parts[0] != PREFIX) return false
        val parsedIterations = parts[1].toIntOrNull() ?: return false
        val decoder = Base64.getDecoder()
        val salt = runCatching { decoder.decode(parts[2]) }.getOrNull() ?: return false
        val expected = runCatching { decoder.decode(parts[3]) }.getOrNull() ?: return false
        val actual = deriveKey(password.value, salt, parsedIterations)
        return MessageDigest.isEqual(actual, expected)
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    companion object {
        private const val PREFIX = "pbkdf2"
        private const val ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val DEFAULT_ITERATIONS = 120_000
        private const val SALT_LENGTH_BYTES = 16
        private const val KEY_LENGTH_BITS = 256
    }
}
