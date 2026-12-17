package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.NotificationPreferences
import com.hisabkitab.app.models.NotificationSystemStatus
import com.hisabkitab.app.models.PocketMoneyAllocationMode
import com.hisabkitab.app.models.PocketMoneyCalculationMethod
import com.hisabkitab.app.models.PocketMoneySettingsEntity
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.models.RecurringSettingsEntity
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.SavingsAllocationMode
import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.SavingsTargetScope
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.PocketMoneyActionResult
import com.hisabkitab.app.repositories.PocketMoneyRepository
import com.hisabkitab.app.repositories.RecurringRepository
import com.hisabkitab.app.repositories.SavingsActionResult
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.settings.AppearanceMode
import com.hisabkitab.app.settings.DateFormatPreference
import com.hisabkitab.app.settings.InterfaceDensityPreference
import com.hisabkitab.app.settings.NotificationPreferencesSource
import com.hisabkitab.app.settings.TextSizePreference
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.BudgetCalculator
import com.hisabkitab.app.utilities.HisabKitabNotificationCenter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val selectedCurrency: CurrencyOption = CurrencyOption.PKR,
    val biometricCapability: BiometricCapabilityStatus = BiometricCapabilityStatus.UNAVAILABLE,
    val savingsSettings: SavingsSettingsEntity = SavingsSettingsEntity(),
    val activeGoals: List<SavingsGoalEntity> = emptyList(),
    val savingsAllocationError: String? = null,
    val savingsAllocationSavedMessage: String? = null,
    val pocketMoneySettings: PocketMoneySettingsEntity = PocketMoneySettingsEntity(),
    val activePocketMoneySubWallets: List<PocketMoneySubWalletEntity> = emptyList(),
    val pocketMoneyAllocationError: String? = null,
    val pocketMoneyAllocationSavedMessage: String? = null,
    val recurringSettings: RecurringSettingsEntity = RecurringSettingsEntity(),
    val recurringSavedMessage: String? = null,
    val notificationPreferences: NotificationPreferences = NotificationPreferences(),
    val notificationSystemStatus: NotificationSystemStatus? = null
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val biometricHelper: BiometricCapabilityChecker,
    private val savingsRepository: SavingsRepository? = null,
    private val pocketMoneyRepository: PocketMoneyRepository? = null,
    private val recurringRepository: RecurringRepository? = null,
    private val notificationPreferencesSource: NotificationPreferencesSource? = null,
    private val notificationCenter: HisabKitabNotificationCenter? = null,
    private val budgetRepository: BudgetRepository? = null
) : ViewModel() {

    private val _savingsError = MutableStateFlow<String?>(null)
    private val _savingsSavedMessage = MutableStateFlow<String?>(null)
    private val _pmError = MutableStateFlow<String?>(null)
    private val _pmSavedMessage = MutableStateFlow<String?>(null)
    private val _recurringSavedMessage = MutableStateFlow<String?>(null)
    private val _notifStatusTick = MutableStateFlow(0)

    private val savingsFlow = combine(
        savingsRepository?.savingsSettings ?: flowOf(SavingsSettingsEntity()),
        savingsRepository?.goals ?: flowOf(emptyList()),
        _savingsError,
        _savingsSavedMessage
    ) { savingsSettings, goals, error, savedMsg ->
        SavingsSettingsSlice(
            savingsSettings = savingsSettings,
            activeGoals = goals.filter { it.status == SavingsGoalStatus.ACTIVE },
            error = error,
            savedMessage = savedMsg
        )
    }

    private val pocketMoneyFlow = combine(
        pocketMoneyRepository?.settings ?: flowOf(PocketMoneySettingsEntity()),
        pocketMoneyRepository?.activeSubWallets ?: flowOf(emptyList()),
        _pmError,
        _pmSavedMessage
    ) { pmSettings, activeSubs, error, savedMsg ->
        PocketMoneySettingsSlice(
            settings = pmSettings,
            activeSubWallets = activeSubs,
            error = error,
            savedMessage = savedMsg
        )
    }

    private val recurringFlow = combine(
        recurringRepository?.settings ?: flowOf(RecurringSettingsEntity()),
        _recurringSavedMessage
    ) { recSettings, savedMsg ->
        recSettings to savedMsg
    }

    private val notifFlow = combine(
        notificationPreferencesSource?.preferences ?: flowOf(NotificationPreferences()),
        _notifStatusTick
    ) { notifPrefs, _ ->
        notifPrefs to notificationCenter?.inspectSystemStatus(notifPrefs)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.userPreferences,
        savingsFlow,
        pocketMoneyFlow,
        recurringFlow,
        notifFlow
    ) { prefs, savingsSlice, pmSlice, recurringPair, notifPair ->
        SettingsUiState(
            preferences = prefs,
            selectedCurrency = CurrencyOption.fromCode(prefs.currencyCode),
            biometricCapability = biometricHelper.checkCapability(),
            savingsSettings = savingsSlice.savingsSettings,
            activeGoals = savingsSlice.activeGoals,
            savingsAllocationError = savingsSlice.error,
            savingsAllocationSavedMessage = savingsSlice.savedMessage,
            pocketMoneySettings = pmSlice.settings,
            activePocketMoneySubWallets = pmSlice.activeSubWallets,
            pocketMoneyAllocationError = pmSlice.error,
            pocketMoneyAllocationSavedMessage = pmSlice.savedMessage,
            recurringSettings = recurringPair.first,
            recurringSavedMessage = recurringPair.second,
            notificationPreferences = notifPair.first,
            notificationSystemStatus = notifPair.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(
            biometricCapability = biometricHelper.checkCapability()
        )
    )

    fun refreshNotificationSystemStatus() {
        _notifStatusTick.value = _notifStatusTick.value + 1
    }

    fun setAllNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            var latest: NotificationPreferences? = null
            notificationPreferencesSource?.update { cur ->
                cur.copy(allNotificationsEnabled = enabled).also { latest = it }
            }
            val effectivePrefs = latest ?: notificationPreferencesSource?.currentSnapshot()
            if (effectivePrefs != null) {
                notificationCenter?.ensureStandardizedChannels(effectivePrefs)
                budgetRepository?.let { repo ->
                    val cfg = repo.getBudgetSettingsOnce()
                    val effectiveBudget = effectivePrefs.allNotificationsEnabled && effectivePrefs.budgetAlertsEnabled
                    if (cfg.notificationsEnabled != effectiveBudget) {
                        repo.updateBudgetSettings(
                            defaultRolloverMode = cfg.defaultRolloverMode,
                            defaultOverlapMode = cfg.defaultOverlapMode,
                            defaultPeriodType = cfg.defaultPeriodType,
                            defaultExcludedWalletIds = BudgetCalculator.parseIdCsv(cfg.defaultExcludedWalletIdsCsv),
                            alertLevels = com.hisabkitab.app.models.BudgetAlertThreshold.parseCsv(cfg.alertLevelsCsv),
                            exceededAlertsEnabled = cfg.exceededAlertsEnabled,
                            notificationsEnabled = effectiveBudget
                        )
                    }
                }
                recurringRepository?.let { repo ->
                    val effectiveRecurring = effectivePrefs.allNotificationsEnabled && effectivePrefs.recurringRemindersEnabled
                    repo.updateSettings(
                        notificationsEnabled = effectiveRecurring,
                        defaultReminderHour = effectivePrefs.defaultReminderHour,
                        defaultReminderMinute = effectivePrefs.defaultReminderMinute,
                        soundEnabled = effectivePrefs.soundEnabled,
                        preferredLanguage = effectivePrefs.preferredLanguage,
                        catchUpAllMissed = effectivePrefs.catchUpMissedReminders
                    )
                }
            }
            _notifStatusTick.value = _notifStatusTick.value + 1
        }
    }

    fun setNotificationPrivacyEnabled(hideSensitive: Boolean) {
        viewModelScope.launch {
            notificationPreferencesSource?.update { it.copy(hideSensitiveContent = hideSensitive) }
            _notifStatusTick.value = _notifStatusTick.value + 1
        }
    }

    fun updateThemePreference(themePreference: ThemePreference) {
        viewModelScope.launch {
            settingsRepository.setThemePreference(themePreference)
        }
    }

    fun updateAppearanceMode(mode: AppearanceMode) {
        viewModelScope.launch {
            settingsRepository.setAppearanceMode(mode)
        }
    }

    fun updateTextSizePreference(textSize: TextSizePreference) {
        viewModelScope.launch {
            settingsRepository.setTextSizePreference(textSize)
        }
    }

    fun updateInterfaceDensity(density: InterfaceDensityPreference) {
        viewModelScope.launch {
            settingsRepository.setInterfaceDensity(density)
        }
    }

    fun updateReducedAnimations(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setReducedAnimations(enabled)
        }
    }

    fun updateCurrency(currencyOption: CurrencyOption) {
        viewModelScope.launch {
            settingsRepository.setCurrencyCode(currencyOption.code)
        }
    }

    fun updateDateFormatPreference(dateFormat: DateFormatPreference) {
        viewModelScope.launch {
            settingsRepository.setDateFormatPreference(dateFormat)
        }
    }

    fun setBiometricPreference(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setBiometricLockEnabled(enabled)
        }
    }

    fun updateFinancialYearStartMonth(month: Int) {
        viewModelScope.launch {
            settingsRepository.setFinancialYearStartMonth(month)
        }
    }

    fun updateSavingsAllocationSettings(
        autoAllocationEnabled: Boolean,
        allocationMode: SavingsAllocationMode,
        calculationMethod: SavingsCalculationMethod,
        fixedAmountRupees: Long,
        percentage: Int,
        defaultTargetType: SavingsTargetScope,
        defaultGoalId: Long?
    ) {
        val repo = savingsRepository ?: return
        viewModelScope.launch {
            _savingsError.value = null
            _savingsSavedMessage.value = null
            when (
                val res = repo.updateAllocationSettings(
                    autoAllocationEnabled = autoAllocationEnabled,
                    allocationMode = allocationMode,
                    calculationMethod = calculationMethod,
                    fixedAmountRupees = fixedAmountRupees,
                    percentage = percentage,
                    defaultTargetType = defaultTargetType,
                    defaultGoalId = defaultGoalId
                )
            ) {
                is SavingsActionResult.Success -> _savingsSavedMessage.value = res.message
                is SavingsActionResult.ValidationError -> _savingsError.value = res.message
                SavingsActionResult.NotFound -> Unit
            }
        }
    }

    fun clearSavingsFeedback() {
        _savingsError.value = null
        _savingsSavedMessage.value = null
    }

    fun updatePocketMoneyAllocationSettings(
        autoAllocationEnabled: Boolean,
        allocationMode: PocketMoneyAllocationMode,
        calculationMethod: PocketMoneyCalculationMethod,
        fixedAmountRupees: Long,
        percentage: Int,
        defaultTargetScope: PocketMoneyTargetScope,
        defaultSubWalletId: Long?
    ) {
        val repo = pocketMoneyRepository ?: return
        viewModelScope.launch {
            _pmError.value = null
            _pmSavedMessage.value = null
            when (
                val res = repo.updateAutoAllocationSettings(
                    autoAllocationEnabled = autoAllocationEnabled,
                    allocationMode = allocationMode,
                    calculationMethod = calculationMethod,
                    fixedAmountRupees = fixedAmountRupees,
                    percentage = percentage,
                    defaultTargetScope = defaultTargetScope,
                    defaultSubWalletId = defaultSubWalletId
                )
            ) {
                is PocketMoneyActionResult.Success -> _pmSavedMessage.value = res.message
                is PocketMoneyActionResult.ValidationError -> _pmError.value = res.message
                PocketMoneyActionResult.NotFound -> Unit
            }
        }
    }

    fun clearPocketMoneyFeedback() {
        _pmError.value = null
        _pmSavedMessage.value = null
    }

    fun updateRecurringSettings(
        notificationsEnabled: Boolean,
        defaultReminderHour: Int,
        defaultReminderMinute: Int,
        soundEnabled: Boolean,
        preferredLanguage: ReportLanguage,
        catchUpAllMissed: Boolean
    ) {
        val repo = recurringRepository ?: return
        viewModelScope.launch {
            _recurringSavedMessage.value = null
            repo.updateSettings(
                notificationsEnabled = notificationsEnabled,
                defaultReminderHour = defaultReminderHour,
                defaultReminderMinute = defaultReminderMinute,
                soundEnabled = soundEnabled,
                preferredLanguage = preferredLanguage,
                catchUpAllMissed = catchUpAllMissed
            )
            notificationPreferencesSource?.update { prefs ->
                prefs.copy(
                    recurringRemindersEnabled = notificationsEnabled,
                    soundEnabled = soundEnabled,
                    preferredLanguage = preferredLanguage,
                    catchUpMissedReminders = catchUpAllMissed,
                    defaultReminderHour = defaultReminderHour.coerceIn(0, 23),
                    defaultReminderMinute = defaultReminderMinute.coerceIn(0, 59)
                )
            }
            _recurringSavedMessage.value = "Recurring reminder preferences saved."
        }
    }

    fun clearRecurringFeedback() {
        _recurringSavedMessage.value = null
    }

    private data class SavingsSettingsSlice(
        val savingsSettings: SavingsSettingsEntity,
        val activeGoals: List<SavingsGoalEntity>,
        val error: String?,
        val savedMessage: String?
    )

    private data class PocketMoneySettingsSlice(
        val settings: PocketMoneySettingsEntity,
        val activeSubWallets: List<PocketMoneySubWalletEntity>,
        val error: String?,
        val savedMessage: String?
    )
}
