package com.hisabkitab.app.models

object SecurityConstants {
    const val MIN_PIN_LENGTH = 4
    const val MAX_PIN_LENGTH = 8
    val SUPPORTED_PIN_LENGTHS = listOf(4, 5, 6, 7, 8)
    const val FREE_ATTEMPTS_BEFORE_LOCKOUT = 4
    const val MAX_LOCKOUT_MILLIS = 24L * 60L * 60L * 1000L // 24 hours
    const val PBKDF2_ALGORITHM_SHA256 = "PBKDF2WithHmacSHA256"
    const val PBKDF2_ALGORITHM_SHA1_FALLBACK = "PBKDF2WithHmacSHA1"
    const val PBKDF2_ITERATIONS = 120_000
    const val PBKDF2_KEY_BITS = 256
    const val SALT_BYTES = 16
}

enum class AutoLockTimeout(val key: String, val durationMillis: Long) {
    IMMEDIATE("immediate", 0L),
    THIRTY_SECONDS("30s", 30_000L),
    ONE_MINUTE("1m", 60_000L),
    FIVE_MINUTES("5m", 300_000L),
    FIFTEEN_MINUTES("15m", 900_000L);

    companion object {
        fun fromKey(raw: String?): AutoLockTimeout =
            entries.firstOrNull { it.key == raw } ?: IMMEDIATE
    }
}

data class PinVerifierRecord(
    val algorithm: String,
    val iterations: Int,
    val saltBase64: String,
    val verifierBase64: String,
    val pinLength: Int,
    val updatedAtMillis: Long
)

data class LockoutRecord(
    val failedAttempts: Int = 0,
    val lockoutDurationMillis: Long = 0L,
    val lockoutStartedWallMillis: Long = 0L,
    val lockoutEndsWallMillis: Long = 0L,
    val lockoutStartedElapsedMillis: Long = 0L,
    val lockoutEndsElapsedMillis: Long = 0L,
    val lockoutBootCount: Int = 0
) {
    val hasActivePolicy: Boolean
        get() = lockoutDurationMillis > 0L &&
            (lockoutEndsElapsedMillis > lockoutStartedElapsedMillis ||
                lockoutEndsWallMillis > lockoutStartedWallMillis)
}

data class SecurityVaultState(
    val appLockEnabled: Boolean = false,
    val fingerprintEnabled: Boolean = false,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val pinVerifier: PinVerifierRecord? = null,
    val lockout: LockoutRecord = LockoutRecord(),
    val biometricInvalidatedNotice: Boolean = false
) {
    val isPinConfigured: Boolean
        get() = pinVerifier != null

    val configuredPinLength: Int?
        get() = pinVerifier?.pinLength
}

sealed interface PinVerificationResult {
    data object Success : PinVerificationResult
    data class InvalidPin(
        val failedAttempts: Int,
        val attemptsRemainingBeforeLockout: Int
    ) : PinVerificationResult

    data class LockedOut(
        val remainingMillis: Long,
        val failedAttempts: Int
    ) : PinVerificationResult

    data object NotConfigured : PinVerificationResult
}

sealed interface PinSetupResult {
    data class Success(val pinLength: Int) : PinSetupResult
    data class ValidationError(val message: String) : PinSetupResult
    data object MismatchError : PinSetupResult
}

sealed interface PinChangeResult {
    data class Success(val pinLength: Int) : PinChangeResult
    data class CurrentPinFailed(val verificationResult: PinVerificationResult) : PinChangeResult
    data class ValidationError(val message: String) : PinChangeResult
    data object MismatchError : PinChangeResult
}

sealed interface DisableLockResult {
    data object Success : DisableLockResult
    data class CurrentPinFailed(val verificationResult: PinVerificationResult) : DisableLockResult
}

sealed interface FingerprintToggleResult {
    data object Enabled : FingerprintToggleResult
    data object Disabled : FingerprintToggleResult
    data object RequiresPinFirst : FingerprintToggleResult
    data class BiometricUnavailable(val status: com.hisabkitab.app.utilities.BiometricCapabilityStatus) :
        FingerprintToggleResult
}

sealed interface BiometricAuthOutcome {
    data object Success : BiometricAuthOutcome
    data object FailedAttempt : BiometricAuthOutcome
    data object Cancelled : BiometricAuthOutcome
    data class Lockout(val permanent: Boolean, val message: String) : BiometricAuthOutcome
    data class HardwareOrEnrollmentChanged(val message: String) : BiometricAuthOutcome
    data class Error(val message: String) : BiometricAuthOutcome
}
