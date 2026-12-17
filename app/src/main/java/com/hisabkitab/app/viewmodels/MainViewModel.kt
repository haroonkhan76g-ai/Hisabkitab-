package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.repositories.FinancialReminderRepository
import com.hisabkitab.app.repositories.RecurringRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.HisabKitabNotificationCenter
import com.hisabkitab.app.workers.FinancialReminderWorkScheduler
import com.hisabkitab.app.workers.RecurringWorkScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface MainUiState {
    data object Loading : MainUiState
    data class Ready(val preferences: UserPreferences) : MainUiState
}

class MainViewModel(
    settingsRepository: SettingsRepository,
    transactionRepository: TransactionRepository? = null,
    recurringRepository: RecurringRepository? = null,
    recurringWorkScheduler: RecurringWorkScheduler? = null,
    financialReminderRepository: FinancialReminderRepository? = null,
    financialReminderWorkScheduler: FinancialReminderWorkScheduler? = null,
    notificationCenter: HisabKitabNotificationCenter? = null
) : ViewModel() {

    init {
        if (transactionRepository != null ||
            recurringRepository != null ||
            financialReminderRepository != null ||
            notificationCenter != null
        ) {
            viewModelScope.launch {
                notificationCenter?.ensureStandardizedChannels()
                transactionRepository?.cleanupStaleDeletedTransactions()
                recurringWorkScheduler?.ensurePeriodicSyncScheduled()
                recurringRepository?.reconcileDueSchedules()
                if (recurringRepository != null && recurringWorkScheduler != null) {
                    val nextDelay = recurringRepository.computeNextWakeupDelayMillis()
                    recurringWorkScheduler.syncNextTrigger(nextDelay)
                }
                financialReminderWorkScheduler?.ensurePeriodicSyncScheduled()
                financialReminderRepository?.reconcileDueReminders()
                if (financialReminderRepository != null && financialReminderWorkScheduler != null) {
                    val reminderDelay = financialReminderRepository.computeNextWakeupDelayMillis()
                    financialReminderWorkScheduler.syncNextTrigger(reminderDelay)
                }
            }
        }
    }

    val uiState: StateFlow<MainUiState> = settingsRepository.userPreferences
        .map<UserPreferences, MainUiState> { prefs -> MainUiState.Ready(prefs) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MainUiState.Loading
        )
}
