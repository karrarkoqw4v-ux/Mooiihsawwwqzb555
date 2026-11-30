package com.gramly.app.data

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object Security {
    private const val ITERATIONS = 60000

    fun newSalt(): String {
        val b = ByteArray(16)
        SecureRandom().nextBytes(b)
        return Base64.encodeToString(b, Base64.NO_WRAP)
    }

    fun hash(password: String, salt: String): String {
        val spec = PBEKeySpec(password.toCharArray(), Base64.decode(salt, Base64.NO_WRAP), ITERATIONS, 256)
        val f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return Base64.encodeToString(f.generateSecret(spec).encoded, Base64.NO_WRAP)
    }

    fun verify(password: String, salt: String, expected: String): Boolean {
        if (expected == "!") return false
        val h = hash(password, salt)
        if (h.length != expected.length) return false
        var r = 0
        for (i in h.indices) r = r or (h[i].code xor expected[i].code)
        return r == 0
    }
}
