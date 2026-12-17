package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.SavingsActivityEntity
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.GoalDeleteResult
import com.hisabkitab.app.repositories.SavingsActionResult
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.RupeeParseResult
import com.hisabkitab.app.utilities.SavingsOverviewSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface GoalDeleteDialogState {
    data object Hidden : GoalDeleteDialogState
    data class ConfirmEmpty(val goalId: Long, val goalName: String) : GoalDeleteDialogState
    data class ConfirmReleaseAndDelete(
        val goalId: Long,
        val goalName: String,
        val allocatedRupees: Long
    ) : GoalDeleteDialogState
}

data class SavingsDashboardUiState(
    val summary: SavingsOverviewSummary = SavingsOverviewSummary(),
    val savingsWallets: List<WalletEntity> = emptyList(),
    val activeGoals: List<SavingsGoalEntity> = emptyList(),
    val pausedGoals: List<SavingsGoalEntity> = emptyList(),
    val completedGoals: List<SavingsGoalEntity> = emptyList(),
    val recentActivities: List<SavingsActivityEntity> = emptyList(),
    val settings: SavingsSettingsEntity = SavingsSettingsEntity(),
    val currency: CurrencyOption = CurrencyOption.PKR,
    val targetError: String? = null,
    val statusMessage: String? = null,
    val isLoading: Boolean = true
)

class SavingsViewModel(
    private val savingsRepository: SavingsRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val _targetError = MutableStateFlow<String?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _deleteDialogState = MutableStateFlow<GoalDeleteDialogState>(GoalDeleteDialogState.Hidden)
    val deleteDialogState: StateFlow<GoalDeleteDialogState> = _deleteDialogState.asStateFlow()

    val uiState: StateFlow<SavingsDashboardUiState> = combine(
        combine(
            savingsRepository.overviewSummary,
            savingsRepository.allWallets,
            savingsRepository.goals
        ) { summary, wallets, goals ->
            Triple(summary, wallets, goals)
        },
        combine(
            savingsRepository.observeRecentActivities(limit = 5),
            savingsRepository.savingsSettings,
            settingsRepository.userPreferences
        ) { activities, settings, prefs ->
            Triple(activities, settings, prefs)
        },
        _targetError,
        _statusMessage
    ) { firstTriple, secondTriple, targetError, statusMsg ->
        val summary = firstTriple.first
        val savingsWallets = firstTriple.second.filter { it.walletType == WalletType.SAVINGS_WALLET }
        val goals = firstTriple.third
        val activities = secondTriple.first
        val settings = secondTriple.second
        val prefs = secondTriple.third

        SavingsDashboardUiState(
            summary = summary,
            savingsWallets = savingsWallets,
            activeGoals = goals.filter { it.status == SavingsGoalStatus.ACTIVE },
            pausedGoals = goals.filter { it.status == SavingsGoalStatus.PAUSED },
            completedGoals = goals.filter { it.status == SavingsGoalStatus.COMPLETED },
            recentActivities = activities,
            settings = settings,
            currency = CurrencyOption.fromCode(prefs.currencyCode),
            targetError = targetError,
            statusMessage = statusMsg,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavingsDashboardUiState(isLoading = true)
    )

    fun ensureDefaultSavingsWallet() {
        viewModelScope.launch {
            val wallet = savingsRepository.ensureSavingsWalletExists()
            _statusMessage.value = "${wallet.name} is ready for savings."
        }
    }

    fun clearTargetError() {
        _targetError.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun updateOverallTarget(rawInput: String, onSaved: () -> Unit) {
        val parsed = CurrencyFormatter.parseWholeRupees(rawInput, requirePositive = false)
        if (parsed is RupeeParseResult.Invalid) {
            _targetError.value = parsed.message
            return
        }
        val amount = (parsed as RupeeParseResult.Valid).rupees
        viewModelScope.launch {
            when (val res = savingsRepository.updateOverallTarget(amount)) {
                is SavingsActionResult.Success -> {
                    _targetError.value = null
                    _statusMessage.value = res.message
                    onSaved()
                }
                is SavingsActionResult.ValidationError -> _targetError.value = res.message
                SavingsActionResult.NotFound -> Unit
            }
        }
    }

    fun togglePauseResumeGoal(goal: SavingsGoalEntity) {
        if (goal.status == SavingsGoalStatus.COMPLETED) return
        val nextStatus = if (goal.status == SavingsGoalStatus.PAUSED) {
            SavingsGoalStatus.ACTIVE
        } else {
            SavingsGoalStatus.PAUSED
        }
        viewModelScope.launch {
            savingsRepository.setGoalStatus(goal.id, nextStatus)
        }
    }

    fun markGoalCompleted(goalId: Long) {
        viewModelScope.launch {
            savingsRepository.setGoalStatus(goalId, SavingsGoalStatus.COMPLETED)
        }
    }

    fun requestDeleteGoal(goal: SavingsGoalEntity) {
        _deleteDialogState.value = if (goal.savedAmountRupees > 0L) {
            GoalDeleteDialogState.ConfirmReleaseAndDelete(
                goalId = goal.id,
                goalName = goal.name,
                allocatedRupees = goal.savedAmountRupees
            )
        } else {
            GoalDeleteDialogState.ConfirmEmpty(goalId = goal.id, goalName = goal.name)
        }
    }

    fun dismissDeleteGoalDialog() {
        _deleteDialogState.value = GoalDeleteDialogState.Hidden
    }

    fun confirmDeleteGoal() {
        val current = _deleteDialogState.value
        val (goalId, releaseAllocated) = when (current) {
            GoalDeleteDialogState.Hidden -> return
            is GoalDeleteDialogState.ConfirmEmpty -> current.goalId to false
            is GoalDeleteDialogState.ConfirmReleaseAndDelete -> current.goalId to true
        }
        viewModelScope.launch {
            when (val result = savingsRepository.deleteGoalSafely(goalId, releaseAllocated)) {
                GoalDeleteResult.Deleted -> {
                    _deleteDialogState.value = GoalDeleteDialogState.Hidden
                    _statusMessage.value = if (releaseAllocated) {
                        "Goal deleted and allocated funds moved back to General Savings."
                    } else {
                        "Savings goal deleted."
                    }
                }
                is GoalDeleteResult.BlockedHasAllocatedFunds -> {
                    _deleteDialogState.update {
                        GoalDeleteDialogState.ConfirmReleaseAndDelete(
                            goalId = goalId,
                            goalName = (current as? GoalDeleteDialogState.ConfirmEmpty)?.goalName ?: "Goal",
                            allocatedRupees = result.allocatedRupees
                        )
                    }
                }
                GoalDeleteResult.NotFound -> {
                    _deleteDialogState.value = GoalDeleteDialogState.Hidden
                }
            }
        }
    }
}
