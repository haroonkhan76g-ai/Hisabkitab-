package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.BudgetAlertThreshold
import com.hisabkitab.app.models.BudgetIcon
import com.hisabkitab.app.models.BudgetOverlapMode
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetRolloverMode
import com.hisabkitab.app.models.BudgetSettingsEntity
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.repositories.BudgetActionResult
import com.hisabkitab.app.repositories.BudgetDetailsData
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.BudgetSaveResult
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.settings.NotificationPreferencesSource
import com.hisabkitab.app.utilities.BudgetCalculator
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

data class BudgetDetailsUiState(
    val details: BudgetDetailsData? = null,
    val currency: CurrencyOption = CurrencyOption.PKR,
    val isLoaded: Boolean = false,
    val notFound: Boolean = false,
    val actionMessage: String? = null,
    val actionError: String? = null
)

class BudgetDetailsViewModel(
    private val budgetId: Long,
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

    val uiState: StateFlow<BudgetDetailsUiState> = combine(
        budgetRepository.observeBudgetDetails(budgetId),
        settingsRepository.userPreferences,
        _actionMessage,
        _actionError
    ) { details, prefs, message, error ->
        BudgetDetailsUiState(
            details = details,
            currency = CurrencyOption.fromCode(prefs.currencyCode),
            isLoaded = true,
            notFound = details == null,
            actionMessage = message,
            actionError = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetDetailsUiState()
    )

    fun setStatus(status: BudgetStatus) {
        viewModelScope.launch {
            when (val res = budgetRepository.setBudgetStatus(budgetId, status)) {
                is BudgetActionResult.Success -> _actionMessage.value = res.message
                is BudgetActionResult.ValidationError -> _actionError.value = res.message
                BudgetActionResult.NotFound -> _actionError.value = "Budget not found."
            }
        }
    }

    fun deleteBudget(onDeleted: () -> Unit) {
        viewModelScope.launch {
            when (val res = budgetRepository.deleteBudgetSafely(budgetId)) {
                is BudgetActionResult.Success -> onDeleted()
                is BudgetActionResult.ValidationError -> _actionError.value = res.message
                BudgetActionResult.NotFound -> _actionError.value = "Budget not found."
            }
        }
    }

    fun reassignExpenseToBudget(transactionId: Long, targetBudgetId: Long) {
        viewModelScope.launch {
            when (val res = budgetRepository.assignExpenseToCustomBudget(transactionId, targetBudgetId)) {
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

data class AddEditBudgetUiState(
    val editingBudgetId: Long? = null,
    val budgetType: BudgetType = BudgetType.CATEGORY,
    val name: String = "",
    val amountText: String = "",
    val periodType: BudgetPeriodType = BudgetPeriodType.MONTHLY,
    val startDateMillis: Long = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis()),
    val endDateMillis: Long? = null,
    val selectedCategoryIds: Set<Long> = emptySet(),
    val excludedWalletIds: Set<Long> = emptySet(),
    val rolloverMode: BudgetRolloverMode = BudgetRolloverMode.RESET,
    val overlapMode: BudgetOverlapMode = BudgetOverlapMode.COUNT_EVERY_MATCHING,
    val useFinancialYearForYearly: Boolean = true,
    val icon: BudgetIcon = BudgetIcon.PIE_CHART,
    val color: WalletColor = WalletColor.EMERALD,
    val description: String = "",
    val availableCategories: List<CategoryEntity> = emptyList(),
    val availableWallets: List<WalletEntity> = emptyList(),
    val currency: CurrencyOption = CurrencyOption.PKR,
    val financialYearStartMonth: Int = 1,
    val nameError: String? = null,
    val amountError: String? = null,
    val categoryError: String? = null,
    val dateError: String? = null,
    val generalError: String? = null,
    val isSaving: Boolean = false,
    val isLoaded: Boolean = false,
    val notFound: Boolean = false
)

class AddEditBudgetViewModel(
    private val editingBudgetId: Long?,
    initialBudgetType: BudgetType = BudgetType.CATEGORY,
    private val budgetRepository: BudgetRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private var nameCustomizedByUser = false

    private val _uiState = MutableStateFlow(
        AddEditBudgetUiState(
            editingBudgetId = editingBudgetId,
            budgetType = initialBudgetType,
            icon = defaultIconForType(initialBudgetType)
        )
    )
    val uiState: StateFlow<AddEditBudgetUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val allExpenseCategories = budgetRepository.getAllExpenseCategories()
            val wallets = budgetRepository.getAllWalletsOnce()
            val prefs = settingsRepository.userPreferences.first()
            val settings = budgetRepository.getBudgetSettingsOnce()
            val currency = CurrencyOption.fromCode(prefs.currencyCode)

            if (editingBudgetId != null) {
                val existing = budgetRepository.getBudgetById(editingBudgetId)
                if (existing == null) {
                    _uiState.update {
                        it.copy(currency = currency, isLoaded = true, notFound = true)
                    }
                    return@launch
                }
                val selectedIds = BudgetCalculator.parseIdCsv(existing.categoryIdsCsv)
                val visibleCategories = allExpenseCategories.filter { it.isActive || it.id in selectedIds }
                nameCustomizedByUser = true
                _uiState.update {
                    it.copy(
                        editingBudgetId = existing.id,
                        budgetType = existing.budgetType,
                        name = existing.name,
                        amountText = existing.amountRupees.toString(),
                        periodType = existing.periodType,
                        startDateMillis = existing.startDateMillis,
                        endDateMillis = existing.endDateMillis,
                        selectedCategoryIds = selectedIds,
                        excludedWalletIds = BudgetCalculator.parseIdCsv(existing.excludedWalletIdsCsv),
                        rolloverMode = existing.rolloverMode,
                        overlapMode = existing.overlapMode,
                        useFinancialYearForYearly = existing.useFinancialYearForYearly,
                        icon = existing.icon,
                        color = existing.color,
                        description = existing.description.orEmpty(),
                        availableCategories = visibleCategories,
                        availableWallets = wallets,
                        currency = currency,
                        financialYearStartMonth = prefs.financialYearStartMonth,
                        isLoaded = true
                    )
                }
            } else {
                val categories = allExpenseCategories.filter { it.isActive }
                val defaultExcluded = BudgetCalculator.parseIdCsv(settings.defaultExcludedWalletIdsCsv)
                val initialCategoryIds = if (initialBudgetType == BudgetType.CATEGORY) {
                    categories.firstOrNull()?.let { setOf(it.id) } ?: emptySet()
                } else {
                    emptySet()
                }
                val suggestedName = when (initialBudgetType) {
                    BudgetType.OVERALL -> "Monthly Overall Budget"
                    BudgetType.CATEGORY -> categories.firstOrNull()?.name.orEmpty()
                    BudgetType.CUSTOM -> ""
                }
                val suggestedIcon = when (initialBudgetType) {
                    BudgetType.OVERALL -> BudgetIcon.WALLET
                    BudgetType.CATEGORY -> iconForCategoryName(categories.firstOrNull()?.name)
                    BudgetType.CUSTOM -> BudgetIcon.STAR
                }
                _uiState.update {
                    it.copy(
                        name = suggestedName,
                        periodType = settings.defaultPeriodType,
                        rolloverMode = settings.defaultRolloverMode,
                        overlapMode = settings.defaultOverlapMode,
                        excludedWalletIds = defaultExcluded,
                        selectedCategoryIds = initialCategoryIds,
                        icon = suggestedIcon,
                        availableCategories = categories,
                        availableWallets = wallets,
                        currency = currency,
                        financialYearStartMonth = prefs.financialYearStartMonth,
                        isLoaded = true
                    )
                }
            }
        }
    }

    fun onBudgetTypeSelected(type: BudgetType) {
        if (_uiState.value.editingBudgetId != null) return
        val current = _uiState.value
        val nextCategories = when (type) {
            BudgetType.OVERALL -> emptySet()
            BudgetType.CATEGORY -> current.availableCategories.firstOrNull()?.let { setOf(it.id) } ?: emptySet()
            BudgetType.CUSTOM -> current.selectedCategoryIds
        }
        val nextName = if (!nameCustomizedByUser || current.name.isBlank()) {
            when (type) {
                BudgetType.OVERALL -> "Overall Budget"
                BudgetType.CATEGORY -> current.availableCategories.firstOrNull()?.name.orEmpty()
                BudgetType.CUSTOM -> ""
            }
        } else {
            current.name
        }
        _uiState.update {
            it.copy(
                budgetType = type,
                name = nextName,
                selectedCategoryIds = nextCategories,
                icon = defaultIconForType(type),
                categoryError = null,
                generalError = null
            )
        }
    }

    fun onNameChanged(value: String) {
        nameCustomizedByUser = value.isNotBlank()
        _uiState.update { it.copy(name = value, nameError = null, generalError = null) }
    }

    fun onAmountChanged(value: String) {
        _uiState.update { it.copy(amountText = value, amountError = null, generalError = null) }
    }

    fun onPeriodTypeSelected(periodType: BudgetPeriodType) {
        val current = _uiState.value
        val nextEnd = if (periodType == BudgetPeriodType.CUSTOM_RANGE) {
            current.endDateMillis ?: current.startDateMillis
        } else {
            null
        }
        _uiState.update {
            it.copy(periodType = periodType, endDateMillis = nextEnd, dateError = null, generalError = null)
        }
    }

    fun onStartDateSelected(localMillis: Long) {
        val normalized = DateTimeFormatter.startOfDayLocal(localMillis)
        _uiState.update {
            it.copy(startDateMillis = normalized, dateError = null, generalError = null)
        }
    }

    fun onEndDateSelected(localMillis: Long) {
        val normalized = DateTimeFormatter.startOfDayLocal(localMillis)
        _uiState.update {
            it.copy(endDateMillis = normalized, dateError = null, generalError = null)
        }
    }

    fun onToggleCategory(categoryId: Long) {
        val current = _uiState.value
        val categoryObj = current.availableCategories.firstOrNull { it.id == categoryId }
        val nextSelected = if (current.budgetType == BudgetType.CATEGORY) {
            setOf(categoryId)
        } else {
            if (categoryId in current.selectedCategoryIds) {
                current.selectedCategoryIds - categoryId
            } else {
                current.selectedCategoryIds + categoryId
            }
        }
        val nextName = if (current.budgetType == BudgetType.CATEGORY &&
            (!nameCustomizedByUser || current.name.isBlank()) &&
            categoryObj != null
        ) {
            categoryObj.name
        } else {
            current.name
        }
        val nextIcon = if (current.budgetType == BudgetType.CATEGORY && categoryObj != null) {
            iconForCategoryName(categoryObj.name)
        } else {
            current.icon
        }

        _uiState.update {
            it.copy(
                selectedCategoryIds = nextSelected,
                name = nextName,
                icon = nextIcon,
                categoryError = null,
                generalError = null
            )
        }
    }

    fun onToggleExcludedWallet(walletId: Long) {
        _uiState.update { state ->
            val updated = if (walletId in state.excludedWalletIds) {
                state.excludedWalletIds - walletId
            } else {
                state.excludedWalletIds + walletId
            }
            state.copy(excludedWalletIds = updated, generalError = null)
        }
    }

    fun onRolloverModeSelected(mode: BudgetRolloverMode) {
        _uiState.update { it.copy(rolloverMode = mode, generalError = null) }
    }

    fun onOverlapModeSelected(mode: BudgetOverlapMode) {
        _uiState.update { it.copy(overlapMode = mode, generalError = null) }
    }

    fun onUseFinancialYearChanged(enabled: Boolean) {
        _uiState.update { it.copy(useFinancialYearForYearly = enabled) }
    }

    fun onIconSelected(icon: BudgetIcon) {
        _uiState.update { it.copy(icon = icon) }
    }

    fun onColorSelected(color: WalletColor) {
        _uiState.update { it.copy(color = color) }
    }

    fun onDescriptionChanged(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun saveBudget(onSaved: (Long) -> Unit) {
        val current = _uiState.value
        if (current.isSaving) return

        val trimmedName = current.name.trim()
        val nameError = when {
            trimmedName.isEmpty() -> "Enter a budget name."
            trimmedName.length > 50 -> "Budget name must be 50 characters or fewer."
            else -> null
        }

        val amountResult = CurrencyFormatter.parseWholeRupees(current.amountText, requirePositive = true)
        val amountError = (amountResult as? RupeeParseResult.Invalid)?.message

        val categoryError = if (current.budgetType != BudgetType.OVERALL && current.selectedCategoryIds.isEmpty()) {
            "Select at least one expense category."
        } else {
            null
        }

        val dateError = if (current.periodType == BudgetPeriodType.CUSTOM_RANGE) {
            val end = current.endDateMillis
            if (end == null) {
                "Select an end date."
            } else if (DateTimeFormatter.startOfDayLocal(end) < DateTimeFormatter.startOfDayLocal(current.startDateMillis)) {
                "End date cannot be earlier than start date."
            } else {
                null
            }
        } else {
            null
        }

        if (nameError != null || amountError != null || categoryError != null || dateError != null) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    amountError = amountError,
                    categoryError = categoryError,
                    dateError = dateError
                )
            }
            return
        }

        val amountRupees = (amountResult as RupeeParseResult.Valid).rupees
        _uiState.update { it.copy(isSaving = true, generalError = null) }

        viewModelScope.launch {
            val result = if (current.editingBudgetId == null) {
                budgetRepository.createBudget(
                    name = trimmedName,
                    budgetType = current.budgetType,
                    amountRupees = amountRupees,
                    periodType = current.periodType,
                    startDateMillis = current.startDateMillis,
                    endDateMillis = current.endDateMillis,
                    categoryIds = current.selectedCategoryIds,
                    excludedWalletIds = current.excludedWalletIds,
                    rolloverMode = current.rolloverMode,
                    overlapMode = current.overlapMode,
                    useFinancialYearForYearly = current.useFinancialYearForYearly,
                    icon = current.icon,
                    color = current.color,
                    description = current.description
                )
            } else {
                budgetRepository.updateBudget(
                    budgetId = current.editingBudgetId,
                    name = trimmedName,
                    budgetType = current.budgetType,
                    amountRupees = amountRupees,
                    periodType = current.periodType,
                    startDateMillis = current.startDateMillis,
                    endDateMillis = current.endDateMillis,
                    categoryIds = current.selectedCategoryIds,
                    excludedWalletIds = current.excludedWalletIds,
                    rolloverMode = current.rolloverMode,
                    overlapMode = current.overlapMode,
                    useFinancialYearForYearly = current.useFinancialYearForYearly,
                    icon = current.icon,
                    color = current.color,
                    description = current.description
                )
            }

            when (result) {
                is BudgetSaveResult.Success -> {
                    _uiState.update { it.copy(isSaving = false) }
                    onSaved(result.budgetId)
                }
                is BudgetSaveResult.ValidationError -> {
                    _uiState.update { it.copy(isSaving = false, generalError = result.message) }
                }
                BudgetSaveResult.NotFound -> {
                    _uiState.update { it.copy(isSaving = false, generalError = "Budget was not found.") }
                }
            }
        }
    }

    private fun defaultIconForType(type: BudgetType): BudgetIcon = when (type) {
        BudgetType.OVERALL -> BudgetIcon.WALLET
        BudgetType.CATEGORY -> BudgetIcon.PIE_CHART
        BudgetType.CUSTOM -> BudgetIcon.STAR
    }

    private fun iconForCategoryName(name: String?): BudgetIcon {
        val lower = name?.lowercase().orEmpty()
        return when {
            "food" in lower || "grocer" in lower -> BudgetIcon.GROCERIES
            "bill" in lower || "utilit" in lower -> BudgetIcon.BILLS
            "transport" in lower || "fuel" in lower -> BudgetIcon.TRANSPORT
            "rent" in lower || "hous" in lower -> BudgetIcon.HOME
            "health" in lower || "pharmac" in lower -> BudgetIcon.HEALTH
            "shop" in lower || "cloth" in lower -> BudgetIcon.SHOPPING
            "educat" in lower -> BudgetIcon.EDUCATION
            "dining" in lower || "tea" in lower -> BudgetIcon.DINING
            "entertain" in lower -> BudgetIcon.ENTERTAINMENT
            "personal" in lower -> BudgetIcon.PERSONAL_CARE
            else -> BudgetIcon.PIE_CHART
        }
    }
}

data class BudgetSettingsUiState(
    val settings: BudgetSettingsEntity = BudgetSettingsEntity(),
    val alertLevels: List<BudgetAlertThreshold> = BudgetAlertThreshold.DEFAULT_THRESHOLDS,
    val excludedWalletIds: Set<Long> = emptySet(),
    val availableWallets: List<WalletEntity> = emptyList(),
    val financialYearStartMonth: Int = 1,
    val newThresholdInput: String = "",
    val isSaving: Boolean = false,
    val isLoaded: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

class BudgetSettingsViewModel(
    private val budgetRepository: BudgetRepository,
    private val settingsRepository: SettingsRepository,
    private val notificationPreferencesSource: NotificationPreferencesSource? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(BudgetSettingsUiState())
    val uiState: StateFlow<BudgetSettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val wallets = budgetRepository.getAllWalletsOnce()
            val settings = budgetRepository.getBudgetSettingsOnce()
            val prefs = settingsRepository.userPreferences.first()
            _uiState.update {
                it.copy(
                    settings = settings,
                    alertLevels = BudgetAlertThreshold.parseCsv(settings.alertLevelsCsv),
                    excludedWalletIds = BudgetCalculator.parseIdCsv(settings.defaultExcludedWalletIdsCsv),
                    availableWallets = wallets,
                    financialYearStartMonth = prefs.financialYearStartMonth,
                    isLoaded = true
                )
            }
        }
    }

    fun onDefaultRolloverChanged(mode: BudgetRolloverMode) {
        _uiState.update { it.copy(settings = it.settings.copy(defaultRolloverMode = mode), message = null, error = null) }
    }

    fun onDefaultOverlapChanged(mode: BudgetOverlapMode) {
        _uiState.update { it.copy(settings = it.settings.copy(defaultOverlapMode = mode), message = null, error = null) }
    }

    fun onDefaultPeriodChanged(periodType: BudgetPeriodType) {
        val safePeriod = if (periodType == BudgetPeriodType.CUSTOM_RANGE) BudgetPeriodType.MONTHLY else periodType
        _uiState.update { it.copy(settings = it.settings.copy(defaultPeriodType = safePeriod), message = null, error = null) }
    }

    fun onToggleExcludedWallet(walletId: Long) {
        _uiState.update { state ->
            val updated = if (walletId in state.excludedWalletIds) {
                state.excludedWalletIds - walletId
            } else {
                state.excludedWalletIds + walletId
            }
            state.copy(excludedWalletIds = updated, message = null, error = null)
        }
    }

    fun onToggleAlertLevel(percentage: Int) {
        _uiState.update { state ->
            val updated = state.alertLevels.map {
                if (it.percentage == percentage) it.copy(isEnabled = !it.isEnabled) else it
            }
            state.copy(alertLevels = updated, message = null, error = null)
        }
    }

    fun onRemoveAlertLevel(percentage: Int) {
        _uiState.update { state ->
            if (state.alertLevels.size <= 1) {
                return@update state.copy(error = "Keep at least one alert threshold.")
            }
            state.copy(
                alertLevels = state.alertLevels.filterNot { it.percentage == percentage },
                message = null,
                error = null
            )
        }
    }

    fun onNewThresholdInputChanged(value: String) {
        _uiState.update { it.copy(newThresholdInput = value.filter { ch -> ch.isDigit() }.take(3), error = null) }
    }

    fun onAddAlertLevel() {
        val pct = _uiState.value.newThresholdInput.toIntOrNull()
        if (pct == null || pct !in 1..500) {
            _uiState.update { it.copy(error = "Enter a valid threshold between 1% and 500%.") }
            return
        }
        _uiState.update { state ->
            val merged = (state.alertLevels.filterNot { it.percentage == pct } + BudgetAlertThreshold(pct, true))
                .sortedBy { it.percentage }
            state.copy(alertLevels = merged, newThresholdInput = "", error = null, message = null)
        }
    }

    fun onExceededAlertsToggled(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(exceededAlertsEnabled = enabled), message = null, error = null) }
    }

    fun onNotificationsToggled(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(notificationsEnabled = enabled), message = null, error = null) }
    }

    fun onFinancialYearStartMonthChanged(month: Int) {
        _uiState.update { it.copy(financialYearStartMonth = month.coerceIn(1, 12), message = null, error = null) }
    }

    fun saveSettings() {
        val current = _uiState.value
        if (current.isSaving) return
        _uiState.update { it.copy(isSaving = true, error = null, message = null) }

        viewModelScope.launch {
            settingsRepository.setFinancialYearStartMonth(current.financialYearStartMonth)
            when (
                val res = budgetRepository.updateBudgetSettings(
                    defaultRolloverMode = current.settings.defaultRolloverMode,
                    defaultOverlapMode = current.settings.defaultOverlapMode,
                    defaultPeriodType = current.settings.defaultPeriodType,
                    defaultExcludedWalletIds = current.excludedWalletIds,
                    alertLevels = current.alertLevels,
                    exceededAlertsEnabled = current.settings.exceededAlertsEnabled,
                    notificationsEnabled = current.settings.notificationsEnabled
                )
            ) {
                is BudgetActionResult.Success -> {
                    notificationPreferencesSource?.update { prefs ->
                        prefs.copy(budgetAlertsEnabled = current.settings.notificationsEnabled)
                    }
                    _uiState.update {
                        it.copy(isSaving = false, message = res.message)
                    }
                }
                is BudgetActionResult.ValidationError -> _uiState.update {
                    it.copy(isSaving = false, error = res.message)
                }
                BudgetActionResult.NotFound -> _uiState.update {
                    it.copy(isSaving = false, error = "Unable to update budget settings.")
                }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(message = null, error = null) }
    }
}
