package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hisabkitab.app.components.LockoutCountdownBanner
import com.hisabkitab.app.components.NumericPinKeypad
import com.hisabkitab.app.components.PinCodeIndicator
import com.hisabkitab.app.models.DisableLockResult
import com.hisabkitab.app.models.PinChangeResult
import com.hisabkitab.app.models.PinSetupResult
import com.hisabkitab.app.models.PinVerificationResult
import com.hisabkitab.app.models.SecurityConstants
import com.hisabkitab.app.utilities.SecurityStrings
import com.hisabkitab.app.viewmodels.PinFlowMode
import com.hisabkitab.app.viewmodels.SecurityUiState
import kotlinx.coroutines.launch

private enum class PinFlowStep {
    VERIFY_CURRENT,
    CHOOSE_LENGTH,
    ENTER_NEW,
    CONFIRM_NEW
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PinSetupScreen(
    mode: PinFlowMode,
    uiState: SecurityUiState,
    onVerifyCurrentPin: suspend (String) -> PinVerificationResult,
    onSetupPin: suspend (String, String) -> PinSetupResult,
    onChangePin: suspend (String, String, String) -> PinChangeResult,
    onDisableAppLock: suspend (String) -> DisableLockResult,
    onCompleted: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = SecurityStrings.forLanguage(uiState.language)
    val layoutDirection = if (uiState.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val sec = uiState.securityState

    var step by remember(mode) {
        mutableStateOf(
            when (mode) {
                PinFlowMode.SETUP -> PinFlowStep.CHOOSE_LENGTH
                PinFlowMode.CHANGE, PinFlowMode.DISABLE -> PinFlowStep.VERIFY_CURRENT
            }
        )
    }
    var selectedLength by remember {
        mutableIntStateOf(sec.pinLength.coerceIn(SecurityConstants.MIN_PIN_LENGTH, SecurityConstants.MAX_PIN_LENGTH))
    }
    var verifiedCurrentPin by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var activeInput by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }

    // Clear all temporary PIN buffers and re-mask on background or dispose
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                showPin = false
                activeInput = ""
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            showPin = false
            activeInput = ""
            firstPin = ""
            verifiedCurrentPin = ""
        }
    }

    val topTitle = when (mode) {
        PinFlowMode.SETUP -> labels.setupPinTitle
        PinFlowMode.CHANGE -> labels.changePinTitle
        PinFlowMode.DISABLE -> labels.disableLockTitle
    }

    val targetLength = when (step) {
        PinFlowStep.VERIFY_CURRENT -> sec.pinLength
        PinFlowStep.CHOOSE_LENGTH -> selectedLength
        PinFlowStep.ENTER_NEW, PinFlowStep.CONFIRM_NEW -> selectedLength
    }

    fun handleSubmitCurrentStep(inputSnapshot: String) {
        when (step) {
            PinFlowStep.VERIFY_CURRENT -> {
                if (inputSnapshot.length != sec.pinLength) {
                    inlineError = labels.pinDigitsRequiredError(sec.pinLength)
                    return
                }
                coroutineScope.launch {
                    if (mode == PinFlowMode.DISABLE) {
                        when (val res = onDisableAppLock(inputSnapshot)) {
                            DisableLockResult.Success -> {
                                activeInput = ""
                                verifiedCurrentPin = ""
                                onCompleted()
                            }

                            is DisableLockResult.CurrentPinFailed -> {
                                activeInput = ""
                                when (val fail = res.verificationResult) {
                                    is PinVerificationResult.InvalidPin -> {
                                        inlineError = labels.incorrectPinMessage(
                                            fail.failedAttempts,
                                            fail.attemptsRemainingBeforeLockout
                                        )
                                    }

                                    is PinVerificationResult.LockedOut -> {
                                        inlineError = labels.lockoutActiveMessage(
                                            SecurityStrings.formatDuration(fail.remainingMillis, uiState.language)
                                        )
                                    }

                                    PinVerificationResult.NotConfigured -> onCompleted()
                                    PinVerificationResult.Success -> Unit
                                }
                            }
                        }
                    } else {
                        when (val res = onVerifyCurrentPin(inputSnapshot)) {
                            PinVerificationResult.Success -> {
                                verifiedCurrentPin = inputSnapshot
                                activeInput = ""
                                inlineError = null
                                showPin = false
                                step = PinFlowStep.CHOOSE_LENGTH
                            }

                            is PinVerificationResult.InvalidPin -> {
                                activeInput = ""
                                inlineError = labels.incorrectPinMessage(
                                    res.failedAttempts,
                                    res.attemptsRemainingBeforeLockout
                                )
                            }

                            is PinVerificationResult.LockedOut -> {
                                activeInput = ""
                                inlineError = labels.lockoutActiveMessage(
                                    SecurityStrings.formatDuration(res.remainingMillis, uiState.language)
                                )
                            }

                            PinVerificationResult.NotConfigured -> {
                                step = PinFlowStep.CHOOSE_LENGTH
                            }
                        }
                    }
                }
            }

            PinFlowStep.CHOOSE_LENGTH -> {
                activeInput = ""
                inlineError = null
                showPin = false
                step = PinFlowStep.ENTER_NEW
            }

            PinFlowStep.ENTER_NEW -> {
                if (inputSnapshot.length != selectedLength) {
                    inlineError = labels.pinDigitsRequiredError(selectedLength)
                    return
                }
                firstPin = inputSnapshot
                activeInput = ""
                inlineError = null
                showPin = false
                step = PinFlowStep.CONFIRM_NEW
            }

            PinFlowStep.CONFIRM_NEW -> {
                if (inputSnapshot.length != selectedLength) {
                    inlineError = labels.pinDigitsRequiredError(selectedLength)
                    return
                }
                coroutineScope.launch {
                    if (mode == PinFlowMode.SETUP) {
                        when (val res = onSetupPin(firstPin, inputSnapshot)) {
                            is PinSetupResult.Success -> {
                                firstPin = ""
                                activeInput = ""
                                onCompleted()
                            }

                            PinSetupResult.MismatchError -> {
                                activeInput = ""
                                inlineError = labels.pinMismatchError
                            }

                            is PinSetupResult.ValidationError -> {
                                activeInput = ""
                                inlineError = res.message
                            }
                        }
                    } else {
                        when (val res = onChangePin(verifiedCurrentPin, firstPin, inputSnapshot)) {
                            is PinChangeResult.Success -> {
                                verifiedCurrentPin = ""
                                firstPin = ""
                                activeInput = ""
                                onCompleted()
                            }

                            PinChangeResult.MismatchError -> {
                                activeInput = ""
                                inlineError = labels.pinMismatchError
                            }

                            is PinChangeResult.ValidationError -> {
                                activeInput = ""
                                inlineError = res.message
                            }

                            is PinChangeResult.CurrentPinFailed -> {
                                activeInput = ""
                                firstPin = ""
                                verifiedCurrentPin = ""
                                step = PinFlowStep.VERIFY_CURRENT
                                inlineError = when (val fail = res.verificationResult) {
                                    is PinVerificationResult.InvalidPin -> labels.incorrectPinMessage(
                                        fail.failedAttempts,
                                        fail.attemptsRemainingBeforeLockout
                                    )

                                    is PinVerificationResult.LockedOut -> labels.lockoutActiveMessage(
                                        SecurityStrings.formatDuration(fail.remainingMillis, uiState.language)
                                    )

                                    else -> labels.stepVerifyCurrentPinForChangeSubtitle
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(topTitle, style = MaterialTheme.typography.titleLarge) },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("pin_flow_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = labels.backLabel
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    val (headerTitle, headerSubtitle) = when (step) {
                        PinFlowStep.VERIFY_CURRENT -> labels.stepVerifyCurrentPinTitle to
                            if (mode == PinFlowMode.DISABLE) {
                                labels.stepVerifyCurrentPinForDisableSubtitle
                            } else {
                                labels.stepVerifyCurrentPinForChangeSubtitle
                            }

                        PinFlowStep.CHOOSE_LENGTH -> labels.stepChooseLengthTitle to labels.stepChooseLengthSubtitle
                        PinFlowStep.ENTER_NEW -> labels.stepEnterNewPinTitle to labels.stepEnterNewPinSubtitle(selectedLength)
                        PinFlowStep.CONFIRM_NEW -> labels.stepConfirmPinTitle to labels.stepConfirmPinSubtitle(selectedLength)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = headerSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (sec.isLockedOut && step == PinFlowStep.VERIFY_CURRENT) {
                        LockoutCountdownBanner(
                            remainingMillis = sec.lockoutRemainingMillis,
                            failedAttempts = sec.failedAttempts,
                            language = uiState.language,
                            labels = labels
                        )
                    } else if (!inlineError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pin_flow_error_banner")
                        ) {
                            Text(
                                text = inlineError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (step == PinFlowStep.CHOOSE_LENGTH) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecurityConstants.SUPPORTED_PIN_LENGTHS.forEach { lengthOption ->
                                FilterChip(
                                    selected = selectedLength == lengthOption,
                                    onClick = { selectedLength = lengthOption },
                                    label = { Text(labels.pinLengthOptionLabel(lengthOption)) },
                                    modifier = Modifier.testTag("pin_length_chip_$lengthOption")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = { handleSubmitCurrentStep("") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("pin_length_continue_button")
                        ) {
                            Text(labels.continueAction)
                        }
                    } else {
                        val keypadEnabled = !(sec.isLockedOut && step == PinFlowStep.VERIFY_CURRENT)
                        PinCodeIndicator(
                            pinLength = targetLength,
                            enteredPin = activeInput,
                            showPin = showPin,
                            onToggleShowPin = { showPin = !showPin },
                            labels = labels,
                            isError = !inlineError.isNullOrBlank()
                        )

                        NumericPinKeypad(
                            enabled = keypadEnabled,
                            onDigitClick = { digit ->
                                inlineError = null
                                if (activeInput.length < targetLength) {
                                    val next = activeInput + digit
                                    activeInput = next
                                    if (next.length == targetLength) {
                                        handleSubmitCurrentStep(next)
                                    }
                                }
                            },
                            onBackspaceClick = {
                                inlineError = null
                                if (activeInput.isNotEmpty()) {
                                    activeInput = activeInput.dropLast(1)
                                }
                            },
                            onClearClick = {
                                inlineError = null
                                activeInput = ""
                            },
                            labels = labels
                        )
                    }
                }
            }
        }
    }
}
