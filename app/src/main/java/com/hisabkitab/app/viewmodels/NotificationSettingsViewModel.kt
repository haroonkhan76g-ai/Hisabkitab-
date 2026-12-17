package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.NotificationHistoryEntry
import com.hisabkitab.app.models.NotificationPreferences
import com.hisabkitab.app.models.NotificationSystemStatus
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.FinancialReminderRepository
import com.hisabkitab.app.repositories.RecurringRepository
import com.hisabkitab.app.settings.NotificationPreferencesSource
import com.hisabkitab.app.utilities.HisabKitabNotificationCenter
import com.hisabkitab.app.utilities.NotificationStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotificationSettingsUiState(
    val preferences: NotificationPreferences = NotificationPreferences(),
    val systemStatus: NotificationSystemStatus? = null,
    val history: List<NotificationHistoryEntry> = emptyList(),
    val feedbackMessage: String? = null
)

class NotificationSettingsViewModel(
    private val preferencesSource: NotificationPreferencesSource,
    private val financialReminderRepository: FinancialReminderRepository,
    private val notificationCenter: HisabKitabNotificationCenter,
    private val budgetRepository: BudgetRepository? = null,
    private val recurringRepository: RecurringRepository? = null
) : ViewModel() {

    private val _systemStatus = MutableStateFlow(
        notificationCenter.inspectSystemStatus(preferencesSource.currentSnapshot())
    )
    private val _feedback = MutableStateFlow<String?>(null)

    val uiState: StateFlow<NotificationSettingsUiState> = combine(
        preferencesSource.preferences,
        _systemStatus,
        financialReminderRepository.notificationHistory,
        _feedback
    ) { prefs, status, history, feedback ->
        NotificationSettingsUiState(
            preferences = prefs,
            systemStatus = status,
            history = history,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotificationSettingsUiState(
            preferences = preferencesSource.currentSnapshot(),
            systemStatus = _systemStatus.value
        )
    )

    fun refreshSystemStatus() {
        val currentPrefs = preferencesSource.currentSnapshot()
        _systemStatus.value = notificationCenter.inspectSystemStatus(currentPrefs)
    }

    fun setAllNotificationsEnabled(enabled: Boolean) = updatePrefsAndSync(
        syncBudget = true,
        syncRecurring = true
    ) {
        it.copy(allNotificationsEnabled = enabled)
    }

    fun setBudgetAlertsEnabled(enabled: Boolean) = updatePrefsAndSync(
        syncBudget = true
    ) { it.copy(budgetAlertsEnabled = enabled) }

    fun setRecurringRemindersEnabled(enabled: Boolean) = updatePrefsAndSync(
        syncRecurring = true
    ) { it.copy(recurringRemindersEnabled = enabled) }

    fun setFinancialRemindersEnabled(enabled: Boolean) = updatePrefsAndSync {
        it.copy(financialRemindersEnabled = enabled)
    }

    fun setSecurityNotificationsEnabled(enabled: Boolean) = updatePrefsAndSync {
        it.copy(securityNotificationsEnabled = enabled)
    }

    fun setSoundEnabled(enabled: Boolean) = updatePrefsAndSync(
        syncRecurring = true
    ) { it.copy(soundEnabled = enabled) }

    fun setVibrationEnabled(enabled: Boolean) = updatePrefsAndSync {
        it.copy(vibrationEnabled = enabled)
    }

    fun setHideSensitiveContent(hide: Boolean) = updatePrefsAndSync {
        it.copy(hideSensitiveContent = hide)
    }

    fun setCatchUpMissedReminders(catchUp: Boolean) = updatePrefsAndSync(
        syncRecurring = true
    ) { it.copy(catchUpMissedReminders = catchUp) }

    fun setDefaultSnoozeMinutes(minutes: Int) = updatePrefsAndSync {
        it.copy(defaultSnoozeMinutes = minutes.coerceIn(1, 10_080))
    }

    fun setDefaultReminderTime(hour: Int, minute: Int) = updatePrefsAndSync(
        syncRecurring = true
    ) {
        it.copy(
            defaultReminderHour = hour.coerceIn(0, 23),
            defaultReminderMinute = minute.coerceIn(0, 59)
        )
    }

    fun setLanguage(language: ReportLanguage) = updatePrefsAndSync(
        syncRecurring = true
    ) { it.copy(preferredLanguage = language) }

    fun toggleLanguage() = viewModelScope.launch {
        val next = if (preferencesSource.currentSnapshot().preferredLanguage == ReportLanguage.ENGLISH) {
            ReportLanguage.URDU
        } else {
            ReportLanguage.ENGLISH
        }
        setLanguage(next)
    }

    fun clearHistory() = viewModelScope.launch {
        financialReminderRepository.clearNotificationHistory()
        val lang = preferencesSource.currentSnapshot().preferredLanguage
        _feedback.value = if (lang == ReportLanguage.URDU) {
            "اطلاعات کا ریکارڈ صاف کر دیا گیا۔"
        } else {
            "Notification delivery history cleared."
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun updatePrefsAndSync(
        syncBudget: Boolean = false,
        syncRecurring: Boolean = false,
        transform: (NotificationPreferences) -> NotificationPreferences
    ) {
        viewModelScope.launch {
            var latest = preferencesSource.currentSnapshot()
            preferencesSource.update { cur ->
                val next = transform(cur)
                latest = next
                next
            }
            notificationCenter.ensureStandardizedChannels(latest)
            _systemStatus.value = notificationCenter.inspectSystemStatus(latest)

            if (syncBudget || !latest.allNotificationsEnabled) {
                budgetRepository?.let { repo ->
                    val cfg = repo.getBudgetSettingsOnce()
                    val effectiveBudget = latest.allNotificationsEnabled && latest.budgetAlertsEnabled
                    if (cfg.notificationsEnabled != effectiveBudget) {
                        repo.updateBudgetSettings(
                            defaultRolloverMode = cfg.defaultRolloverMode,
                            defaultOverlapMode = cfg.defaultOverlapMode,
                            defaultPeriodType = cfg.defaultPeriodType,
                            defaultExcludedWalletIds = com.hisabkitab.app.utilities.BudgetCalculator.parseIdCsv(cfg.defaultExcludedWalletIdsCsv),
                            alertLevels = com.hisabkitab.app.models.BudgetAlertThreshold.parseCsv(cfg.alertLevelsCsv),
                            exceededAlertsEnabled = cfg.exceededAlertsEnabled,
                            notificationsEnabled = effectiveBudget
                        )
                    }
                }
            }

            if (syncRecurring || !latest.allNotificationsEnabled) {
                recurringRepository?.let { repo ->
                    val cfg = repo.settings.first()
                    val effectiveRecurring = latest.allNotificationsEnabled && latest.recurringRemindersEnabled
                    repo.updateSettings(
                        notificationsEnabled = effectiveRecurring,
                        defaultReminderHour = latest.defaultReminderHour,
                        defaultReminderMinute = latest.defaultReminderMinute,
                        soundEnabled = latest.soundEnabled,
                        preferredLanguage = latest.preferredLanguage,
                        catchUpAllMissed = latest.catchUpMissedReminders
                    )
                    if (!effectiveRecurring && cfg.notificationsEnabled) {
                        // Already synced cleanly
                    }
                }
            }

            _feedback.value = NotificationStrings.forLanguage(latest.preferredLanguage).savedToast
        }
    }
}
