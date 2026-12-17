package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.repositories.BudgetActionResult
import com.hisabkitab.app.repositories.BudgetDashboardData
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.utilities.BudgetProgressSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BudgetsDashboardUiState(
    val dashboard: BudgetDashboardData = BudgetDashboardData(),
    val currency: CurrencyOption = CurrencyOption.PKR,
    val isLoaded: Boolean = false,
    val actionMessage: String? = null,
    val actionError: String? = null
)

class BudgetsDashboardViewModel(
    private val budgetRepository: BudgetRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    private val _actionError = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            budgetRepository.reconcilePeriodsAndEvaluateAlerts()
        }
    }

    val uiState: StateFlow<BudgetsDashboardUiState> = combine(
        budgetRepository.dashboardData,
        settingsRepository.userPreferences,
        _actionMessage,
        _actionError
    ) { dashboard, prefs, message, error ->
        BudgetsDashboardUiState(
            dashboard = dashboard,
            currency = CurrencyOption.fromCode(prefs.currencyCode),
            isLoaded = true,
            actionMessage = message,
            actionError = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetsDashboardUiState()
    )

    fun refreshBudgets() {
        viewModelScope.launch {
            budgetRepository.reconcilePeriodsAndEvaluateAlerts()
        }
    }

    fun markAllAlertsRead() {
        viewModelScope.launch {
            budgetRepository.markAllAlertsRead()
        }
    }

    fun markAlertRead(alertId: Long) {
        viewModelScope.launch {
            budgetRepository.markAlertRead(alertId)
        }
    }

    fun togglePauseResume(budgetId: Long, currentStatus: BudgetStatus) {
        val targetStatus = if (currentStatus == BudgetStatus.PAUSED) {
            BudgetStatus.ACTIVE
        } else {
            BudgetStatus.PAUSED
        }
        viewModelScope.launch {
            when (val res = budgetRepository.setBudgetStatus(budgetId, targetStatus)) {
                is BudgetActionResult.Success -> _actionMessage.value = res.message
                is BudgetActionResult.ValidationError -> _actionError.value = res.message
                BudgetActionResult.NotFound -> _actionError.value = "Budget not found."
            }
        }
    }

    fun deleteBudget(budgetId: Long) {
        viewModelScope.launch {
            when (val res = budgetRepository.deleteBudgetSafely(budgetId)) {
                is BudgetActionResult.Success -> _actionMessage.value = res.message
                is BudgetActionResult.ValidationError -> _actionError.value = res.message
                BudgetActionResult.NotFound -> _actionError.value = "Budget not found."
            }
        }
    }

    fun clearActionFeedback() {
        _actionMessage.value = null
        _actionError.value = null
    }
}

enum class BudgetStatusFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed")
}

enum class BudgetTypeFilter(val label: String) {
    ALL("All Types"),
    OVERALL("Overall"),
    CATEGORY("Category"),
    CUSTOM("Custom")
}

data class BudgetListUiState(
    val allSnapshots: List<BudgetProgressSnapshot> = emptyList(),
    val filteredSnapshots: List<BudgetProgressSnapshot> = emptyList(),
    val statusFilter: BudgetStatusFilter = BudgetStatusFilter.ACTIVE,
    val typeFilter: BudgetTypeFilter = BudgetTypeFilter.ALL,
    val searchQuery: String = "",
    val currency: CurrencyOption = CurrencyOption.PKR,
    val isLoaded: Boolean = false,
    val actionMessage: String? = null,
    val actionError: String? = null
)

class BudgetListViewModel(
    private val budgetRepository: BudgetRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val _statusFilter = MutableStateFlow(BudgetStatusFilter.ALL)
    private val _typeFilter = MutableStateFlow(BudgetTypeFilter.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _actionMessage = MutableStateFlow<String?>(null)
    private val _actionError = MutableStateFlow<String?>(null)

    private data class FilterTuple(
        val status: BudgetStatusFilter,
        val type: BudgetTypeFilter,
        val query: String,
        val message: String?,
        val error: String?
    )

    val uiState: StateFlow<BudgetListUiState> = combine(
        budgetRepository.dashboardData,
        settingsRepository.userPreferences,
        combine(_statusFilter, _typeFilter, _searchQuery, _actionMessage, _actionError) { s, t, q, m, e ->
            FilterTuple(s, t, q, m, e)
        }
    ) { dashboard, prefs, filters ->
        val filtered = dashboard.allSnapshots.filter { snap ->
            val matchesStatus = when (filters.status) {
                BudgetStatusFilter.ALL -> true
                BudgetStatusFilter.ACTIVE -> snap.budget.status == BudgetStatus.ACTIVE
                BudgetStatusFilter.PAUSED -> snap.budget.status == BudgetStatus.PAUSED
                BudgetStatusFilter.COMPLETED -> snap.budget.status == BudgetStatus.COMPLETED
            }
            val matchesType = when (filters.type) {
                BudgetTypeFilter.ALL -> true
                BudgetTypeFilter.OVERALL -> snap.budget.budgetType == BudgetType.OVERALL
                BudgetTypeFilter.CATEGORY -> snap.budget.budgetType == BudgetType.CATEGORY
                BudgetTypeFilter.CUSTOM -> snap.budget.budgetType == BudgetType.CUSTOM
            }
            val q = filters.query.trim()
            val matchesSearch = q.isEmpty() ||
                snap.budget.name.contains(q, ignoreCase = true) ||
                (snap.budget.description?.contains(q, ignoreCase = true) == true)
            matchesStatus && matchesType && matchesSearch
        }

        BudgetListUiState(
            allSnapshots = dashboard.allSnapshots,
            filteredSnapshots = filtered,
            statusFilter = filters.status,
            typeFilter = filters.type,
            searchQuery = filters.query,
            currency = CurrencyOption.fromCode(prefs.currencyCode),
            isLoaded = true,
            actionMessage = filters.message,
            actionError = filters.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetListUiState()
    )

    fun onStatusFilterSelected(filter: BudgetStatusFilter) {
        _statusFilter.update { filter }
    }

    fun onTypeFilterSelected(filter: BudgetTypeFilter) {
        _typeFilter.update { filter }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.update { query }
    }

    fun setBudgetStatus(budgetId: Long, status: BudgetStatus) {
        viewModelScope.launch {
            when (val res = budgetRepository.setBudgetStatus(budgetId, status)) {
                is BudgetActionResult.Success -> _actionMessage.value = res.message
                is BudgetActionResult.ValidationError -> _actionError.value = res.message
                BudgetActionResult.NotFound -> _actionError.value = "Budget not found."
            }
        }
    }

    fun deleteBudget(budgetId: Long) {
        viewModelScope.launch {
            when (val res = budgetRepository.deleteBudgetSafely(budgetId)) {
                is BudgetActionResult.Success -> _actionMessage.value = res.message
                is BudgetActionResult.ValidationError -> _actionError.value = res.message
                BudgetActionResult.NotFound -> _actionError.value = "Budget not found."
            }
        }
    }

    fun clearActionFeedback() {
        _actionMessage.value = null
        _actionError.value = null
    }
}
