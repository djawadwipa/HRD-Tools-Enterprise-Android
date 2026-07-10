package id.djawa.hrdtools.security

import org.junit.Assert.*
import org.junit.Test

class SecurityHasherTest {
    @Test fun hashAndVerifyPin() {
        val salt = SecurityHasher.newSalt()
        val hash = SecurityHasher.hashPin("739201", salt)
        assertTrue(SecurityHasher.verify("739201", salt, hash))
        assertFalse(SecurityHasher.verify("739202", salt, hash))
    }

    @Test fun weakRepeatedPinIsRejected() {
        assertNotNull(SecurityHasher.validatePin("111111"))
        assertNull(SecurityHasher.validatePin("739201"))
    }
}
