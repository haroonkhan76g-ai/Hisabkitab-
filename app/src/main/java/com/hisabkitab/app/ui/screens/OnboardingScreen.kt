package com.hisabkitab.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.OnboardingStep
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.SavingsAllocationMode
import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.settings.DateFormatPreference
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.utilities.OnboardingLocalizedStrings
import com.hisabkitab.app.utilities.OnboardingStrings
import com.hisabkitab.app.viewmodels.OnboardingUiState

@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onExitReplay: () -> Unit,
    onBackStep: () -> Unit,
    onAdvanceFromWelcome: () -> Unit,
    onLanguageSelected: (ReportLanguage) -> Unit,
    onAdvanceFromLanguage: () -> Unit,
    onThemeSelected: (ThemePreference) -> Unit,
    onAdvanceFromTheme: () -> Unit,
    onCurrencySelected: (CurrencyOption) -> Unit,
    onDateFormatSelected: (DateFormatPreference) -> Unit,
    onAdvanceFromCurrencyDate: () -> Unit,
    onWalletTypeSelected: (WalletType) -> Unit,
    onWalletNameChanged: (String) -> Unit,
    onWalletOpeningBalanceChanged: (String) -> Unit,
    onSaveWalletAndContinue: () -> Unit,
    onSkipWallet: () -> Unit,
    onSavingsGoalNameChanged: (String) -> Unit,
    onSavingsGoalTargetChanged: (String) -> Unit,
    onSavingsGoalDeadlineSelected: (Long?) -> Unit,
    onSavingsAutoAllocationEnabledChanged: (Boolean) -> Unit,
    onSavingsAllocationModeSelected: (SavingsAllocationMode) -> Unit,
    onSavingsCalculationMethodSelected: (SavingsCalculationMethod) -> Unit,
    onSavingsPercentageChanged: (String) -> Unit,
    onSavingsFixedRupeesChanged: (String) -> Unit,
    onSaveSavingsAndContinue: () -> Unit,
    onSkipSavings: () -> Unit,
    onMonthlyBudgetAmountChanged: (String) -> Unit,
    onEnableCategoryBudgetChanged: (Boolean) -> Unit,
    onCategoryBudgetNameChanged: (String) -> Unit,
    onCategoryBudgetAmountChanged: (String) -> Unit,
    onToggleBudgetCategory: (Long) -> Unit,
    onToggleBudgetAlertThreshold: (Int) -> Unit,
    onBudgetExceededAlertsChanged: (Boolean) -> Unit,
    onSaveBudgetAndContinue: () -> Unit,
    onSkipBudget: () -> Unit,
    onPinLengthSelected: (Int) -> Unit,
    onPinDigitsChanged: (String) -> Unit,
    onConfirmPinDigitsChanged: (String) -> Unit,
    onToggleShowPin: () -> Unit,
    onEnableFingerprintToggled: (Boolean) -> Unit,
    onSaveSecurityAndContinue: () -> Unit,
    onSkipSecurity: () -> Unit,
    onDashboardLayoutSelected: (String) -> Unit,
    onSaveDashboardAndContinue: () -> Unit,
    onSkipDashboard: () -> Unit,
    onFinishSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = OnboardingStrings.forLanguage(uiState.language)
    val layoutDirection = if (uiState.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val appearance = LocalHisabKitabAppearance.current

    BackHandler(enabled = uiState.currentStep != OnboardingStep.WELCOME) {
        onBackStep()
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("onboarding_root"),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (!uiState.isLoading) {
                    OnboardingTopProgressHeader(
                        step = uiState.currentStep,
                        canGoBack = uiState.currentStep != OnboardingStep.WELCOME || uiState.isReplayingFromSettings,
                        onBackClick = {
                            if (uiState.currentStep == OnboardingStep.WELCOME) {
                                onExitReplay()
                            } else {
                                onBackStep()
                            }
                        },
                        onSkipClick = {
                            when (uiState.currentStep) {
                                OnboardingStep.WALLET -> onSkipWallet()
                                OnboardingStep.SAVINGS -> onSkipSavings()
                                OnboardingStep.BUDGET -> onSkipBudget()
                                OnboardingStep.SECURITY -> onSkipSecurity()
                                OnboardingStep.DASHBOARD -> onSkipDashboard()
                                else -> Unit
                            }
                        },
                        strings = strings
                    )
                }
            },
            bottomBar = {
                if (!uiState.isLoading) {
                    OnboardingBottomActionBar(
                        uiState = uiState,
                        strings = strings,
                        onPrimaryClick = {
                            when (uiState.currentStep) {
                                OnboardingStep.WELCOME -> onAdvanceFromWelcome()
                                OnboardingStep.LANGUAGE -> onAdvanceFromLanguage()
                                OnboardingStep.THEME -> onAdvanceFromTheme()
                                OnboardingStep.CURRENCY_DATE -> onAdvanceFromCurrencyDate()
                                OnboardingStep.WALLET -> onSaveWalletAndContinue()
                                OnboardingStep.SAVINGS -> onSaveSavingsAndContinue()
                                OnboardingStep.BUDGET -> onSaveBudgetAndContinue()
                                OnboardingStep.SECURITY -> onSaveSecurityAndContinue()
                                OnboardingStep.DASHBOARD -> onSaveDashboardAndContinue()
                                OnboardingStep.COMPLETION -> onFinishSetup()
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = appearance.screenPadding, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
                    ) {
                        AnimatedVisibility(
                            visible = uiState.inlineError != null,
                            enter = if (appearance.reducedAnimations) EnterTransition.None else fadeIn(),
                            exit = if (appearance.reducedAnimations) ExitTransition.None else fadeOut()
                        ) {
                            uiState.inlineError?.let { errorMsg ->
                                Surface(
                                    shape = appearance.innerShape,
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_error_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = errorMsg,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = errorMsg,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = uiState.currentStep,
                            transitionSpec = {
                                if (appearance.reducedAnimations) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    fadeIn() togetherWith fadeOut()
                                }
                            },
                            label = "onboardingStepTransition"
                        ) { step ->
                            when (step) {
                                OnboardingStep.WELCOME -> OnboardingWelcomeStep(
                                    strings = strings
                                )
                                OnboardingStep.LANGUAGE -> OnboardingLanguageStep(
                                    selectedLanguage = uiState.language,
                                    strings = strings,
                                    onLanguageSelected = onLanguageSelected
                                )
                                OnboardingStep.THEME -> OnboardingThemeStep(
                                    selectedTheme = uiState.themePreference,
                                    currency = uiState.currency,
                                    strings = strings,
                                    onThemeSelected = onThemeSelected
                                )
                                OnboardingStep.CURRENCY_DATE -> OnboardingCurrencyDateStep(
                                    selectedCurrency = uiState.currency,
                                    selectedDateFormat = uiState.dateFormatPreference,
                                    strings = strings,
                                    onCurrencySelected = onCurrencySelected,
                                    onDateFormatSelected = onDateFormatSelected
                                )
                                OnboardingStep.WALLET -> OnboardingWalletStep(
                                    uiState = uiState,
                                    strings = strings,
                                    onWalletTypeSelected = onWalletTypeSelected,
                                    onWalletNameChanged = onWalletNameChanged,
                                    onWalletOpeningBalanceChanged = onWalletOpeningBalanceChanged
                                )
                                OnboardingStep.SAVINGS -> OnboardingSavingsStep(
                                    uiState = uiState,
                                    strings = strings,
                                    onGoalNameChanged = onSavingsGoalNameChanged,
                                    onGoalTargetChanged = onSavingsGoalTargetChanged,
                                    onDeadlineSelected = onSavingsGoalDeadlineSelected,
                                    onAutoAllocationChanged = onSavingsAutoAllocationEnabledChanged,
                                    onModeSelected = onSavingsAllocationModeSelected,
                                    onMethodSelected = onSavingsCalculationMethodSelected,
                                    onPercentageChanged = onSavingsPercentageChanged,
                                    onFixedRupeesChanged = onSavingsFixedRupeesChanged
                                )
                                OnboardingStep.BUDGET -> OnboardingBudgetStep(
                                    uiState = uiState,
                                    strings = strings,
                                    onMonthlyBudgetChanged = onMonthlyBudgetAmountChanged,
                                    onEnableCategoryBudgetChanged = onEnableCategoryBudgetChanged,
                                    onCategoryBudgetNameChanged = onCategoryBudgetNameChanged,
                                    onCategoryBudgetAmountChanged = onCategoryBudgetAmountChanged,
                                    onToggleBudgetCategory = onToggleBudgetCategory,
                                    onToggleAlertThreshold = onToggleBudgetAlertThreshold,
                                    onExceededAlertsChanged = onBudgetExceededAlertsChanged
                                )
                                OnboardingStep.SECURITY -> OnboardingSecurityStep(
                                    uiState = uiState,
                                    strings = strings,
                                    onPinLengthSelected = onPinLengthSelected,
                                    onPinDigitsChanged = onPinDigitsChanged,
                                    onConfirmPinDigitsChanged = onConfirmPinDigitsChanged,
                                    onToggleShowPin = onToggleShowPin,
                                    onEnableFingerprintToggled = onEnableFingerprintToggled
                                )
                                OnboardingStep.DASHBOARD -> OnboardingDashboardStep(
                                    uiState = uiState,
                                    strings = strings,
                                    onLayoutSelected = onDashboardLayoutSelected
                                )
                                OnboardingStep.COMPLETION -> OnboardingCompletionStep(
                                    uiState = uiState,
                                    strings = strings
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingTopProgressHeader(
    step: OnboardingStep,
    canGoBack: Boolean,
    onBackClick: () -> Unit,
    onSkipClick: () -> Unit,
    strings: OnboardingLocalizedStrings
) {
    val appearance = LocalHisabKitabAppearance.current
    val progress by animateFloatAsState(
        targetValue = step.stepNumber.toFloat() / OnboardingStep.TOTAL_STEPS.toFloat(),
        animationSpec = if (appearance.reducedAnimations) appearance.motionSpec() else spring(),
        label = "onboardingProgress"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.CenterStart) {
                if (canGoBack) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backLabel,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .semantics(mergeDescendants = true) {}
                    .testTag("onboarding_step_indicator")
            ) {
                Text(
                    text = strings.stepCounterLabel(step.stepNumber, OnboardingStep.TOTAL_STEPS),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Box(modifier = Modifier.widthIn(min = 64.dp), contentAlignment = Alignment.CenterEnd) {
                if (step.isOptional) {
                    TextButton(
                        onClick = onSkipClick,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = strings.skipLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    }
}

@Composable
private fun OnboardingBottomActionBar(
    uiState: OnboardingUiState,
    strings: OnboardingLocalizedStrings,
    onPrimaryClick: () -> Unit
) {
    val label = when (uiState.currentStep) {
        OnboardingStep.WELCOME -> strings.welcomeGetStarted
        OnboardingStep.COMPLETION -> strings.completionFinishButton
        OnboardingStep.WALLET,
        OnboardingStep.SAVINGS,
        OnboardingStep.BUDGET,
        OnboardingStep.SECURITY -> strings.saveAndContinueLabel
        else -> strings.continueLabel
    }
    val tag = when (uiState.currentStep) {
        OnboardingStep.WELCOME -> "onboarding_get_started_button"
        OnboardingStep.COMPLETION -> "onboarding_finish_button"
        else -> "onboarding_continue_button"
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Button(
                onClick = onPrimaryClick,
                enabled = !uiState.isSavingStep,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(54.dp)
                    .testTag(tag)
            ) {
                if (uiState.isSavingStep) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    if (uiState.currentStep == OnboardingStep.COMPLETION) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (uiState.currentStep != OnboardingStep.COMPLETION) {
                        Spacer(modifier = Modifier.size(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null
                        )
                    }
                }
            }
        }
    }
}
