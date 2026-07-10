package id.djawa.hrdtools.security

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityHasher {
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH = 256

    fun newSalt(): String {
        val bytes = ByteArray(24)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hashPin(pin: String, saltBase64: String): String {
        val salt = Base64.getDecoder().decode(saltBase64)
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        return try {
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            Base64.getEncoder().encodeToString(bytes)
        } finally {
            spec.clearPassword()
        }
    }

    fun verify(pin: String, saltBase64: String, expectedHash: String): Boolean {
        val actual = hashPin(pin, saltBase64)
        if (actual.length != expectedHash.length) return false
        var diff = 0
        for (index in actual.indices) diff = diff or (actual[index].code xor expectedHash[index].code)
        return diff == 0
    }

    fun validatePin(pin: String): String? = when {
        pin.length !in 6..12 -> "PIN harus terdiri dari 6–12 angka."
        pin.any { !it.isDigit() } -> "PIN hanya boleh berisi angka."
        pin.toSet().size == 1 -> "Gunakan PIN yang tidak mudah ditebak."
        else -> null
    }
}
