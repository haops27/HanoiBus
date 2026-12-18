package com.hanoibus.app

import com.hanoibus.app.util.PasswordHasher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test
    fun hashAndVerify_behavesCorrectly() {
        val hash1 = PasswordHasher.hash("secret123")
        val hash2 = PasswordHasher.hash("secret123")

        assertNotEquals(hash1, hash2)
        assertTrue(PasswordHasher.verify("secret123", hash1))
        assertTrue(PasswordHasher.verify("secret123", hash2))
        assertFalse(PasswordHasher.verify("wrongpass", hash1))
        assertFalse(PasswordHasher.verify("secret123", "malformed"))
    }
}
