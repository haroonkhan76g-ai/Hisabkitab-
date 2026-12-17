package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.hisabkitab.app.components.LockoutCountdownBanner
import com.hisabkitab.app.models.AutoLockTimeout
import com.hisabkitab.app.models.BiometricAuthOutcome
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.BiometricCryptoPrepResult
import com.hisabkitab.app.utilities.BiometricHelper
import com.hisabkitab.app.utilities.SecurityStrings
import com.hisabkitab.app.viewmodels.SecurityUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SecuritySettingsScreen(
    uiState: SecurityUiState,
    onBackClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSetupPinClick: () -> Unit,
    onChangePinClick: () -> Unit,
    onDisableLockClick: () -> Unit,
    onFingerprintToggle: (Boolean) -> Unit,
    onFingerprintVerificationError: (String) -> Unit,
    onTimeoutSelected: (AutoLockTimeout) -> Unit,
    onLockNowClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val fragmentActivity = context as? FragmentActivity
    val labels = SecurityStrings.forLanguage(uiState.language)
    val layoutDirection = if (uiState.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val sec = uiState.securityState

    val capabilityDescription = when {
        !sec.appLockEnabled -> labels.fingerprintRequiresPinSummary
        sec.fingerprintEnabled -> labels.fingerprintEnabledSummary
        sec.biometricCapability == BiometricCapabilityStatus.AVAILABLE -> labels.fingerprintAvailableSummary
        sec.biometricCapability == BiometricCapabilityStatus.NOT_ENROLLED -> labels.fingerprintNotEnrolledSummary
        sec.biometricCapability == BiometricCapabilityStatus.NO_HARDWARE -> labels.fingerprintNoHardwareSummary
        else -> labels.fingerprintUnavailableSummary
    }

    fun handleFingerprintSwitch(enable: Boolean) {
        if (!enable) {
            onFingerprintToggle(false)
            return
        }
        if (fragmentActivity == null) {
            onFingerprintToggle(true)
            return
        }
        val helper = BiometricHelper(fragmentActivity)
        val prep = helper.prepareBiometricCryptoObject(createIfMissing = true)
        val prompt = helper.createBiometricPrompt(fragmentActivity) { outcome ->
            when (outcome) {
                BiometricAuthOutcome.Success -> onFingerprintToggle(true)
                BiometricAuthOutcome.Cancelled -> Unit
                BiometricAuthOutcome.FailedAttempt ->
                    onFingerprintVerificationError(labels.biometricFailedAttemptText)
                is BiometricAuthOutcome.Lockout ->
                    onFingerprintVerificationError(labels.biometricLockedOutText)
                is BiometricAuthOutcome.HardwareOrEnrollmentChanged ->
                    onFingerprintVerificationError(labels.biometricHardwareChangedText)
                is BiometricAuthOutcome.Error ->
                    onFingerprintVerificationError(outcome.message)
            }
        }
        when (prep) {
            is BiometricCryptoPrepResult.Ready -> {
                val info = helper.buildPromptInfo(
                    title = labels.biometricSetupPromptTitle,
                    subtitle = labels.biometricSetupPromptSubtitle,
                    negativeButtonText = labels.cancelAction,
                    useStrongOnly = true
                )
                prompt.authenticate(info, prep.cryptoObject)
            }

            else -> {
                val info = helper.buildPromptInfo(
                    title = labels.biometricSetupPromptTitle,
                    subtitle = labels.biometricSetupPromptSubtitle,
                    negativeButtonText = labels.cancelAction,
                    useStrongOnly = false
                )
                prompt.authenticate(info)
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = labels.securitySettingsTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("security_settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = labels.backLabel
                            )
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("security_lang_toggle")
                        ) {
                            Text(labels.toggleLanguageLabel)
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
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                val appearance = LocalHisabKitabAppearance.current
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(horizontal = appearance.screenPadding, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
                ) {
                    if (!uiState.settingsFeedbackMessage.isNullOrBlank()) {
                        item {
                            Surface(
                                shape = appearance.innerShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = uiState.settingsFeedbackMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LocalHisabKitabColors.current.income,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    if (!uiState.settingsErrorMessage.isNullOrBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = uiState.settingsErrorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    if (sec.isLockedOut) {
                        item {
                            LockoutCountdownBanner(
                                remainingMillis = sec.lockoutRemainingMillis,
                                failedAttempts = sec.failedAttempts,
                                language = uiState.language,
                                labels = labels
                            )
                        }
                    }

                    item {
                        SecurityCard(
                            icon = Icons.Rounded.VerifiedUser,
                            title = if (sec.appLockEnabled) {
                                labels.appLockStatusEnabled
                            } else {
                                labels.appLockStatusDisabled
                            },
                            subtitle = labels.securitySettingsSubtitle
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = labels.appLockMasterDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp)
                                    )
                                    Switch(
                                        checked = sec.appLockEnabled,
                                        onCheckedChange = { enable ->
                                            if (enable) onSetupPinClick() else onDisableLockClick()
                                        },
                                        modifier = Modifier.testTag("security_master_lock_switch")
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SecurityCard(
                            icon = Icons.Rounded.Password,
                            title = labels.pinProtectionTitle,
                            subtitle = if (sec.isPinConfigured) {
                                labels.pinConfiguredSummary(sec.pinLength)
                            } else {
                                labels.pinNotConfiguredSummary
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = if (sec.isPinConfigured) onChangePinClick else onSetupPinClick,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("security_pin_action_button")
                                ) {
                                    Text(
                                        if (sec.isPinConfigured) labels.changePinButton else labels.setupPinButton
                                    )
                                }
                                if (sec.appLockEnabled) {
                                    OutlinedButton(
                                        onClick = onDisableLockClick,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("security_disable_lock_button")
                                    ) {
                                        Text(labels.disableAppLockLabel)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SecurityCard(
                            icon = Icons.Rounded.Fingerprint,
                            title = labels.biometricSectionTitle,
                            subtitle = capabilityDescription
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = labels.enableFingerprintLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = sec.fingerprintEnabled,
                                    enabled = sec.appLockEnabled &&
                                        sec.biometricCapability == BiometricCapabilityStatus.AVAILABLE,
                                    onCheckedChange = { handleFingerprintSwitch(it) },
                                    modifier = Modifier.testTag("security_fingerprint_switch")
                                )
                            }
                        }
                    }

                    item {
                        SecurityCard(
                            icon = Icons.Rounded.Timer,
                            title = labels.autoLockSectionTitle,
                            subtitle = labels.autoLockSectionSubtitle
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AutoLockTimeout.entries.forEach { timeout ->
                                    FilterChip(
                                        selected = sec.autoLockTimeout == timeout,
                                        enabled = sec.appLockEnabled,
                                        onClick = { onTimeoutSelected(timeout) },
                                        label = { Text(labels.autoLockTimeoutLabel(timeout)) },
                                        modifier = Modifier.testTag("autolock_chip_${timeout.key}")
                                    )
                                }
                            }
                        }
                    }

                    if (sec.appLockEnabled) {
                        item {
                            SecurityCard(
                                icon = Icons.Rounded.Lock,
                                title = labels.manualLockSectionTitle,
                                subtitle = labels.manualLockSubtitle
                            ) {
                                Button(
                                    onClick = onLockNowClick,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("security_lock_now_button")
                                ) {
                                    Text(labels.lockNowButton)
                                }
                            }
                        }
                    }

                    item {
                        SecurityCard(
                            icon = Icons.Rounded.Shield,
                            title = labels.lockoutPolicyTitle,
                            subtitle = labels.failedAttemptsCounterLabel(sec.failedAttempts)
                        ) {
                            Text(
                                text = labels.lockoutPolicySummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        SecurityCard(
                            icon = Icons.Rounded.PrivacyTip,
                            title = labels.privacyProtectionTitle,
                            subtitle = labels.privacyProtectionSummary
                        ) {}
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}
