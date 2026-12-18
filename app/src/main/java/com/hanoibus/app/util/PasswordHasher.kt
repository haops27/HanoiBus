package com.hanoibus.app.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object PasswordHasher {
    private val random = SecureRandom()

    fun hash(password: String): String {
        val salt = ByteArray(16)
        random.nextBytes(salt)
        val saltEncoded = Base64.getEncoder().encodeToString(salt)
        val digest = sha256(salt + password.toByteArray(Charsets.UTF_8))
        return "$saltEncoded:$digest"
    }

    fun verify(password: String, storedHash: String): Boolean {
        val parts = storedHash.split(":", limit = 2)
        if (parts.size != 2) return false
        val salt = runCatching { Base64.getDecoder().decode(parts[0]) }.getOrNull() ?: return false
        val expected = sha256(salt + password.toByteArray(Charsets.UTF_8))
        return expected == parts[1]
    }

    private fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
