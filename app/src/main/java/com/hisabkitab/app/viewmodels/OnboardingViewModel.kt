package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.BudgetIcon
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.FingerprintToggleResult
import com.hisabkitab.app.models.DashboardCustomizationSnapshot
import com.hisabkitab.app.models.DashboardLayoutConfig
import com.hisabkitab.app.models.DashboardLayoutDefaults
import com.hisabkitab.app.models.OnboardingProgressDraft
import com.hisabkitab.app.models.OnboardingStep
import com.hisabkitab.app.models.OnboardingSummarySnapshot
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.SavingsAllocationMode
import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.SavingsGoalIcon
import com.hisabkitab.app.models.SavingsTargetScope
import com.hisabkitab.app.models.SecurityConstants
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.BudgetSaveResult
import com.hisabkitab.app.repositories.DashboardCustomizationRepository
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.GoalActionResult
import com.hisabkitab.app.repositories.SavingsActionResult
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SecurityRepository
import com.hisabkitab.app.repositories.SecurityState
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.WalletSaveResult
import com.hisabkitab.app.settings.DateFormatPreference
import com.hisabkitab.app.settings.NotificationPreferencesSource
import com.hisabkitab.app.settings.OnboardingProgressSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.OnboardingStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingPinFormState(
    val selectedLength: Int = SecurityConstants.MIN_PIN_LENGTH,
    val pinDigits: String = "",
    val confirmPinDigits: String = "",
    val showPin: Boolean = false,
    val enableFingerprint: Boolean = false
)

data class OnboardingUiState(
    val isLoading: Boolean = true,
    val isSavingStep: Boolean = false,
    val isReplayingFromSettings: Boolean = false,
    val currentStep: OnboardingStep = OnboardingStep.WELCOME,
    val language: ReportLanguage = ReportLanguage.ENGLISH,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val currency: CurrencyOption = CurrencyOption.PKR,
    val dateFormatPreference: DateFormatPreference = DateFormatPreference.DD_MMM_YYYY,
    val draft: OnboardingProgressDraft = OnboardingProgressDraft(),
    val existingWallets: List<WalletEntity> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val dashboardLayouts: List<DashboardLayoutConfig> = listOf(DashboardLayoutDefaults.createDefaultLayout()),
    val selectedLayoutId: String = DashboardLayoutDefaults.DEFAULT_LAYOUT_ID,
    val securityState: SecurityState = SecurityState(),
    val biometricCapability: BiometricCapabilityStatus = BiometricCapabilityStatus.UNAVAILABLE,
    val pinForm: OnboardingPinFormState = OnboardingPinFormState(),
    val inlineError: String? = null
) {
    val selectedLayout: DashboardLayoutConfig
        get() = dashboardLayouts.firstOrNull { it.id == selectedLayoutId }
            ?: dashboardLayouts.firstOrNull()
            ?: DashboardLayoutDefaults.createDefaultLayout()

    fun buildSummary(): OnboardingSummarySnapshot {
        val strings = OnboardingStrings.forLanguage(language)
        val walletName = if (!draft.walletSkipped && draft.createdWalletId != null) {
            draft.walletName.trim().takeIf { it.isNotEmpty() }
                ?: existingWallets.firstOrNull { it.id == draft.createdWalletId }?.name
        } else null
        val walletOpeningRupees = if (walletName != null) {
            draft.walletOpeningBalanceRupees.trim().toLongOrNull() ?: 0L
        } else null

        val goalName = if (!draft.savingsSkipped && draft.createdGoalId != null) {
            draft.savingsGoalName.trim().takeIf { it.isNotEmpty() }
        } else null
        val goalTarget = if (goalName != null) {
            draft.savingsGoalTargetRupees.trim().toLongOrNull()
        } else null

        val savingsAutoSummary = if (!draft.savingsSkipped && draft.savingsConfiguredInOnboarding) {
            strings.savingsRuleSummary(
                enabled = draft.savingsAutoAllocationEnabled,
                mode = draft.savingsAllocationMode,
                method = draft.savingsCalculationMethod,
                percentage = draft.savingsPercentage.toIntOrNull() ?: 10,
                fixedRupees = draft.savingsFixedRupees.toLongOrNull() ?: 5000L,
                currencySymbol = currency.symbol
            )
        } else null

        val overallBudgetRupees = if (!draft.budgetSkipped && draft.createdOverallBudgetId != null) {
            draft.monthlyBudgetAmountRupees.trim().toLongOrNull()
        } else null
        val catBudgetName = if (!draft.budgetSkipped && draft.createdCategoryBudgetId != null) {
            draft.categoryBudgetName.trim().takeIf { it.isNotEmpty() }
        } else null
        val catBudgetRupees = if (catBudgetName != null) {
            draft.categoryBudgetAmountRupees.trim().toLongOrNull()
        } else null

        return OnboardingSummarySnapshot(
            language = language,
            themePreference = themePreference,
            currency = currency,
            dateFormatPreference = dateFormatPreference,
            configuredWalletName = walletName,
            configuredWalletOpeningBalanceRupees = walletOpeningRupees,
            configuredGoalName = goalName,
            configuredGoalTargetRupees = goalTarget,
            savingsAutoAllocationSummary = savingsAutoSummary,
            configuredOverallBudgetRupees = overallBudgetRupees,
            configuredCategoryBudgetName = catBudgetName,
            configuredCategoryBudgetRupees = catBudgetRupees,
            appLockConfigured = securityState.appLockEnabled,
            fingerprintEnabled = securityState.fingerprintEnabled,
            selectedLayoutName = selectedLayout.name
        )
    }
}

class OnboardingViewModel(
    private val settingsRepository: SettingsRepository,
    private val financeRepository: FinanceRepository,
    private val savingsRepository: SavingsRepository,
    private val budgetRepository: BudgetRepository,
    private val securityRepository: SecurityRepository,
    private val dashboardCustomizationRepository: DashboardCustomizationRepository,
    private val notificationPreferencesSource: NotificationPreferencesSource? = null,
    private val biometricChecker: BiometricCapabilityChecker,
    private val onboardingProgressStore: OnboardingProgressSource
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        initializeState()
        observeReactiveStreams()
    }

    private fun initializeState() {
        viewModelScope.launch {
            val prefs = settingsRepository.userPreferences.first()
            val storedDraft = onboardingProgressStore.readDraft()
            val dashSnapshot: DashboardCustomizationSnapshot = dashboardCustomizationRepository.getSnapshot()
            val wallets = financeRepository.wallets.first()
            val categories = budgetRepository.getActiveExpenseCategories()
            val secState = securityRepository.securityState.value
            val bioCap = biometricChecker.checkCapability()
            val budgetSettings = budgetRepository.getBudgetSettingsOnce()
            val savingsSettings = savingsRepository.savingsSettings.first()

            val replaying = prefs.hasCompletedOnboarding
            val initialDraft = if (replaying) {
                // Non-destructive replay from Settings: start at Step 1 without overwriting saved settings
                OnboardingProgressDraft(
                    currentStep = OnboardingStep.WELCOME,
                    hasStarted = false,
                    savingsAutoAllocationEnabled = savingsSettings.autoAllocationEnabled,
                    savingsAllocationMode = savingsSettings.allocationMode,
                    savingsCalculationMethod = savingsSettings.calculationMethod,
                    savingsPercentage = savingsSettings.percentage.toString(),
                    savingsFixedRupees = savingsSettings.fixedAmountRupees.toString(),
                    budgetAlertThresholds = com.hisabkitab.app.models.BudgetAlertThreshold
                        .parseCsv(budgetSettings.alertLevelsCsv)
                        .filter { it.isEnabled }
                        .map { it.percentage }
                        .ifEmpty { listOf(50, 75, 90, 100) },
                    budgetExceededAlertsEnabled = budgetSettings.exceededAlertsEnabled,
                    selectedDashboardLayoutId = dashSnapshot.activeLayoutId
                )
            } else if (storedDraft.hasStarted) {
                storedDraft
            } else {
                storedDraft.copy(
                    budgetAlertThresholds = com.hisabkitab.app.models.BudgetAlertThreshold
                        .parseCsv(budgetSettings.alertLevelsCsv)
                        .filter { it.isEnabled }
                        .map { it.percentage }
                        .ifEmpty { listOf(50, 75, 90, 100) },
                    budgetExceededAlertsEnabled = budgetSettings.exceededAlertsEnabled,
                    selectedDashboardLayoutId = dashSnapshot.activeLayoutId
                )
            }

            if (!replaying) {
                onboardingProgressStore.mutateDraft { initialDraft }
            }

            val resolvedLayoutId = initialDraft.selectedDashboardLayoutId
                ?.takeIf { id -> dashSnapshot.layouts.any { it.id == id } }
                ?: dashSnapshot.activeLayoutId

            _uiState.update {
                it.copy(
                    isLoading = false,
                    isReplayingFromSettings = replaying,
                    currentStep = initialDraft.currentStep,
                    language = dashSnapshot.preferredLanguage,
                    themePreference = prefs.themePreference,
                    currency = CurrencyOption.fromCode(prefs.currencyCode),
                    dateFormatPreference = prefs.dateFormatPreference,
                    draft = initialDraft,
                    existingWallets = wallets,
                    expenseCategories = categories,
                    dashboardLayouts = dashSnapshot.layouts,
                    selectedLayoutId = resolvedLayoutId,
                    securityState = secState,
                    biometricCapability = bioCap,
                    pinForm = OnboardingPinFormState(
                        selectedLength = secState.pinLength.coerceIn(
                            SecurityConstants.MIN_PIN_LENGTH,
                            SecurityConstants.MAX_PIN_LENGTH
                        ),
                        enableFingerprint = secState.fingerprintEnabled
                    ),
                    inlineError = null
                )
            }
        }
    }

    private fun observeReactiveStreams() {
        viewModelScope.launch {
            settingsRepository.userPreferences.collect { prefs ->
                _uiState.update { state ->
                    state.copy(
                        themePreference = prefs.themePreference,
                        currency = CurrencyOption.fromCode(prefs.currencyCode),
                        dateFormatPreference = prefs.dateFormatPreference
                    )
                }
            }
        }
        viewModelScope.launch {
            dashboardCustomizationRepository.snapshot.collect { snap ->
                _uiState.update { state ->
                    val validSelected = state.selectedLayoutId
                        .takeIf { id -> snap.layouts.any { it.id == id } }
                        ?: snap.activeLayoutId
                    state.copy(
                        language = snap.preferredLanguage,
                        dashboardLayouts = snap.layouts,
                        selectedLayoutId = validSelected
                    )
                }
            }
        }
        viewModelScope.launch {
            financeRepository.wallets.collect { wallets ->
                _uiState.update { it.copy(existingWallets = wallets) }
            }
        }
        viewModelScope.launch {
            securityRepository.securityState.collect { sec ->
                _uiState.update { state ->
                    state.copy(
                        securityState = sec,
                        biometricCapability = if (sec.biometricCapability != BiometricCapabilityStatus.UNAVAILABLE) {
                            sec.biometricCapability
                        } else {
                            biometricChecker.checkCapability()
                        }
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(inlineError = null) }
    }

    fun goBack() {
        val prev = _uiState.value.currentStep.previous() ?: return
        _uiState.update { state ->
            val updatedDraft = state.draft.copy(currentStep = prev)
            state.copy(
                currentStep = prev,
                draft = updatedDraft,
                inlineError = null
            )
        }
        persistDraftAsync { it.copy(currentStep = prev) }
    }

    fun advanceFromWelcome() {
        moveToStep(OnboardingStep.LANGUAGE)
    }

    fun selectLanguage(language: ReportLanguage) {
        _uiState.update { it.copy(language = language, inlineError = null) }
        viewModelScope.launch {
            dashboardCustomizationRepository.setLanguage(language)
            notificationPreferencesSource?.update { it.copy(preferredLanguage = language) }
            onboardingProgressStore.mutateDraft { it.copy(hasStarted = true) }
        }
    }

    fun advanceFromLanguage() {
        moveToStep(OnboardingStep.THEME)
    }

    fun selectTheme(themePreference: ThemePreference) {
        _uiState.update { it.copy(themePreference = themePreference, inlineError = null) }
        viewModelScope.launch {
            settingsRepository.setThemePreference(themePreference)
            onboardingProgressStore.mutateDraft { it.copy(hasStarted = true) }
        }
    }

    fun advanceFromTheme() {
        moveToStep(OnboardingStep.CURRENCY_DATE)
    }

    fun selectCurrency(currency: CurrencyOption) {
        _uiState.update { it.copy(currency = currency, inlineError = null) }
        viewModelScope.launch {
            settingsRepository.setCurrencyCode(currency.code)
            onboardingProgressStore.mutateDraft { it.copy(hasStarted = true) }
        }
    }

    fun selectDateFormat(dateFormat: DateFormatPreference) {
        _uiState.update { it.copy(dateFormatPreference = dateFormat, inlineError = null) }
        viewModelScope.launch {
            settingsRepository.setDateFormatPreference(dateFormat)
            onboardingProgressStore.mutateDraft { it.copy(hasStarted = true) }
        }
    }

    fun advanceFromCurrencyDate() {
        moveToStep(OnboardingStep.WALLET)
    }

    // Screen 5 — Wallet Setup
    fun onWalletTypeSelected(type: WalletType) {
        _uiState.update { state ->
            val updatedName = if (!state.draft.walletNameUserEdited) {
                type.displayName
            } else {
                state.draft.walletName
            }
            val nextDraft = state.draft.copy(
                walletType = type,
                walletName = updatedName,
                walletSkipped = false
            )
            state.copy(draft = nextDraft, inlineError = null)
        }
        persistDraftAsync { stateDraft ->
            stateDraft.copy(
                walletType = type,
                walletName = _uiState.value.draft.walletName,
                walletSkipped = false
            )
        }
    }

    fun onWalletNameChanged(name: String) {
        _uiState.update { state ->
            val nextDraft = state.draft.copy(
                walletName = name,
                walletNameUserEdited = true,
                walletSkipped = false
            )
            state.copy(draft = nextDraft, inlineError = null)
        }
        persistDraftAsync {
            it.copy(walletName = name, walletNameUserEdited = true, walletSkipped = false)
        }
    }

    fun onWalletOpeningBalanceChanged(raw: String) {
        val filtered = raw.filter { it.isDigit() }.take(10)
        _uiState.update { state ->
            val nextDraft = state.draft.copy(
                walletOpeningBalanceRupees = filtered,
                walletSkipped = false
            )
            state.copy(draft = nextDraft, inlineError = null)
        }
        persistDraftAsync { it.copy(walletOpeningBalanceRupees = filtered, walletSkipped = false) }
    }

    fun saveWalletAndContinue() {
        val state = _uiState.value
        val strings = OnboardingStrings.forLanguage(state.language)
        val trimmedName = state.draft.walletName.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(inlineError = strings.errEmptyWalletName) }
            return
        }
        val rawOpening = state.draft.walletOpeningBalanceRupees.trim()
        val openingRupees = if (rawOpening.isEmpty()) 0L else rawOpening.toLongOrNull() ?: -1L
        if (openingRupees < 0L) {
            _uiState.update { it.copy(inlineError = strings.errNegativeOpeningBalance) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingStep = true, inlineError = null) }
            val openingMinor = openingRupees * 100L
            val existingCreatedId = state.draft.createdWalletId
            val existingStillPresent = existingCreatedId?.let { id ->
                financeRepository.observeWalletById(id).first() != null
            } ?: false

            val result = if (existingCreatedId != null && existingStillPresent) {
                financeRepository.updateWallet(
                    walletId = existingCreatedId,
                    name = trimmedName,
                    walletType = state.draft.walletType,
                    openingBalanceMinor = openingMinor,
                    icon = state.draft.walletType.defaultIcon,
                    color = state.draft.walletType.defaultColor,
                    isActive = true
                )
            } else {
                financeRepository.createWallet(
                    name = trimmedName,
                    walletType = state.draft.walletType,
                    openingBalanceMinor = openingMinor,
                    icon = state.draft.walletType.defaultIcon,
                    color = state.draft.walletType.defaultColor,
                    isActive = true
                )
            }

            when (result) {
                is WalletSaveResult.Success -> {
                    val savedDraft = state.draft.copy(
                        hasStarted = true,
                        currentStep = OnboardingStep.SAVINGS,
                        createdWalletId = result.walletId,
                        walletName = trimmedName,
                        walletOpeningBalanceRupees = openingRupees.takeIf { it > 0L }?.toString()
                            ?: state.draft.walletOpeningBalanceRupees,
                        walletSkipped = false
                    )
                    if (!state.isReplayingFromSettings) {
                        onboardingProgressStore.mutateDraft { savedDraft }
                    }
                    _uiState.update {
                        it.copy(
                            isSavingStep = false,
                            currentStep = OnboardingStep.SAVINGS,
                            draft = savedDraft,
                            inlineError = null
                        )
                    }
                }
                is WalletSaveResult.ValidationError -> {
                    _uiState.update { it.copy(isSavingStep = false, inlineError = result.message) }
                }
                is WalletSaveResult.DuplicateIdError, WalletSaveResult.NotFound -> {
                    _uiState.update {
                        it.copy(
                            isSavingStep = false,
                            inlineError = "Unable to update wallet setup. Please retry."
                        )
                    }
                }
            }
        }
    }

    fun skipWalletStep() {
        _uiState.update { state ->
            val nextDraft = state.draft.copy(
                hasStarted = true,
                currentStep = OnboardingStep.SAVINGS,
                walletSkipped = true
            )
            state.copy(
                currentStep = OnboardingStep.SAVINGS,
                draft = nextDraft,
                inlineError = null
            )
        }
        persistDraftAsync {
            it.copy(hasStarted = true, currentStep = OnboardingStep.SAVINGS, walletSkipped = true)
        }
    }

    // Screen 6 — Savings Setup
    fun onSavingsGoalNameChanged(name: String) {
        _uiState.update { state ->
            state.copy(
                draft = state.draft.copy(savingsGoalName = name, savingsSkipped = false),
                inlineError = null
            )
        }
        persistDraftAsync { it.copy(savingsGoalName = name, savingsSkipped = false) }
    }

    fun onSavingsGoalTargetChanged(raw: String) {
        val filtered = raw.filter { it.isDigit() }.take(10)
        _uiState.update { state ->
            state.copy(
                draft = state.draft.copy(savingsGoalTargetRupees = filtered, savingsSkipped = false),
                inlineError = null
            )
        }
        persistDraftAsync { it.copy(savingsGoalTargetRupees = filtered, savingsSkipped = false) }
    }

    fun onSavingsGoalDeadlineSelected(millis: Long?) {
        _uiState.update { state ->
            state.copy(
                draft = state.draft.copy(savingsGoalDeadlineMillis = millis, savingsSkipped = false),
                inlineError = null
            )
        }
        persistDraftAsync { it.copy(savingsGoalDeadlineMillis = millis, savingsSkipped = false) }
    }

    fun onSavingsAutoAllocationEnabledChanged(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                draft = state.draft.copy(
                    savingsAutoAllocationEnabled = enabled,
                    savingsConfiguredInOnboarding = true,
                    savingsSkipped = false
                ),
                inlineError = null
            )
        }
        persistDraftAsync {
            it.copy(
                savingsAutoAllocationEnabled = enabled,
                savingsConfiguredInOnboarding = true,
                savingsSkipped = false
            )
        }
    }

    fun onSavingsAllocationModeSelected(mode: SavingsAllocationMode) {
        _uiState.update { state ->
            state.copy(
                draft = state.draft.copy(
                    savingsAllocationMode = mode,
                    savingsConfiguredInOnboarding = true,
                    savingsSkipped = false
                ),
                inlineError = null
            )
        }
        persistDraftAsync {
            it.copy(
                savingsAllocationMode = mode,
                savingsConfiguredInOnboarding = true,
                savingsSkipped = false
            )
        }
    }

    fun onSavingsCalculationMethodSelected(method: SavingsCalculationMethod) {
        _uiState.update { state ->
            state.copy(
                draft = state.draft.copy(
                    savingsCalculationMethod = method,
                    savingsConfiguredInOnboarding = true,
                    savingsSkipped = false
                ),
                inlineError = null
            )
        }
        persistDraftAsync {
            it.copy(
                savingsCalculationMethod = method,
                savingsConfiguredInOnboarding = true,
                savingsSkipped = false
            )
        }
    }

    fun onSavingsPercentageChanged(raw: String) {
        val filtered = raw.filter { it.isDigit() }.take(3)
        _uiState.update { state ->
            state.copy(
                draft = state.draft.copy(
                    savingsPercentage = filtered,
                    savingsConfiguredInOnboarding = true,
                    savingsSkipped = false
                ),
                inlineError = null
            )
        }
        persistDraftAsync {
            it.copy(
                savingsPercentage = filtered,
                savingsConfiguredInOnboarding = true,
                savingsSkipped = false
            )
        }
    }

    fun onSavingsFixedRupeesChanged(raw: String) {
        val filtered = raw.filter { it.isDigit() }.take(10)
        _uiState.update { state ->
            state.copy(
                draft = state.draft.copy(
                    savingsFixedRupees = filtered,
                    savingsConfiguredInOnboarding = true,
                    savingsSkipped = false
                ),
                inlineError = null
            )
        }
        persistDraftAsync {
            it.copy(
                savingsFixedRupees = filtered,
                savingsConfiguredInOnboarding = true,
                savingsSkipped = false
            )
        }
    }

    fun saveSavingsAndContinue() {
        val state = _uiState.value
        val strings = OnboardingStrings.forLanguage(state.language)
        val draft = state.draft

        val goalName = draft.savingsGoalName.trim()
        val goalTargetRaw = draft.savingsGoalTargetRupees.trim()
        val hasGoalInput = goalName.isNotEmpty() || goalTargetRaw.isNotEmpty()

        if (hasGoalInput) {
            if (goalName.isEmpty()) {
                _uiState.update { it.copy(inlineError = strings.errGoalNameRequired) }
                return
            }
            val targetRupees = goalTargetRaw.toLongOrNull() ?: 0L
            if (targetRupees <= 0L) {
                _uiState.update { it.copy(inlineError = strings.errGoalTargetPositive) }
                return
            }
        }

        val pct = draft.savingsPercentage.toIntOrNull() ?: 0
        val fixed = draft.savingsFixedRupees.toLongOrNull() ?: 0L
        if (draft.savingsAutoAllocationEnabled) {
            if (draft.savingsCalculationMethod == SavingsCalculationMethod.PERCENTAGE && pct !in 1..100) {
                _uiState.update { it.copy(inlineError = strings.errSavingsPercentageRange) }
                return
            }
            if (draft.savingsCalculationMethod == SavingsCalculationMethod.FIXED_AMOUNT && fixed <= 0L) {
                _uiState.update { it.copy(inlineError = strings.errSavingsFixedPositive) }
                return
            }
        }

        if (!hasGoalInput && !draft.savingsConfiguredInOnboarding) {
            skipSavingsStep()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingStep = true, inlineError = null) }
            var savedGoalId = draft.createdGoalId

            if (hasGoalInput) {
                val targetRupees = goalTargetRaw.toLong()
                val existingGoalStillPresent = savedGoalId?.let { id ->
                    savingsRepository.observeGoalById(id).first() != null
                } ?: false

                val goalResult = if (savedGoalId != null && existingGoalStillPresent) {
                    savingsRepository.updateGoal(
                        goalId = savedGoalId,
                        name = goalName,
                        targetAmountRupees = targetRupees,
                        deadlineMillis = draft.savingsGoalDeadlineMillis,
                        icon = SavingsGoalIcon.SAVINGS,
                        color = WalletColor.EMERALD,
                        description = null
                    )
                } else {
                    savingsRepository.createGoal(
                        name = goalName,
                        targetAmountRupees = targetRupees,
                        deadlineMillis = draft.savingsGoalDeadlineMillis,
                        icon = SavingsGoalIcon.SAVINGS,
                        color = WalletColor.EMERALD,
                        description = null
                    )
                }
                when (goalResult) {
                    is GoalActionResult.Success -> savedGoalId = goalResult.goalId
                    is GoalActionResult.ValidationError -> {
                        _uiState.update { it.copy(isSavingStep = false, inlineError = goalResult.message) }
                        return@launch
                    }
                    GoalActionResult.NotFound -> {
                        _uiState.update { it.copy(isSavingStep = false, inlineError = "Goal could not be saved.") }
                        return@launch
                    }
                }
            }

            if (draft.savingsConfiguredInOnboarding || draft.savingsAutoAllocationEnabled) {
                val targetScope = if (savedGoalId != null) {
                    SavingsTargetScope.GOAL
                } else {
                    SavingsTargetScope.GENERAL
                }
                val ruleResult = savingsRepository.updateAllocationSettings(
                    autoAllocationEnabled = draft.savingsAutoAllocationEnabled,
                    allocationMode = draft.savingsAllocationMode,
                    calculationMethod = draft.savingsCalculationMethod,
                    fixedAmountRupees = fixed.coerceAtLeast(1L),
                    percentage = pct.coerceIn(1, 100),
                    defaultTargetType = targetScope,
                    defaultGoalId = savedGoalId
                )
                if (ruleResult is SavingsActionResult.ValidationError) {
                    _uiState.update { it.copy(isSavingStep = false, inlineError = ruleResult.message) }
                    return@launch
                }
            }

            val nextDraft = draft.copy(
                hasStarted = true,
                currentStep = OnboardingStep.BUDGET,
                createdGoalId = savedGoalId,
                savingsGoalName = goalName,
                savingsSkipped = false
            )
            if (!state.isReplayingFromSettings) {
                onboardingProgressStore.mutateDraft { nextDraft }
            }
            _uiState.update {
                it.copy(
                    isSavingStep = false,
                    currentStep = OnboardingStep.BUDGET,
                    draft = nextDraft,
                    inlineError = null
                )
            }
        }
    }

    fun skipSavingsStep() {
        _uiState.update { state ->
            val nextDraft = state.draft.copy(
                hasStarted = true,
                currentStep = OnboardingStep.BUDGET,
                savingsSkipped = true
            )
            state.copy(
                currentStep = OnboardingStep.BUDGET,
                draft = nextDraft,
                inlineError = null
            )
        }
        persistDraftAsync {
            it.copy(hasStarted = true, currentStep = OnboardingStep.BUDGET, savingsSkipped = true)
        }
    }

    // Screen 7 — Budget Setup
    fun onMonthlyBudgetAmountChanged(raw: String) {
        val filtered = raw.filter { it.isDigit() }.take(10)
        _uiState.update { state ->
            state.copy(
                draft = state.draft.copy(monthlyBudgetAmountRupees = filtered, budgetSkipped = false),
                inlineError = null
            )
        }
        persistDraftAsync { it.copy(monthlyBudgetAmountRupees = filtered, budgetSkipped = false) }
    }

    fun onEnableCategoryBudgetChanged(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                draft = state.draft.copy(enableCategoryBudget = enabled, budgetSkipped = false),
                inlineError = null
            )
        }
        persistDraftAsync { it.copy(enableCategoryBudget = enabled, budgetSkipped = false) }
    }

    fun onCategoryBudgetNameChanged(name: String) {
        _uiState.update { state ->
            state.copy(
                draft = state.draft.copy(categoryBudgetName = name, budgetSkipped = false),
                inlineError = null
            )
        }
        persistDraftAsync { it.copy(categoryBudgetName = name, budgetSkipped = false) }
    }

    fun onCategoryBudgetAmountChanged(raw: String) {
        val filtered = raw.filter { it.isDigit() }.take(10)
        _uiState.update { state ->
            state.copy(
                draft = state.draft.copy(categoryBudgetAmountRupees = filtered, budgetSkipped = false),
                inlineError = null
            )
        }
        persistDraftAsync { it.copy(categoryBudgetAmountRupees = filtered, budgetSkipped = false) }
    }

    fun onToggleBudgetCategory(categoryId: Long) {
        _uiState.update { state ->
            val current = state.draft.selectedBudgetCategoryIds
            val next = if (categoryId in current) current - categoryId else current + categoryId
            val nextDraft = state.draft.copy(
                selectedBudgetCategoryIds = next,
                budgetSkipped = false
            )
            state.copy(draft = nextDraft, inlineError = null)
        }
        persistDraftAsync {
            val current = it.selectedBudgetCategoryIds
            val next = if (categoryId in current) current - categoryId else current + categoryId
            it.copy(selectedBudgetCategoryIds = next, budgetSkipped = false)
        }
    }

    fun onToggleBudgetAlertThreshold(thresholdPercent: Int) {
        _uiState.update { state ->
            val current = state.draft.budgetAlertThresholds
            val next = if (thresholdPercent in current && current.size > 1) {
                current - thresholdPercent
            } else if (thresholdPercent !in current) {
                (current + thresholdPercent).sorted()
            } else {
                current
            }
            state.copy(
                draft = state.draft.copy(
                    budgetAlertThresholds = next,
                    budgetAlertsCustomizedInOnboarding = true,
                    budgetSkipped = false
                ),
                inlineError = null
            )
        }
        persistDraftAsync {
            it.copy(
                budgetAlertThresholds = _uiState.value.draft.budgetAlertThresholds,
                budgetAlertsCustomizedInOnboarding = true,
                budgetSkipped = false
            )
        }
    }

    fun onBudgetExceededAlertsChanged(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                draft = state.draft.copy(
                    budgetExceededAlertsEnabled = enabled,
                    budgetAlertsCustomizedInOnboarding = true,
                    budgetSkipped = false
                ),
                inlineError = null
            )
        }
        persistDraftAsync {
            it.copy(
                budgetExceededAlertsEnabled = enabled,
                budgetAlertsCustomizedInOnboarding = true,
                budgetSkipped = false
            )
        }
    }

    fun saveBudgetAndContinue() {
        val state = _uiState.value
        val strings = OnboardingStrings.forLanguage(state.language)
        val draft = state.draft

        val monthlyRaw = draft.monthlyBudgetAmountRupees.trim()
        val hasMonthly = monthlyRaw.isNotEmpty()
        val monthlyAmount = monthlyRaw.toLongOrNull() ?: 0L
        if (hasMonthly && monthlyAmount <= 0L) {
            _uiState.update { it.copy(inlineError = strings.errBudgetAmountPositive) }
            return
        }

        val hasCategoryBudget = draft.enableCategoryBudget
        val catBudgetAmount = draft.categoryBudgetAmountRupees.trim().toLongOrNull() ?: 0L
        val catBudgetName = draft.categoryBudgetName.trim()
        if (hasCategoryBudget) {
            if (catBudgetName.isEmpty() || catBudgetAmount <= 0L) {
                _uiState.update { it.copy(inlineError = strings.errCategoryBudgetIncomplete) }
                return
            }
            if (draft.selectedBudgetCategoryIds.isEmpty()) {
                _uiState.update { it.copy(inlineError = strings.errCategorySelectionRequired) }
                return
            }
        }

        if (!hasMonthly && !hasCategoryBudget && !draft.budgetAlertsCustomizedInOnboarding) {
            skipBudgetStep()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingStep = true, inlineError = null) }
            val monthStart = DateTimeFormatter.startOfThisMonthLocal()
            var savedOverallId = draft.createdOverallBudgetId
            var savedCategoryId = draft.createdCategoryBudgetId

            if (hasMonthly) {
                val dashboard = budgetRepository.dashboardData.first()
                val existingOverallId = savedOverallId
                    ?.takeIf { id -> dashboard.allSnapshots.any { it.budget.id == id } }
                    ?: dashboard.overallBudget?.budget?.id

                val result = if (existingOverallId != null) {
                    budgetRepository.updateBudget(
                        budgetId = existingOverallId,
                        name = "Monthly Overall Budget",
                        budgetType = BudgetType.OVERALL,
                        amountRupees = monthlyAmount,
                        periodType = BudgetPeriodType.MONTHLY,
                        startDateMillis = monthStart,
                        icon = BudgetIcon.WALLET,
                        color = WalletColor.EMERALD
                    )
                } else {
                    budgetRepository.createBudget(
                        name = "Monthly Overall Budget",
                        budgetType = BudgetType.OVERALL,
                        amountRupees = monthlyAmount,
                        periodType = BudgetPeriodType.MONTHLY,
                        startDateMillis = monthStart,
                        icon = BudgetIcon.WALLET,
                        color = WalletColor.EMERALD
                    )
                }
                when (result) {
                    is BudgetSaveResult.Success -> savedOverallId = result.budgetId
                    is BudgetSaveResult.ValidationError -> {
                        _uiState.update { it.copy(isSavingStep = false, inlineError = result.message) }
                        return@launch
                    }
                    BudgetSaveResult.NotFound -> {
                        _uiState.update { it.copy(isSavingStep = false, inlineError = "Unable to save monthly budget.") }
                        return@launch
                    }
                }
            }

            if (hasCategoryBudget) {
                val allBudgets = budgetRepository.budgets.first()
                val existingCategoryId = savedCategoryId
                    ?.takeIf { id -> allBudgets.any { it.id == id } }
                val result = if (existingCategoryId != null) {
                    budgetRepository.updateBudget(
                        budgetId = existingCategoryId,
                        name = catBudgetName,
                        budgetType = BudgetType.CATEGORY,
                        amountRupees = catBudgetAmount,
                        periodType = BudgetPeriodType.MONTHLY,
                        startDateMillis = monthStart,
                        categoryIds = draft.selectedBudgetCategoryIds,
                        icon = BudgetIcon.PIE_CHART,
                        color = WalletColor.TEAL
                    )
                } else {
                    budgetRepository.createBudget(
                        name = catBudgetName,
                        budgetType = BudgetType.CATEGORY,
                        amountRupees = catBudgetAmount,
                        periodType = BudgetPeriodType.MONTHLY,
                        startDateMillis = monthStart,
                        categoryIds = draft.selectedBudgetCategoryIds,
                        icon = BudgetIcon.PIE_CHART,
                        color = WalletColor.TEAL
                    )
                }
                when (result) {
                    is BudgetSaveResult.Success -> savedCategoryId = result.budgetId
                    is BudgetSaveResult.ValidationError -> {
                        _uiState.update { it.copy(isSavingStep = false, inlineError = result.message) }
                        return@launch
                    }
                    BudgetSaveResult.NotFound -> {
                        _uiState.update { it.copy(isSavingStep = false, inlineError = "Unable to save category budget.") }
                        return@launch
                    }
                }
            }

            if (draft.budgetAlertsCustomizedInOnboarding || hasMonthly || hasCategoryBudget) {
                val existingSettings = budgetRepository.getBudgetSettingsOnce()
                val alertThresholds = draft.budgetAlertThresholds
                    .distinct()
                    .sorted()
                    .map { com.hisabkitab.app.models.BudgetAlertThreshold(it, true) }
                budgetRepository.updateBudgetSettings(
                    defaultRolloverMode = existingSettings.defaultRolloverMode,
                    defaultOverlapMode = existingSettings.defaultOverlapMode,
                    defaultPeriodType = existingSettings.defaultPeriodType,
                    defaultExcludedWalletIds = com.hisabkitab.app.utilities.BudgetCalculator
                        .parseIdCsv(existingSettings.defaultExcludedWalletIdsCsv),
                    alertLevels = alertThresholds,
                    exceededAlertsEnabled = draft.budgetExceededAlertsEnabled,
                    notificationsEnabled = existingSettings.notificationsEnabled
                )
            }

            val nextDraft = draft.copy(
                hasStarted = true,
                currentStep = OnboardingStep.SECURITY,
                createdOverallBudgetId = savedOverallId,
                createdCategoryBudgetId = savedCategoryId,
                budgetSkipped = false
            )
            if (!state.isReplayingFromSettings) {
                onboardingProgressStore.mutateDraft { nextDraft }
            }
            _uiState.update {
                it.copy(
                    isSavingStep = false,
                    currentStep = OnboardingStep.SECURITY,
                    draft = nextDraft,
                    inlineError = null
                )
            }
        }
    }

    fun skipBudgetStep() {
        _uiState.update { state ->
            val nextDraft = state.draft.copy(
                hasStarted = true,
                currentStep = OnboardingStep.SECURITY,
                budgetSkipped = true
            )
            state.copy(
                currentStep = OnboardingStep.SECURITY,
                draft = nextDraft,
                inlineError = null
            )
        }
        persistDraftAsync {
            it.copy(hasStarted = true, currentStep = OnboardingStep.SECURITY, budgetSkipped = true)
        }
    }

    // Screen 8 — Security Setup (PIN kept strictly in memory until hashed by SecurityRepository)
    fun onPinLengthSelected(length: Int) {
        val clamped = length.coerceIn(SecurityConstants.MIN_PIN_LENGTH, SecurityConstants.MAX_PIN_LENGTH)
        _uiState.update { state ->
            state.copy(
                pinForm = state.pinForm.copy(
                    selectedLength = clamped,
                    pinDigits = state.pinForm.pinDigits.take(clamped),
                    confirmPinDigits = state.pinForm.confirmPinDigits.take(clamped)
                ),
                inlineError = null
            )
        }
    }

    fun onPinDigitsChanged(raw: String) {
        val len = _uiState.value.pinForm.selectedLength
        val clean = raw.filter { it.isDigit() }.take(len)
        _uiState.update { state ->
            state.copy(pinForm = state.pinForm.copy(pinDigits = clean), inlineError = null)
        }
    }

    fun onConfirmPinDigitsChanged(raw: String) {
        val len = _uiState.value.pinForm.selectedLength
        val clean = raw.filter { it.isDigit() }.take(len)
        _uiState.update { state ->
            state.copy(pinForm = state.pinForm.copy(confirmPinDigits = clean), inlineError = null)
        }
    }

    fun toggleShowPin() {
        _uiState.update { state ->
            state.copy(pinForm = state.pinForm.copy(showPin = !state.pinForm.showPin))
        }
    }

    fun onEnableFingerprintToggled(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                pinForm = state.pinForm.copy(enableFingerprint = enabled),
                inlineError = null
            )
        }
        // If PIN is already configured on device, apply toggle cleanly right away or on continue
        if (_uiState.value.securityState.isPinConfigured) {
            viewModelScope.launch {
                val res = securityRepository.setFingerprintEnabled(enabled)
                if (res is FingerprintToggleResult.BiometricUnavailable) {
                    _uiState.update { state ->
                        state.copy(
                            pinForm = state.pinForm.copy(enableFingerprint = false),
                            inlineError = OnboardingStrings.forLanguage(state.language).securityFingerprintUnavailable
                        )
                    }
                }
            }
        }
    }

    fun saveSecurityAndContinue() {
        val state = _uiState.value
        val strings = OnboardingStrings.forLanguage(state.language)
        val form = state.pinForm

        // If PIN already exists and user left fields blank, keep existing lock non-destructively
        if (state.securityState.isPinConfigured && form.pinDigits.isEmpty() && form.confirmPinDigits.isEmpty()) {
            moveToStep(OnboardingStep.DASHBOARD)
            return
        }

        // If user entered nothing and didn't enable fingerprint, treat as Skip
        if (!state.securityState.isPinConfigured && form.pinDigits.isEmpty() && form.confirmPinDigits.isEmpty()) {
            skipSecurityStep()
            return
        }

        if (form.pinDigits.length != form.selectedLength || !form.pinDigits.all { it.isDigit() }) {
            _uiState.update {
                it.copy(inlineError = strings.errPinLengthMismatch(form.selectedLength))
            }
            return
        }
        if (form.pinDigits != form.confirmPinDigits) {
            _uiState.update { it.copy(inlineError = strings.errPinConfirmMismatch) }
            return
        }

        val pinChars = form.pinDigits.toCharArray()
        val confirmChars = form.confirmPinDigits.toCharArray()
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingStep = true, inlineError = null) }
            val setupResult = securityRepository.setupPin(pinChars, confirmChars)
            pinChars.fill('\u0000')
            confirmChars.fill('\u0000')

            when (setupResult) {
                is com.hisabkitab.app.models.PinSetupResult.Success -> {
                    if (form.enableFingerprint && state.biometricCapability == BiometricCapabilityStatus.AVAILABLE) {
                        securityRepository.setFingerprintEnabled(true)
                    }
                    val nextDraft = state.draft.copy(
                        hasStarted = true,
                        currentStep = OnboardingStep.DASHBOARD,
                        securityConfiguredInOnboarding = true,
                        securitySkipped = false
                    )
                    if (!state.isReplayingFromSettings) {
                        onboardingProgressStore.mutateDraft { nextDraft }
                    }
                    _uiState.update {
                        it.copy(
                            isSavingStep = false,
                            currentStep = OnboardingStep.DASHBOARD,
                            draft = nextDraft,
                            pinForm = form.copy(pinDigits = "", confirmPinDigits = "", showPin = false),
                            inlineError = null
                        )
                    }
                }
                is com.hisabkitab.app.models.PinSetupResult.ValidationError -> {
                    _uiState.update { it.copy(isSavingStep = false, inlineError = setupResult.message) }
                }
                com.hisabkitab.app.models.PinSetupResult.MismatchError -> {
                    _uiState.update {
                        it.copy(isSavingStep = false, inlineError = strings.errPinConfirmMismatch)
                    }
                }
            }
        }
    }

    fun skipSecurityStep() {
        _uiState.update { state ->
            val nextDraft = state.draft.copy(
                hasStarted = true,
                currentStep = OnboardingStep.DASHBOARD,
                securitySkipped = !state.securityState.isPinConfigured
            )
            state.copy(
                currentStep = OnboardingStep.DASHBOARD,
                draft = nextDraft,
                pinForm = state.pinForm.copy(pinDigits = "", confirmPinDigits = "", showPin = false),
                inlineError = null
            )
        }
        persistDraftAsync {
            it.copy(
                hasStarted = true,
                currentStep = OnboardingStep.DASHBOARD,
                securitySkipped = !_uiState.value.securityState.isPinConfigured
            )
        }
    }

    // Screen 9 — Dashboard Setup
    fun selectDashboardLayout(layoutId: String) {
        _uiState.update { state ->
            state.copy(
                selectedLayoutId = layoutId,
                draft = state.draft.copy(
                    selectedDashboardLayoutId = layoutId,
                    dashboardSkipped = false
                ),
                inlineError = null
            )
        }
        viewModelScope.launch {
            dashboardCustomizationRepository.switchActiveLayout(layoutId)
            if (!_uiState.value.isReplayingFromSettings) {
                onboardingProgressStore.mutateDraft {
                    it.copy(
                        hasStarted = true,
                        selectedDashboardLayoutId = layoutId,
                        dashboardSkipped = false
                    )
                }
            }
        }
    }

    fun saveDashboardAndContinue() {
        val selectedId = _uiState.value.selectedLayoutId
        viewModelScope.launch {
            dashboardCustomizationRepository.switchActiveLayout(selectedId)
            val nextDraft = _uiState.value.draft.copy(
                hasStarted = true,
                currentStep = OnboardingStep.COMPLETION,
                selectedDashboardLayoutId = selectedId,
                dashboardSkipped = false
            )
            if (!_uiState.value.isReplayingFromSettings) {
                onboardingProgressStore.mutateDraft { nextDraft }
            }
            _uiState.update {
                it.copy(
                    currentStep = OnboardingStep.COMPLETION,
                    draft = nextDraft,
                    inlineError = null
                )
            }
        }
    }

    fun skipDashboardStep() {
        _uiState.update { state ->
            val nextDraft = state.draft.copy(
                hasStarted = true,
                currentStep = OnboardingStep.COMPLETION,
                dashboardSkipped = true
            )
            state.copy(
                currentStep = OnboardingStep.COMPLETION,
                draft = nextDraft,
                inlineError = null
            )
        }
        persistDraftAsync {
            it.copy(
                hasStarted = true,
                currentStep = OnboardingStep.COMPLETION,
                dashboardSkipped = true
            )
        }
    }

    // Screen 10 — Completion
    fun finishOnboarding(onCompleted: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingStep = true) }
            settingsRepository.setOnboardingCompleted(true)
            onboardingProgressStore.clearDraft()
            _uiState.update { it.copy(isSavingStep = false) }
            onCompleted()
        }
    }

    private fun moveToStep(step: OnboardingStep) {
        _uiState.update { state ->
            val nextDraft = state.draft.copy(hasStarted = true, currentStep = step)
            state.copy(currentStep = step, draft = nextDraft, inlineError = null)
        }
        persistDraftAsync { it.copy(hasStarted = true, currentStep = step) }
    }

    private fun persistDraftAsync(transform: (OnboardingProgressDraft) -> OnboardingProgressDraft) {
        if (_uiState.value.isReplayingFromSettings) return
        viewModelScope.launch {
            onboardingProgressStore.mutateDraft(transform)
        }
    }
}
