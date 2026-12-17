package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.SavingsActivityEntity
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsGoalIcon
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.repositories.GoalActionResult
import com.hisabkitab.app.repositories.GoalDeleteResult
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.RupeeParseResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SavingsGoalEditorUiState(
    val editingGoalId: Long? = null,
    val name: String = "",
    val targetAmountText: String = "",
    val deadlineMillis: Long? = null,
    val icon: SavingsGoalIcon = SavingsGoalIcon.SAVINGS,
    val color: WalletColor = WalletColor.EMERALD,
    val description: String = "",
    val currency: CurrencyOption = CurrencyOption.PKR,
    val nameError: String? = null,
    val targetAmountError: String? = null,
    val generalError: String? = null,
    val isSaving: Boolean = false,
    val isLoaded: Boolean = false,
    val notFound: Boolean = false
)

class SavingsGoalEditorViewModel(
    private val editingGoalId: Long?,
    private val savingsRepository: SavingsRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SavingsGoalEditorUiState(editingGoalId = editingGoalId)
    )
    val uiState: StateFlow<SavingsGoalEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = settingsRepository.userPreferences.first()
            val currency = CurrencyOption.fromCode(prefs.currencyCode)
            if (editingGoalId == null) {
                _uiState.update { it.copy(currency = currency, isLoaded = true) }
            } else {
                val goal = savingsRepository.observeGoalById(editingGoalId).first()
                if (goal == null) {
                    _uiState.update { it.copy(currency = currency, isLoaded = true, notFound = true) }
                } else {
                    _uiState.update {
                        it.copy(
                            editingGoalId = goal.id,
                            name = goal.name,
                            targetAmountText = goal.targetAmountRupees.toString(),
                            deadlineMillis = goal.deadlineMillis,
                            icon = goal.icon,
                            color = goal.color,
                            description = goal.description.orEmpty(),
                            currency = currency,
                            isLoaded = true
                        )
                    }
                }
            }
        }
    }

    fun onNameChanged(value: String) {
        _uiState.update { it.copy(name = value, nameError = null, generalError = null) }
    }

    fun onTargetAmountChanged(value: String) {
        _uiState.update { it.copy(targetAmountText = value, targetAmountError = null, generalError = null) }
    }

    fun onDeadlineChanged(millis: Long?) {
        _uiState.update {
            it.copy(deadlineMillis = millis?.let { m -> DateTimeFormatter.startOfDayLocal(m) })
        }
    }

    fun onIconSelected(icon: SavingsGoalIcon) {
        _uiState.update { it.copy(icon = icon) }
    }

    fun onColorSelected(color: WalletColor) {
        _uiState.update { it.copy(color = color) }
    }

    fun onDescriptionChanged(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun saveGoal(onSaved: (Long) -> Unit) {
        val current = _uiState.value
        if (current.isSaving) return

        val trimmedName = current.name.trim()
        val nameError = when {
            trimmedName.isEmpty() -> "Goal name cannot be empty."
            trimmedName.length > 50 -> "Goal name must be 50 characters or fewer."
            else -> null
        }

        val amountResult = CurrencyFormatter.parseWholeRupees(
            rawInput = current.targetAmountText,
            requirePositive = true
        )
        val amountError = (amountResult as? RupeeParseResult.Invalid)?.message

        if (nameError != null || amountError != null) {
            _uiState.update { it.copy(nameError = nameError, targetAmountError = amountError) }
            return
        }

        val targetRupees = (amountResult as RupeeParseResult.Valid).rupees
        _uiState.update { it.copy(isSaving = true, generalError = null) }

        viewModelScope.launch {
            val result = if (current.editingGoalId == null) {
                savingsRepository.createGoal(
                    name = trimmedName,
                    targetAmountRupees = targetRupees,
                    deadlineMillis = current.deadlineMillis,
                    icon = current.icon,
                    color = current.color,
                    description = current.description
                )
            } else {
                savingsRepository.updateGoal(
                    goalId = current.editingGoalId,
                    name = trimmedName,
                    targetAmountRupees = targetRupees,
                    deadlineMillis = current.deadlineMillis,
                    icon = current.icon,
                    color = current.color,
                    description = current.description
                )
            }

            when (result) {
                is GoalActionResult.Success -> {
                    _uiState.update { it.copy(isSaving = false) }
                    onSaved(result.goalId)
                }
                is GoalActionResult.ValidationError -> {
                    _uiState.update { it.copy(isSaving = false, generalError = result.message) }
                }
                GoalActionResult.NotFound -> {
                    _uiState.update {
                        it.copy(isSaving = false, generalError = "Savings goal was not found.")
                    }
                }
            }
        }
    }
}

sealed interface SavingsGoalDetailsUiState {
    data object Loading : SavingsGoalDetailsUiState
    data object NotFound : SavingsGoalDetailsUiState
    data class Ready(
        val goal: SavingsGoalEntity,
        val activities: List<SavingsActivityEntity>,
        val currency: CurrencyOption
    ) : SavingsGoalDetailsUiState
}

class SavingsGoalDetailsViewModel(
    private val goalId: Long,
    private val savingsRepository: SavingsRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val _deleteDialogState = MutableStateFlow<GoalDeleteDialogState>(GoalDeleteDialogState.Hidden)
    val deleteDialogState: StateFlow<GoalDeleteDialogState> = _deleteDialogState.asStateFlow()

    val uiState: StateFlow<SavingsGoalDetailsUiState> = combine(
        savingsRepository.observeGoalById(goalId),
        savingsRepository.observeActivitiesForGoal(goalId),
        settingsRepository.userPreferences
    ) { goal, activities, prefs ->
        if (goal == null) {
            SavingsGoalDetailsUiState.NotFound
        } else {
            SavingsGoalDetailsUiState.Ready(
                goal = goal,
                activities = activities,
                currency = CurrencyOption.fromCode(prefs.currencyCode)
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavingsGoalDetailsUiState.Loading
    )

    fun togglePauseResume(goal: SavingsGoalEntity) {
        if (goal.status == SavingsGoalStatus.COMPLETED) return
        val next = if (goal.status == SavingsGoalStatus.PAUSED) {
            SavingsGoalStatus.ACTIVE
        } else {
            SavingsGoalStatus.PAUSED
        }
        viewModelScope.launch {
            savingsRepository.setGoalStatus(goal.id, next)
        }
    }

    fun markCompleted() {
        viewModelScope.launch {
            savingsRepository.setGoalStatus(goalId, SavingsGoalStatus.COMPLETED)
        }
    }

    fun requestDelete(goal: SavingsGoalEntity) {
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

    fun dismissDeleteDialog() {
        _deleteDialogState.value = GoalDeleteDialogState.Hidden
    }

    fun confirmDelete(onDeleted: () -> Unit) {
        val current = _deleteDialogState.value
        val releaseAllocated = current is GoalDeleteDialogState.ConfirmReleaseAndDelete
        if (current is GoalDeleteDialogState.Hidden) return

        viewModelScope.launch {
            when (savingsRepository.deleteGoalSafely(goalId, releaseAllocated)) {
                GoalDeleteResult.Deleted -> {
                    _deleteDialogState.value = GoalDeleteDialogState.Hidden
                    onDeleted()
                }
                is GoalDeleteResult.BlockedHasAllocatedFunds -> {
                    // Handled through dialog state
                }
                GoalDeleteResult.NotFound -> {
                    _deleteDialogState.value = GoalDeleteDialogState.Hidden
                    onDeleted()
                }
            }
        }
    }
}
