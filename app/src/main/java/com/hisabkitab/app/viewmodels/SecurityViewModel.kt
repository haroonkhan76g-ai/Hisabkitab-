package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.AutoLockTimeout
import com.hisabkitab.app.models.BiometricAuthOutcome
import com.hisabkitab.app.models.DisableLockResult
import com.hisabkitab.app.models.FingerprintToggleResult
import com.hisabkitab.app.models.PinChangeResult
import com.hisabkitab.app.models.PinSetupResult
import com.hisabkitab.app.models.PinVerificationResult
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.repositories.SecurityRepository
import com.hisabkitab.app.repositories.SecurityState
import com.hisabkitab.app.security.LockoutPolicy
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.SecurityStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PinFlowMode {
    SETUP,
    CHANGE,
    DISABLE
}

data class SecurityUiState(
    val securityState: SecurityState = SecurityState(),
    val language: ReportLanguage = ReportLanguage.ENGLISH,
    val lockErrorMessage: String? = null,
    val settingsFeedbackMessage: String? = null,
    val settingsErrorMessage: String? = null
)

class SecurityViewModel(
    private val securityRepository: SecurityRepository,
    val biometricChecker: BiometricCapabilityChecker
) : ViewModel() {

    private val _language = MutableStateFlow(ReportLanguage.ENGLISH)
    private val _lockError = MutableStateFlow<String?>(null)
    private val _settingsFeedback = MutableStateFlow<String?>(null)
    private val _settingsError = MutableStateFlow<String?>(null)
    private val _tickTrigger = MutableStateFlow(0L)

    val uiState: StateFlow<SecurityUiState> = combine(
        securityRepository.securityState,
        _language,
        _lockError,
        _settingsFeedback,
        _settingsError,
        _tickTrigger
    ) { values ->
        val secState = values[0] as SecurityState
        val lang = values[1] as ReportLanguage
        val lockErr = values[2] as String?
        val feedback = values[3] as String?
        val err = values[4] as String?
        SecurityUiState(
            securityState = secState,
            language = lang,
            lockErrorMessage = lockErr,
            settingsFeedbackMessage = feedback,
            settingsErrorMessage = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SecurityUiState(securityState = securityRepository.securityState.value)
    )

    init {
        viewModelScope.launch {
            securityRepository.securityState.collect { state ->
                if (state.lockoutRemainingMillis > 0L) {
                    // Refresh periodically while locked out so countdown ticks smoothly
                    while (isActive && securityRepository.securityState.value.lockoutRemainingMillis > 0L) {
                        delay(1_000L)
                        securityRepository.refreshState()
                        _tickTrigger.value = _tickTrigger.value + 1L
                    }
                }
            }
        }
    }

    fun toggleLanguage() {
        _language.value = if (_language.value == ReportLanguage.ENGLISH) {
            ReportLanguage.URDU
        } else {
            ReportLanguage.ENGLISH
        }
    }

    fun setLanguage(language: ReportLanguage) {
        _language.value = language
    }

    fun refreshState() {
        viewModelScope.launch {
            securityRepository.refreshState()
        }
    }

    fun submitUnlockPin(pinText: String, onUnlocked: () -> Unit = {}) {
        viewModelScope.launch {
            val chars = pinText.toCharArray()
            try {
                val labels = SecurityStrings.forLanguage(_language.value)
                when (val result = securityRepository.verifyPinForUnlock(chars)) {
                    PinVerificationResult.Success -> {
                        _lockError.value = null
                        onUnlocked()
                    }

                    is PinVerificationResult.InvalidPin -> {
                        _lockError.value = labels.incorrectPinMessage(
                            result.failedAttempts,
                            result.attemptsRemainingBeforeLockout
                        )
                    }

                    is PinVerificationResult.LockedOut -> {
                        val formatted = SecurityStrings.formatDuration(
                            result.remainingMillis,
                            _language.value
                        )
                        _lockError.value = labels.lockoutActiveMessage(formatted)
                    }

                    PinVerificationResult.NotConfigured -> {
                        _lockError.value = null
                        onUnlocked()
                    }
                }
            } finally {
                chars.fill('\u0000')
            }
        }
    }

    fun onBiometricPromptOutcome(outcome: BiometricAuthOutcome, onUnlocked: () -> Unit = {}) {
        viewModelScope.launch {
            val labels = SecurityStrings.forLanguage(_language.value)
            when (outcome) {
                BiometricAuthOutcome.Success -> {
                    if (securityRepository.onBiometricAuthenticationSuccess()) {
                        _lockError.value = null
                        onUnlocked()
                    } else {
                        val rem = securityRepository.securityState.value.lockoutRemainingMillis
                        if (rem > 0L) {
                            _lockError.value = labels.lockoutActiveMessage(
                                SecurityStrings.formatDuration(rem, _language.value)
                            )
                        }
                    }
                }

                BiometricAuthOutcome.FailedAttempt -> {
                    _lockError.value = labels.biometricFailedAttemptText
                }

                BiometricAuthOutcome.Cancelled -> {
                    // User tapped "Use PIN" or dismissed prompt
                }

                is BiometricAuthOutcome.Lockout -> {
                    _lockError.value = labels.biometricLockedOutText
                }

                is BiometricAuthOutcome.HardwareOrEnrollmentChanged -> {
                    securityRepository.handleBiometricEnrollmentInvalidated()
                    _lockError.value = labels.biometricHardwareChangedText
                }

                is BiometricAuthOutcome.Error -> {
                    _lockError.value = outcome.message
                }
            }
        }
    }

    fun onBiometricEnrollmentInvalidated() {
        viewModelScope.launch {
            securityRepository.handleBiometricEnrollmentInvalidated()
            _lockError.value = SecurityStrings.forLanguage(_language.value).biometricInvalidatedNoticeText
        }
    }

    suspend fun setupPin(pin: String, confirmPin: String): PinSetupResult {
        val pinChars = pin.toCharArray()
        val confirmChars = confirmPin.toCharArray()
        return try {
            val res = securityRepository.setupPin(pinChars, confirmChars)
            if (res is PinSetupResult.Success) {
                _lockError.value = null
                _settingsError.value = null
                _settingsFeedback.value = if (_language.value == ReportLanguage.URDU) {
                    "${res.pinLength} ہندسوں کا سیکیورٹی پن سیٹ ہو گیا ہے۔"
                } else {
                    "${res.pinLength}-digit security PIN enabled."
                }
            }
            res
        } finally {
            pinChars.fill('\u0000')
            confirmChars.fill('\u0000')
        }
    }

    suspend fun verifyCurrentPin(currentPin: String): PinVerificationResult {
        val chars = currentPin.toCharArray()
        return try {
            securityRepository.verifyCurrentPin(chars)
        } finally {
            chars.fill('\u0000')
        }
    }

    suspend fun changePin(
        currentPin: String,
        newPin: String,
        confirmNewPin: String
    ): PinChangeResult {
        val currChars = currentPin.toCharArray()
        val newChars = newPin.toCharArray()
        val confChars = confirmNewPin.toCharArray()
        return try {
            val res = securityRepository.changePin(currChars, newChars, confChars)
            if (res is PinChangeResult.Success) {
                _lockError.value = null
                _settingsError.value = null
                _settingsFeedback.value = if (_language.value == ReportLanguage.URDU) {
                    "سیکیورٹی پن تبدیل ہو گیا (${res.pinLength} ہندسے)۔"
                } else {
                    "Security PIN updated (${res.pinLength} digits)."
                }
            }
            res
        } finally {
            currChars.fill('\u0000')
            newChars.fill('\u0000')
            confChars.fill('\u0000')
        }
    }

    suspend fun disableAppLock(currentPin: String): DisableLockResult {
        val currChars = currentPin.toCharArray()
        return try {
            val res = securityRepository.disableAppLock(currChars)
            if (res is DisableLockResult.Success) {
                _lockError.value = null
                _settingsError.value = null
                _settingsFeedback.value = if (_language.value == ReportLanguage.URDU) {
                    "ایپ لاک بند کر دیا گیا ہے۔"
                } else {
                    "App Lock disabled."
                }
            }
            res
        } finally {
            currChars.fill('\u0000')
        }
    }

    fun setFingerprintEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val labels = SecurityStrings.forLanguage(_language.value)
            when (val res = securityRepository.setFingerprintEnabled(enabled)) {
                FingerprintToggleResult.Enabled -> {
                    _settingsError.value = null
                    _settingsFeedback.value = labels.fingerprintEnabledSummary
                }

                FingerprintToggleResult.Disabled -> {
                    _settingsError.value = null
                    _settingsFeedback.value = if (_language.value == ReportLanguage.URDU) {
                        "فنگر پرنٹ ان لاک بند کر دیا گیا ہے۔"
                    } else {
                        "Fingerprint unlock disabled."
                    }
                }

                FingerprintToggleResult.RequiresPinFirst -> {
                    _settingsError.value = labels.fingerprintRequiresPinSummary
                }

                is FingerprintToggleResult.BiometricUnavailable -> {
                    _settingsError.value = labels.fingerprintUnavailableSummary
                }
            }
        }
    }

    fun reportFingerprintSetupError(message: String) {
        _settingsFeedback.value = null
        _settingsError.value = message
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        viewModelScope.launch {
            securityRepository.setAutoLockTimeout(timeout)
            val labels = SecurityStrings.forLanguage(_language.value)
            _settingsError.value = null
            _settingsFeedback.value = if (_language.value == ReportLanguage.URDU) {
                "آٹو لاک: ${labels.autoLockTimeoutLabel(timeout)}"
            } else {
                "Auto-lock timeout set to ${labels.autoLockTimeoutLabel(timeout)}."
            }
        }
    }

    fun lockNow() {
        viewModelScope.launch {
            securityRepository.lockNow()
        }
    }

    fun clearFeedback() {
        _lockError.value = null
        _settingsFeedback.value = null
        _settingsError.value = null
    }
}
