package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.SavingsActivityEntity
import com.hisabkitab.app.models.SavingsActivityType
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.repositories.SavingsHistoryFilterCriteria
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class SavingsHistoryUiState(
    val criteria: SavingsHistoryFilterCriteria = SavingsHistoryFilterCriteria(),
    val activities: List<SavingsActivityEntity> = emptyList(),
    val goals: List<SavingsGoalEntity> = emptyList(),
    val totalAddedRupees: Long = 0L,
    val totalWithdrawnOrReversedRupees: Long = 0L,
    val currency: CurrencyOption = CurrencyOption.PKR,
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class SavingsHistoryViewModel(
    private val savingsRepository: SavingsRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val filterCriteria = MutableStateFlow(SavingsHistoryFilterCriteria())

    private val filteredActivitiesFlow = filterCriteria.flatMapLatest { criteria ->
        savingsRepository.observeFilteredActivities(criteria)
    }

    val uiState: StateFlow<SavingsHistoryUiState> = combine(
        filterCriteria,
        filteredActivitiesFlow,
        savingsRepository.goals,
        settingsRepository.userPreferences
    ) { criteria, activities, goals, prefs ->
        val totalAdded = activities
            .filter {
                it.activityType == SavingsActivityType.MANUAL_CONTRIBUTION ||
                    it.activityType == SavingsActivityType.AUTO_ALLOCATION
            }
            .sumOf { it.amountRupees }
        val totalOut = activities
            .filter {
                it.activityType == SavingsActivityType.WITHDRAWAL ||
                    it.activityType == SavingsActivityType.ALLOCATION_REVERSAL
            }
            .sumOf { it.amountRupees }

        SavingsHistoryUiState(
            criteria = criteria,
            activities = activities,
            goals = goals,
            totalAddedRupees = totalAdded,
            totalWithdrawnOrReversedRupees = totalOut,
            currency = CurrencyOption.fromCode(prefs.currencyCode),
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavingsHistoryUiState(isLoading = true)
    )

    fun onSearchQueryChanged(query: String) {
        filterCriteria.update { it.copy(searchQuery = query) }
    }

    fun onActivityTypeChanged(type: SavingsActivityType?) {
        filterCriteria.update { it.copy(activityType = type) }
    }

    fun onGoalFilterChanged(goalId: Long?) {
        filterCriteria.update { it.copy(goalId = goalId) }
    }

    fun onDateRangeChanged(startMillis: Long?, endMillis: Long?) {
        filterCriteria.update {
            it.copy(startDateMillis = startMillis, endDateMillis = endMillis)
        }
    }

    fun clearAllFilters() {
        filterCriteria.value = SavingsHistoryFilterCriteria()
    }
}
