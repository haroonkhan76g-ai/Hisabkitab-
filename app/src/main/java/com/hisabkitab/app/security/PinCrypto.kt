package com.hisabkitab.app.security

import android.util.Base64
import com.hisabkitab.app.models.PinVerifierRecord
import com.hisabkitab.app.models.SecurityConstants
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import java.util.Arrays
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinCrypto {

    private val secureRandom = SecureRandom()

    fun isValidPinFormat(pin: CharArray, expectedLength: Int? = null): Boolean {
        if (pin.size !in SecurityConstants.MIN_PIN_LENGTH..SecurityConstants.MAX_PIN_LENGTH) {
            return false
        }
        if (expectedLength != null && pin.size != expectedLength) {
            return false
        }
        for (ch in pin) {
            if (ch !in '0'..'9') return false
        }
        return true
    }

    fun isValidPinFormat(pin: String, expectedLength: Int? = null): Boolean {
        if (pin.length !in SecurityConstants.MIN_PIN_LENGTH..SecurityConstants.MAX_PIN_LENGTH) {
            return false
        }
        if (expectedLength != null && pin.length != expectedLength) {
            return false
        }
        return pin.all { it in '0'..'9' }
    }

    fun createVerifier(
        pin: CharArray,
        createdAtMillis: Long = System.currentTimeMillis(),
        iterations: Int = SecurityConstants.PBKDF2_ITERATIONS
    ): PinVerifierRecord {
        require(isValidPinFormat(pin)) {
            "PIN must be ${SecurityConstants.MIN_PIN_LENGTH} to ${SecurityConstants.MAX_PIN_LENGTH} numeric digits."
        }
        val salt = ByteArray(SecurityConstants.SALT_BYTES)
        secureRandom.nextBytes(salt)

        val (algorithm, derived) = deriveKeyWithBestAlgorithm(
            pin = pin,
            salt = salt,
            iterations = iterations,
            keyBits = SecurityConstants.PBKDF2_KEY_BITS
        )
        return try {
            PinVerifierRecord(
                algorithm = algorithm,
                iterations = iterations,
                saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
                verifierBase64 = Base64.encodeToString(derived, Base64.NO_WRAP),
                pinLength = pin.size,
                updatedAtMillis = createdAtMillis
            )
        } finally {
            Arrays.fill(derived, 0.toByte())
            Arrays.fill(salt, 0.toByte())
        }
    }

    fun verifyPin(pin: CharArray, record: PinVerifierRecord): Boolean {
        if (!isValidPinFormat(pin, expectedLength = record.pinLength)) {
            return false
        }
        val salt = runCatching { Base64.decode(record.saltBase64, Base64.NO_WRAP) }.getOrNull()
            ?: return false
        val expected = runCatching { Base64.decode(record.verifierBase64, Base64.NO_WRAP) }.getOrNull()
            ?: return false
        if (salt.isEmpty() || expected.isEmpty()) return false

        val derived = deriveKey(
            algorithm = record.algorithm,
            pin = pin,
            salt = salt,
            iterations = record.iterations,
            keyBits = expected.size * 8
        )
        return try {
            MessageDigest.isEqual(expected, derived)
        } finally {
            Arrays.fill(derived, 0.toByte())
            Arrays.fill(expected, 0.toByte())
            Arrays.fill(salt, 0.toByte())
        }
    }

    private fun deriveKeyWithBestAlgorithm(
        pin: CharArray,
        salt: ByteArray,
        iterations: Int,
        keyBits: Int
    ): Pair<String, ByteArray> {
        return try {
            SecurityConstants.PBKDF2_ALGORITHM_SHA256 to deriveKey(
                algorithm = SecurityConstants.PBKDF2_ALGORITHM_SHA256,
                pin = pin,
                salt = salt,
                iterations = iterations,
                keyBits = keyBits
            )
        } catch (_: NoSuchAlgorithmException) {
            // API 24-25 fallback when PBKDF2WithHmacSHA256 is unavailable in older Android KeyStore/Conscrypt
            SecurityConstants.PBKDF2_ALGORITHM_SHA1_FALLBACK to deriveKey(
                algorithm = SecurityConstants.PBKDF2_ALGORITHM_SHA1_FALLBACK,
                pin = pin,
                salt = salt,
                iterations = iterations,
                keyBits = keyBits
            )
        }
    }

    private fun deriveKey(
        algorithm: String,
        pin: CharArray,
        salt: ByteArray,
        iterations: Int,
        keyBits: Int
    ): ByteArray {
        val factory = SecretKeyFactory.getInstance(algorithm)
        val spec = PBEKeySpec(pin, salt, iterations, keyBits)
        return try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
