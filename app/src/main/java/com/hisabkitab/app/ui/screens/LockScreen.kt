package com.hisabkitab.app.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hisabkitab.app.components.HisabKitabSymbolBadge
import com.hisabkitab.app.components.LockoutCountdownBanner
import com.hisabkitab.app.components.NumericPinKeypad
import com.hisabkitab.app.components.PinCodeIndicator
import com.hisabkitab.app.models.BiometricAuthOutcome
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.BiometricCryptoPrepResult
import com.hisabkitab.app.utilities.BiometricHelper
import com.hisabkitab.app.utilities.SecurityStrings
import com.hisabkitab.app.viewmodels.SecurityUiState

@Composable
fun LockScreen(
    uiState: SecurityUiState,
    onSubmitPin: (String) -> Unit,
    onBiometricOutcome: (BiometricAuthOutcome) -> Unit,
    onBiometricInvalidated: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val fragmentActivity = context as? FragmentActivity
    val lifecycleOwner = LocalLifecycleOwner.current

    val labels = SecurityStrings.forLanguage(uiState.language)
    val layoutDirection = if (uiState.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val sec = uiState.securityState

    var enteredPin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var biometricAutoLaunchedForThisLock by remember { mutableStateOf(false) }

    // Never allow hardware Back to bypass App Lock; move task to background instead
    BackHandler(enabled = true) {
        activity?.moveTaskToBack(true)
    }

    // Re-mask and clear entered PIN buffer whenever app goes to background or LockScreen disposes
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                showPin = false
                enteredPin = ""
                biometricAutoLaunchedForThisLock = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            showPin = false
            enteredPin = ""
        }
    }

    val launchBiometricPrompt: () -> Unit = remember(fragmentActivity, labels, sec.isLockedOut) {
        {
            if (fragmentActivity != null && !sec.isLockedOut) {
                val helper = BiometricHelper(fragmentActivity)
                when (val prep = helper.prepareBiometricCryptoObject(createIfMissing = false)) {
                    is BiometricCryptoPrepResult.Ready -> {
                        val prompt = helper.createBiometricPrompt(fragmentActivity, onBiometricOutcome)
                        val info = helper.buildPromptInfo(
                            title = labels.biometricPromptTitle,
                            subtitle = labels.biometricPromptSubtitle,
                            negativeButtonText = labels.usePinFallbackLabel,
                            useStrongOnly = true
                        )
                        prompt.authenticate(info, prep.cryptoObject)
                    }

                    BiometricCryptoPrepResult.EnrollmentInvalidated -> {
                        onBiometricInvalidated()
                    }

                    BiometricCryptoPrepResult.StrongCryptoNotSupported -> {
                        val prompt = helper.createBiometricPrompt(fragmentActivity, onBiometricOutcome)
                        val info = helper.buildPromptInfo(
                            title = labels.biometricPromptTitle,
                            subtitle = labels.biometricPromptSubtitle,
                            negativeButtonText = labels.usePinFallbackLabel,
                            useStrongOnly = false
                        )
                        prompt.authenticate(info)
                    }
                }
            }
        }
    }

    LaunchedEffect(
        sec.isLocked,
        sec.fingerprintEnabled,
        sec.biometricCapability,
        sec.isLockedOut
    ) {
        if (
            sec.isLocked &&
            sec.fingerprintEnabled &&
            sec.biometricCapability == BiometricCapabilityStatus.AVAILABLE &&
            !sec.isLockedOut &&
            !biometricAutoLaunchedForThisLock &&
            fragmentActivity != null
        ) {
            biometricAutoLaunchedForThisLock = true
            launchBiometricPrompt()
        }
    }

    LaunchedEffect(sec.isLockedOut) {
        if (sec.isLockedOut) {
            enteredPin = ""
            showPin = false
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Surface(
            modifier = modifier
                .fillMaxSize()
                .testTag("app_lock_screen"),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HisabKitabSymbolBadge(
                                size = 32.dp,
                                cornerRadius = 9.dp
                            )
                            Text(
                                text = labels.lockScreenBrandTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        OutlinedButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("lock_language_toggle")
                        ) {
                            Text(labels.toggleLanguageLabel)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(68.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = labels.lockScreenTitle,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = labels.lockScreenTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = labels.lockScreenSubtitle(sec.pinLength),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (sec.biometricInvalidatedNotice) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("biometric_invalidated_notice")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = labels.biometricInvalidatedNoticeText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }

                        if (sec.isLockedOut) {
                            LockoutCountdownBanner(
                                remainingMillis = sec.lockoutRemainingMillis,
                                failedAttempts = sec.failedAttempts,
                                language = uiState.language,
                                labels = labels
                            )
                        } else if (!uiState.lockErrorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_error_banner")
                            ) {
                                Text(
                                    text = uiState.lockErrorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }

                        PinCodeIndicator(
                            pinLength = sec.pinLength,
                            enteredPin = enteredPin,
                            showPin = showPin,
                            onToggleShowPin = { showPin = !showPin },
                            labels = labels,
                            isError = !uiState.lockErrorMessage.isNullOrBlank() || sec.isLockedOut
                        )

                        NumericPinKeypad(
                            enabled = !sec.isLockedOut,
                            onDigitClick = { digit ->
                                if (!sec.isLockedOut && enteredPin.length < sec.pinLength) {
                                    val next = enteredPin + digit
                                    enteredPin = next
                                    if (next.length == sec.pinLength) {
                                        onSubmitPin(next)
                                        enteredPin = ""
                                    }
                                }
                            },
                            onBackspaceClick = {
                                if (enteredPin.isNotEmpty()) {
                                    enteredPin = enteredPin.dropLast(1)
                                }
                            },
                            onClearClick = {
                                enteredPin = ""
                            },
                            labels = labels
                        )
                    }

                    if (
                        sec.fingerprintEnabled &&
                        sec.biometricCapability == BiometricCapabilityStatus.AVAILABLE &&
                        !sec.isLockedOut
                    ) {
                        FilledTonalButton(
                            onClick = launchBiometricPrompt,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("unlock_fingerprint_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = labels.useFingerprintButton,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(labels.useFingerprintButton)
                        }
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}
