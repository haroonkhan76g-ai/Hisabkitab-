package com.hisabkitab.app.repositories

import com.hisabkitab.app.models.AutoLockTimeout
import com.hisabkitab.app.models.DisableLockResult
import com.hisabkitab.app.models.FingerprintToggleResult
import com.hisabkitab.app.models.LockoutRecord
import com.hisabkitab.app.models.PinChangeResult
import com.hisabkitab.app.models.PinSetupResult
import com.hisabkitab.app.models.PinVerificationResult
import com.hisabkitab.app.models.SecurityConstants
import com.hisabkitab.app.models.SecurityVaultState
import com.hisabkitab.app.security.LockoutPolicy
import com.hisabkitab.app.security.PinCrypto
import com.hisabkitab.app.security.SecurityClock
import com.hisabkitab.app.security.SecurityCredentialStore
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.BiometricCryptoPrepResult
import com.hisabkitab.app.utilities.NoOpSecurityNotificationDispatcher
import com.hisabkitab.app.utilities.SecurityNotificationDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Arrays

data class SecurityState(
    val appLockEnabled: Boolean = false,
    val isPinConfigured: Boolean = false,
    val pinLength: Int = 4,
    val fingerprintEnabled: Boolean = false,
    val biometricCapability: BiometricCapabilityStatus = BiometricCapabilityStatus.UNAVAILABLE,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val isLocked: Boolean = false,
    val failedAttempts: Int = 0,
    val lockoutRemainingMillis: Long = 0L,
    val biometricInvalidatedNotice: Boolean = false
) {
    val isLockedOut: Boolean
        get() = lockoutRemainingMillis > 0L

    val attemptsRemainingBeforeNextLockout: Int
        get() = if (failedAttempts < SecurityConstants.FREE_ATTEMPTS_BEFORE_LOCKOUT) {
            SecurityConstants.FREE_ATTEMPTS_BEFORE_LOCKOUT + 1 - failedAttempts
        } else {
            1
        }
}

class SecurityRepository(
    private val credentialStore: SecurityCredentialStore,
    private val biometricChecker: BiometricCapabilityChecker,
    private val clock: SecurityClock,
    private val settingsRepository: SettingsRepository? = null,
    private val securityNotificationDispatcher: SecurityNotificationDispatcher = NoOpSecurityNotificationDispatcher
) {
    private val mutex = Mutex()
    private var backgroundedElapsedMillis: Long? = null
    private var backgroundedWallMillis: Long? = null
    private var backgroundedBootCount: Int? = null
    private var unlockedThisSession: Boolean = false

    private var vaultState: SecurityVaultState = loadAndNormalizeVault()

    private val _securityState = MutableStateFlow(buildPublicState(vaultState))
    val securityState: StateFlow<SecurityState> = _securityState.asStateFlow()

    private fun loadAndNormalizeVault(): SecurityVaultState {
        val loaded = credentialStore.readState()
        val normalizedLockout = LockoutPolicy.normalizeAfterBootIfNeeded(loaded.lockout, clock)
        val normalized = if (normalizedLockout != loaded.lockout) {
            loaded.copy(lockout = normalizedLockout).also { credentialStore.writeState(it) }
        } else {
            loaded
        }
        unlockedThisSession = !normalized.appLockEnabled
        return normalized
    }

    private fun buildPublicState(vault: SecurityVaultState): SecurityState {
        val remainingLockout = LockoutPolicy.computeRemainingMillis(vault.lockout, clock)
        val shouldLock = vault.appLockEnabled && (!unlockedThisSession || remainingLockout > 0L)
        return SecurityState(
            appLockEnabled = vault.appLockEnabled,
            isPinConfigured = vault.isPinConfigured,
            pinLength = vault.pinVerifier?.pinLength ?: SecurityConstants.MIN_PIN_LENGTH,
            fingerprintEnabled = vault.fingerprintEnabled && vault.appLockEnabled,
            biometricCapability = biometricChecker.checkCapability(),
            autoLockTimeout = vault.autoLockTimeout,
            isLocked = shouldLock,
            failedAttempts = vault.lockout.failedAttempts,
            lockoutRemainingMillis = remainingLockout,
            biometricInvalidatedNotice = vault.biometricInvalidatedNotice
        )
    }

    private suspend fun persistAndEmit(updated: SecurityVaultState) {
        vaultState = updated
        credentialStore.writeState(updated)
        settingsRepository?.setBiometricLockEnabled(updated.appLockEnabled && updated.fingerprintEnabled)
        _securityState.value = buildPublicState(updated)
    }

    suspend fun refreshState() {
        mutex.withLock {
            val normalizedLockout = LockoutPolicy.normalizeAfterBootIfNeeded(vaultState.lockout, clock)
            if (normalizedLockout != vaultState.lockout) {
                val updated = vaultState.copy(lockout = normalizedLockout)
                vaultState = updated
                credentialStore.writeState(updated)
            }
            val invalidated = checkBiometricEnrollmentIntegrityLocked()
            _securityState.value = buildPublicState(invalidated)
        }
    }

    suspend fun setupPin(pin: CharArray, confirmPin: CharArray): PinSetupResult {
        val pinCopy = pin.copyOf()
        val confirmCopy = confirmPin.copyOf()
        return try {
            mutex.withLock {
                if (!PinCrypto.isValidPinFormat(pinCopy)) {
                    return@withLock PinSetupResult.ValidationError(
                        "PIN must be ${SecurityConstants.MIN_PIN_LENGTH} to ${SecurityConstants.MAX_PIN_LENGTH} digits."
                    )
                }
                if (!pinCopy.contentEquals(confirmCopy)) {
                    return@withLock PinSetupResult.MismatchError
                }

                val verifier = PinCrypto.createVerifier(pinCopy, createdAtMillis = clock.wallTimeMillis())
                unlockedThisSession = true
                val updated = vaultState.copy(
                    appLockEnabled = true,
                    pinVerifier = verifier,
                    lockout = LockoutRecord(),
                    biometricInvalidatedNotice = false
                )
                persistAndEmit(updated)
                PinSetupResult.Success(verifier.pinLength)
            }
        } finally {
            Arrays.fill(pinCopy, '\u0000')
            Arrays.fill(confirmCopy, '\u0000')
        }
    }

    suspend fun verifyPinForUnlock(pin: CharArray): PinVerificationResult {
        val pinCopy = pin.copyOf()
        return try {
            mutex.withLock {
                val result = verifyPinAgainstVaultLocked(pinCopy)
                if (result is PinVerificationResult.Success) {
                    unlockedThisSession = true
                    backgroundedElapsedMillis = null
                    backgroundedWallMillis = null
                    backgroundedBootCount = null
                    _securityState.value = buildPublicState(vaultState)
                }
                result
            }
        } finally {
            Arrays.fill(pinCopy, '\u0000')
        }
    }

    suspend fun verifyCurrentPin(pin: CharArray): PinVerificationResult {
        val pinCopy = pin.copyOf()
        return try {
            mutex.withLock {
                verifyPinAgainstVaultLocked(pinCopy)
            }
        } finally {
            Arrays.fill(pinCopy, '\u0000')
        }
    }

    private suspend fun verifyPinAgainstVaultLocked(pinCopy: CharArray): PinVerificationResult {
        val verifier = vaultState.pinVerifier ?: return PinVerificationResult.NotConfigured

        val normalizedLockout = LockoutPolicy.normalizeAfterBootIfNeeded(vaultState.lockout, clock)
        if (normalizedLockout != vaultState.lockout) {
            vaultState = vaultState.copy(lockout = normalizedLockout)
            credentialStore.writeState(vaultState)
        }

        val activeRemaining = LockoutPolicy.computeRemainingMillis(vaultState.lockout, clock)
        if (activeRemaining > 0L) {
            _securityState.value = buildPublicState(vaultState)
            return PinVerificationResult.LockedOut(
                remainingMillis = activeRemaining,
                failedAttempts = vaultState.lockout.failedAttempts
            )
        }

        return if (PinCrypto.verifyPin(pinCopy, verifier)) {
            val cleared = vaultState.copy(lockout = LockoutRecord())
            persistAndEmit(cleared)
            PinVerificationResult.Success
        } else {
            val nextLockout = LockoutPolicy.recordFailure(vaultState.lockout, clock)
            val updated = vaultState.copy(lockout = nextLockout)
            persistAndEmit(updated)

            val newRemaining = LockoutPolicy.computeRemainingMillis(nextLockout, clock)
            if (newRemaining > 0L) {
                securityNotificationDispatcher.notifyLockoutTriggered(newRemaining)
                PinVerificationResult.LockedOut(
                    remainingMillis = newRemaining,
                    failedAttempts = nextLockout.failedAttempts
                )
            } else {
                val remainingFree = (SecurityConstants.FREE_ATTEMPTS_BEFORE_LOCKOUT + 1 - nextLockout.failedAttempts)
                    .coerceAtLeast(1)
                PinVerificationResult.InvalidPin(
                    failedAttempts = nextLockout.failedAttempts,
                    attemptsRemainingBeforeLockout = remainingFree
                )
            }
        }
    }

    suspend fun changePin(
        currentPin: CharArray,
        newPin: CharArray,
        confirmNewPin: CharArray
    ): PinChangeResult {
        val currentCopy = currentPin.copyOf()
        val newCopy = newPin.copyOf()
        val confirmCopy = confirmNewPin.copyOf()
        return try {
            mutex.withLock {
                if (!PinCrypto.isValidPinFormat(newCopy)) {
                    return@withLock PinChangeResult.ValidationError(
                        "New PIN must be ${SecurityConstants.MIN_PIN_LENGTH} to ${SecurityConstants.MAX_PIN_LENGTH} digits."
                    )
                }
                if (!newCopy.contentEquals(confirmCopy)) {
                    return@withLock PinChangeResult.MismatchError
                }

                val currentCheck = verifyPinAgainstVaultLocked(currentCopy)
                if (currentCheck !is PinVerificationResult.Success) {
                    return@withLock PinChangeResult.CurrentPinFailed(currentCheck)
                }

                val newVerifier = PinCrypto.createVerifier(newCopy, createdAtMillis = clock.wallTimeMillis())
                unlockedThisSession = true
                val updated = vaultState.copy(
                    appLockEnabled = true,
                    pinVerifier = newVerifier,
                    lockout = LockoutRecord()
                )
                persistAndEmit(updated)
                PinChangeResult.Success(newVerifier.pinLength)
            }
        } finally {
            Arrays.fill(currentCopy, '\u0000')
            Arrays.fill(newCopy, '\u0000')
            Arrays.fill(confirmCopy, '\u0000')
        }
    }

    suspend fun disableAppLock(currentPin: CharArray): DisableLockResult {
        val currentCopy = currentPin.copyOf()
        return try {
            mutex.withLock {
                val currentCheck = verifyPinAgainstVaultLocked(currentCopy)
                if (currentCheck !is PinVerificationResult.Success) {
                    return@withLock DisableLockResult.CurrentPinFailed(currentCheck)
                }
                biometricChecker.clearBiometricKey()
                unlockedThisSession = true
                backgroundedElapsedMillis = null
                backgroundedWallMillis = null
                backgroundedBootCount = null
                val cleared = SecurityVaultState(
                    appLockEnabled = false,
                    fingerprintEnabled = false,
                    autoLockTimeout = vaultState.autoLockTimeout,
                    pinVerifier = null,
                    lockout = LockoutRecord(),
                    biometricInvalidatedNotice = false
                )
                persistAndEmit(cleared)
                DisableLockResult.Success
            }
        } finally {
            Arrays.fill(currentCopy, '\u0000')
        }
    }

    suspend fun setFingerprintEnabled(enabled: Boolean): FingerprintToggleResult {
        return mutex.withLock {
            if (!enabled) {
                biometricChecker.clearBiometricKey()
                persistAndEmit(
                    vaultState.copy(
                        fingerprintEnabled = false,
                        biometricInvalidatedNotice = false
                    )
                )
                return@withLock FingerprintToggleResult.Disabled
            }
            if (!vaultState.appLockEnabled || !vaultState.isPinConfigured) {
                return@withLock FingerprintToggleResult.RequiresPinFirst
            }
            val capability = biometricChecker.checkCapability()
            if (capability != BiometricCapabilityStatus.AVAILABLE) {
                return@withLock FingerprintToggleResult.BiometricUnavailable(capability)
            }
            // Prepare/bind Keystore key so enrollment changes invalidate it cleanly on Strong devices
            biometricChecker.prepareBiometricCryptoObject(createIfMissing = true)
            persistAndEmit(
                vaultState.copy(
                    fingerprintEnabled = true,
                    biometricInvalidatedNotice = false
                )
            )
            FingerprintToggleResult.Enabled
        }
    }

    suspend fun onBiometricAuthenticationSuccess(): Boolean {
        return mutex.withLock {
            if (!vaultState.appLockEnabled || !vaultState.fingerprintEnabled) return@withLock false
            val activeRemaining = LockoutPolicy.computeRemainingMillis(vaultState.lockout, clock)
            if (activeRemaining > 0L) {
                // Active PIN brute-force lockout cannot be bypassed
                _securityState.value = buildPublicState(vaultState)
                return@withLock false
            }
            unlockedThisSession = true
            backgroundedElapsedMillis = null
            backgroundedWallMillis = null
            backgroundedBootCount = null
            persistAndEmit(
                vaultState.copy(
                    lockout = LockoutRecord(),
                    biometricInvalidatedNotice = false
                )
            )
            true
        }
    }

    suspend fun handleBiometricEnrollmentInvalidated() {
        mutex.withLock {
            biometricChecker.clearBiometricKey()
            if (vaultState.fingerprintEnabled) {
                persistAndEmit(
                    vaultState.copy(
                        fingerprintEnabled = false,
                        biometricInvalidatedNotice = true
                    )
                )
                securityNotificationDispatcher.notifyBiometricInvalidated()
            }
        }
    }

    suspend fun consumeBiometricInvalidatedNotice() {
        mutex.withLock {
            if (vaultState.biometricInvalidatedNotice) {
                persistAndEmit(vaultState.copy(biometricInvalidatedNotice = false))
            }
        }
    }

    suspend fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        mutex.withLock {
            persistAndEmit(vaultState.copy(autoLockTimeout = timeout))
        }
    }

    suspend fun lockNow() {
        mutex.withLock {
            if (!vaultState.appLockEnabled) return@withLock
            unlockedThisSession = false
            backgroundedElapsedMillis = null
            backgroundedWallMillis = null
            backgroundedBootCount = null
            _securityState.value = buildPublicState(vaultState)
        }
    }

    suspend fun onAppBackgrounded() {
        mutex.withLock {
            if (!vaultState.appLockEnabled) return@withLock
            if (vaultState.autoLockTimeout == AutoLockTimeout.IMMEDIATE) {
                unlockedThisSession = false
                backgroundedElapsedMillis = null
                backgroundedWallMillis = null
                backgroundedBootCount = null
            } else {
                backgroundedElapsedMillis = clock.elapsedRealtimeMillis()
                backgroundedWallMillis = clock.wallTimeMillis()
                backgroundedBootCount = clock.bootCount()
            }
            _securityState.value = buildPublicState(vaultState)
        }
    }

    suspend fun onAppForegrounded() {
        mutex.withLock {
            val normalizedLockout = LockoutPolicy.normalizeAfterBootIfNeeded(vaultState.lockout, clock)
            var currentVault = if (normalizedLockout != vaultState.lockout) {
                vaultState.copy(lockout = normalizedLockout).also {
                    vaultState = it
                    credentialStore.writeState(it)
                }
            } else {
                vaultState
            }

            if (currentVault.appLockEnabled) {
                val timeout = currentVault.autoLockTimeout
                if (timeout == AutoLockTimeout.IMMEDIATE) {
                    if (unlockedThisSession && backgroundedElapsedMillis == null) {
                        // Already unlocked in active foreground without backgrounding
                    } else if (backgroundedElapsedMillis != null) {
                        unlockedThisSession = false
                    }
                } else {
                    val bgElapsed = backgroundedElapsedMillis
                    val bgWall = backgroundedWallMillis
                    val bgBoot = backgroundedBootCount
                    if (bgElapsed != null && bgWall != null && bgBoot != null) {
                        val currentBoot = clock.bootCount()
                        val elapsedAway = if (currentBoot == bgBoot &&
                            clock.elapsedRealtimeMillis() >= bgElapsed
                        ) {
                            clock.elapsedRealtimeMillis() - bgElapsed
                        } else {
                            // Across reboot or rollback: require re-auth immediately
                            timeout.durationMillis
                        }
                        if (elapsedAway >= timeout.durationMillis) {
                            unlockedThisSession = false
                        }
                    }
                }
                backgroundedElapsedMillis = null
                backgroundedWallMillis = null
                backgroundedBootCount = null
            }

            currentVault = checkBiometricEnrollmentIntegrityLocked()
            _securityState.value = buildPublicState(currentVault)
        }
    }

    private suspend fun checkBiometricEnrollmentIntegrityLocked(): SecurityVaultState {
        if (!vaultState.fingerprintEnabled) return vaultState
        val cap = biometricChecker.checkCapability()
        if (cap != BiometricCapabilityStatus.AVAILABLE) {
            biometricChecker.clearBiometricKey()
            val updated = vaultState.copy(
                fingerprintEnabled = false,
                biometricInvalidatedNotice = true
            )
            persistAndEmit(updated)
            securityNotificationDispatcher.notifyBiometricInvalidated()
            return updated
        }
        val prep = biometricChecker.prepareBiometricCryptoObject(createIfMissing = false)
        if (prep is BiometricCryptoPrepResult.EnrollmentInvalidated) {
            biometricChecker.clearBiometricKey()
            val updated = vaultState.copy(
                fingerprintEnabled = false,
                biometricInvalidatedNotice = true
            )
            persistAndEmit(updated)
            securityNotificationDispatcher.notifyBiometricInvalidated()
            return updated
        }
        return vaultState
    }

    /**
     * Used on cold start or recreating SecurityRepository from persisted vault (e.g., process restart).
     */
    suspend fun simulateAppRestartReload() {
        mutex.withLock {
            backgroundedElapsedMillis = null
            backgroundedWallMillis = null
            backgroundedBootCount = null
            vaultState = loadAndNormalizeVault()
            _securityState.value = buildPublicState(vaultState)
        }
    }
}
