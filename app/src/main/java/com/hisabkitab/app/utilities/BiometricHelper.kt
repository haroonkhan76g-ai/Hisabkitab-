package com.hisabkitab.app.utilities

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.hisabkitab.app.models.BiometricAuthOutcome
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

enum class BiometricCapabilityStatus {
    AVAILABLE,
    NOT_ENROLLED,
    NO_HARDWARE,
    UNAVAILABLE
}

sealed interface BiometricCryptoPrepResult {
    data class Ready(val cryptoObject: BiometricPrompt.CryptoObject) : BiometricCryptoPrepResult
    data object StrongCryptoNotSupported : BiometricCryptoPrepResult
    data object EnrollmentInvalidated : BiometricCryptoPrepResult
}

interface BiometricCapabilityChecker {
    fun checkCapability(): BiometricCapabilityStatus
    fun supportsStrongBiometric(): Boolean = false
    fun prepareBiometricCryptoObject(createIfMissing: Boolean = false): BiometricCryptoPrepResult =
        BiometricCryptoPrepResult.StrongCryptoNotSupported
    fun clearBiometricKey() {}
}

class BiometricHelper(private val context: Context) : BiometricCapabilityChecker {

    override fun checkCapability(): BiometricCapabilityStatus {
        val manager = BiometricManager.from(context)
        val strongOrWeak =
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK

        return when (manager.canAuthenticate(strongOrWeak)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricCapabilityStatus.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricCapabilityStatus.NOT_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricCapabilityStatus.NO_HARDWARE
            else -> BiometricCapabilityStatus.UNAVAILABLE
        }
    }

    override fun supportsStrongBiometric(): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    override fun prepareBiometricCryptoObject(createIfMissing: Boolean): BiometricCryptoPrepResult {
        if (!supportsStrongBiometric()) {
            return BiometricCryptoPrepResult.StrongCryptoNotSupported
        }
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            var key = keyStore.getKey(BIOMETRIC_KEY_ALIAS, null) as? SecretKey
            if (key == null) {
                if (!createIfMissing) {
                    return BiometricCryptoPrepResult.StrongCryptoNotSupported
                }
                key = generateBiometricBoundKey()
            }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            BiometricCryptoPrepResult.Ready(BiometricPrompt.CryptoObject(cipher))
        } catch (_: KeyPermanentlyInvalidatedException) {
            clearBiometricKey()
            BiometricCryptoPrepResult.EnrollmentInvalidated
        } catch (_: Exception) {
            // Some OEMs/Keystore implementations don't support auth-bound Cipher even with BIOMETRIC_STRONG
            BiometricCryptoPrepResult.StrongCryptoNotSupported
        }
    }

    override fun clearBiometricKey() {
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(BIOMETRIC_KEY_ALIAS)) {
                keyStore.deleteEntry(BIOMETRIC_KEY_ALIAS)
            }
        }
    }

    private fun generateBiometricBoundKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            BIOMETRIC_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun buildPromptInfo(
        title: String = "Unlock HisabKitab",
        subtitle: String = "Verify your fingerprint or use your PIN",
        negativeButtonText: String = "Use PIN",
        useStrongOnly: Boolean = false
    ): BiometricPrompt.PromptInfo {
        val authenticators = if (useStrongOnly) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        } else {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        }

        return BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setConfirmationRequired(false)
            .setAllowedAuthenticators(authenticators)
            .build()
    }

    fun createBiometricPrompt(
        activity: FragmentActivity,
        onOutcome: (BiometricAuthOutcome) -> Unit
    ): BiometricPrompt {
        val executor = ContextCompat.getMainExecutor(activity)
        return BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onOutcome(BiometricAuthOutcome.Success)
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onOutcome(BiometricAuthOutcome.FailedAttempt)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    val message = errString.toString().ifBlank { "Biometric authentication unavailable." }
                    val outcome = when (errorCode) {
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_CANCELED -> BiometricAuthOutcome.Cancelled

                        BiometricPrompt.ERROR_LOCKOUT ->
                            BiometricAuthOutcome.Lockout(permanent = false, message = message)

                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT ->
                            BiometricAuthOutcome.Lockout(permanent = true, message = message)

                        BiometricPrompt.ERROR_NO_BIOMETRICS,
                        BiometricPrompt.ERROR_HW_NOT_PRESENT,
                        BiometricPrompt.ERROR_HW_UNAVAILABLE,
                        BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL ->
                            BiometricAuthOutcome.HardwareOrEnrollmentChanged(message)

                        else -> BiometricAuthOutcome.Error(message)
                    }
                    onOutcome(outcome)
                }
            }
        )
    }

    // Legacy compatibility helper for callers expecting simple callbacks
    fun createBiometricPrompt(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ): BiometricPrompt = createBiometricPrompt(activity) { outcome ->
        when (outcome) {
            BiometricAuthOutcome.Success -> onSuccess()
            BiometricAuthOutcome.Cancelled -> Unit
            BiometricAuthOutcome.FailedAttempt -> onError("Fingerprint not recognized.")
            is BiometricAuthOutcome.Lockout -> onError(outcome.message)
            is BiometricAuthOutcome.HardwareOrEnrollmentChanged -> onError(outcome.message)
            is BiometricAuthOutcome.Error -> onError(outcome.message)
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val BIOMETRIC_KEY_ALIAS = "hisabkitab_biometric_auth_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
