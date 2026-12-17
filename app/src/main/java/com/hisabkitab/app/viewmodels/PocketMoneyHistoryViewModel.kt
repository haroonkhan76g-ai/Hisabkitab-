package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.PocketMoneyActivityEntity
import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.repositories.PocketMoneyActionResult
import com.hisabkitab.app.repositories.PocketMoneyHistoryFilterCriteria
import com.hisabkitab.app.repositories.PocketMoneyRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.PocketMoneyCalculator
import com.hisabkitab.app.utilities.RupeeParseResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PocketMoneyEditActivityDialogState(
    val activity: PocketMoneyActivityEntity,
    val amountText: String,
    val categoryId: Long?,
    val dateMillis: Long,
    val description: String,
    val errorMessage: String? = null,
    val isSaving: Boolean = false
)

data class PocketMoneyHistoryUiState(
    val currency: CurrencyOption = CurrencyOption.PKR,
    val language: ReportLanguage = ReportLanguage.ENGLISH,
    val criteria: PocketMoneyHistoryFilterCriteria = PocketMoneyHistoryFilterCriteria(),
    val activities: List<PocketMoneyActivityEntity> = emptyList(),
    val subWallets: List<PocketMoneySubWalletEntity> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val totalAllocatedRupees: Long = 0L,
    val totalSpentRupees: Long = 0L,
    val totalReturnedRupees: Long = 0L,
    val editDialog: PocketMoneyEditActivityDialogState? = null,
    val pendingDeleteActivity: PocketMoneyActivityEntity? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
    val isLoaded: Boolean = false
)

class PocketMoneyHistoryViewModel(
    private val repository: PocketMoneyRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val _criteria = MutableStateFlow(PocketMoneyHistoryFilterCriteria())
    private val _editDialog = MutableStateFlow<PocketMoneyEditActivityDialogState?>(null)
    private val _pendingDelete = MutableStateFlow<PocketMoneyActivityEntity?>(null)
    private val _feedbackMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    private val repoDataFlow = combine(
        repository.allActivities,
        repository.subWallets,
        repository.expenseCategories,
        repository.settings,
        settingsRepository.userPreferences
    ) { activities, subWallets, categories, settings, prefs ->
        HistoryRepoSlice(
            activities = activities,
            subWallets = subWallets,
            categories = categories,
            language = settings.preferredLanguage,
            currency = CurrencyOption.fromCode(prefs.currencyCode)
        )
    }

    private val dialogStateFlow = combine(
        _editDialog,
        _pendingDelete,
        _feedbackMessage,
        _errorMessage
    ) { edit, deleteTarget, feedback, error ->
        HistoryDialogSlice(edit, deleteTarget, feedback, error)
    }

    val uiState: StateFlow<PocketMoneyHistoryUiState> = combine(
        repoDataFlow,
        _criteria,
        dialogStateFlow
    ) { repo, criteria, dialog ->
        val filtered = PocketMoneyCalculator.filterActivities(
            activities = repo.activities,
            searchQuery = criteria.searchQuery,
            activityType = criteria.activityType,
            subWalletId = criteria.subWalletId,
            mainOnly = criteria.mainOnly,
            startDateMillis = criteria.startDateMillis,
            endDateMillis = criteria.endDateMillis
        )
        val grossAlloc = filtered
            .filter {
                it.activityType == PocketMoneyActivityType.ALLOCATION ||
                    it.activityType == PocketMoneyActivityType.INCOME_ALLOCATION
            }
            .sumOf { it.amountRupees }
        val reversals = filtered
            .filter { it.activityType == PocketMoneyActivityType.ALLOCATION_REVERSAL }
            .sumOf { it.amountRupees }
        val totalAllocated = (grossAlloc - reversals).coerceAtLeast(0L)
        val totalSpent = filtered
            .filter { it.activityType == PocketMoneyActivityType.SPENDING }
            .sumOf { it.amountRupees }
        val totalReturned = filtered
            .filter {
                it.activityType == PocketMoneyActivityType.RETURN_MAIN_TO_AVAILABLE ||
                    it.activityType == PocketMoneyActivityType.RETURN_SUB_TO_AVAILABLE
            }
            .sumOf { it.amountRupees }

        PocketMoneyHistoryUiState(
            currency = repo.currency,
            language = repo.language,
            criteria = criteria,
            activities = filtered,
            subWallets = repo.subWallets,
            expenseCategories = repo.categories,
            totalAllocatedRupees = totalAllocated,
            totalSpentRupees = totalSpent,
            totalReturnedRupees = totalReturned,
            editDialog = dialog.editDialog,
            pendingDeleteActivity = dialog.pendingDelete,
            feedbackMessage = dialog.feedback,
            errorMessage = dialog.error,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PocketMoneyHistoryUiState()
    )

    fun setLanguage(language: ReportLanguage) {
        viewModelScope.launch { repository.setPreferredLanguage(language) }
    }

    fun onSearchQueryChanged(query: String) {
        _criteria.update { it.copy(searchQuery = query) }
    }

    fun onActivityTypeChanged(type: PocketMoneyActivityType?) {
        _criteria.update { it.copy(activityType = type) }
    }

    fun onWalletFilterChanged(subWalletId: Long?, mainOnly: Boolean) {
        _criteria.update { it.copy(subWalletId = subWalletId, mainOnly = mainOnly) }
    }

    fun onDateRangeChanged(startDateMillis: Long?, endDateMillis: Long?) {
        _criteria.update { it.copy(startDateMillis = startDateMillis, endDateMillis = endDateMillis) }
    }

    fun clearAllFilters() {
        _criteria.value = PocketMoneyHistoryFilterCriteria()
    }

    fun requestEditActivity(activity: PocketMoneyActivityEntity) {
        _editDialog.value = PocketMoneyEditActivityDialogState(
            activity = activity,
            amountText = activity.amountRupees.toString(),
            categoryId = activity.categoryId,
            dateMillis = activity.activityDateMillis,
            description = activity.description.orEmpty()
        )
    }

    fun updateEditAmount(text: String) {
        val cleaned = text.filter { it.isDigit() }
        _editDialog.update { it?.copy(amountText = cleaned, errorMessage = null) }
    }

    fun updateEditCategory(categoryId: Long) {
        _editDialog.update { it?.copy(categoryId = categoryId, errorMessage = null) }
    }

    fun updateEditDate(dateMillis: Long) {
        _editDialog.update { it?.copy(dateMillis = DateTimeFormatter.startOfDayLocal(dateMillis)) }
    }

    fun updateEditDescription(text: String) {
        _editDialog.update { it?.copy(description = text.take(160)) }
    }

    fun dismissEditDialog() {
        _editDialog.value = null
    }

    fun saveEditedActivity() {
        val dialog = _editDialog.value ?: return
        if (dialog.isSaving) return
        val amount = when (val parsed = CurrencyFormatter.parseWholeRupees(dialog.amountText, requirePositive = true)) {
            is RupeeParseResult.Valid -> parsed.rupees
            is RupeeParseResult.Invalid -> {
                _editDialog.update { it?.copy(errorMessage = parsed.message) }
                return
            }
        }
        viewModelScope.launch {
            _editDialog.update { it?.copy(isSaving = true, errorMessage = null) }
            when (
                val res = repository.editActivity(
                    activityId = dialog.activity.id,
                    updatedAmountRupees = amount,
                    updatedCategoryId = dialog.categoryId,
                    updatedDateMillis = dialog.dateMillis,
                    updatedDescription = dialog.description
                )
            ) {
                is PocketMoneyActionResult.Success -> {
                    _editDialog.value = null
                    _feedbackMessage.value = res.message
                }
                is PocketMoneyActionResult.ValidationError -> {
                    _editDialog.update { it?.copy(isSaving = false, errorMessage = res.message) }
                }
                PocketMoneyActionResult.NotFound -> {
                    _editDialog.value = null
                    _errorMessage.value = "Activity record was not found."
                }
            }
        }
    }

    fun requestDeleteActivity(activity: PocketMoneyActivityEntity) {
        _pendingDelete.value = activity
    }

    fun dismissDeleteDialog() {
        _pendingDelete.value = null
    }

    fun confirmDeleteActivity() {
        val target = _pendingDelete.value ?: return
        viewModelScope.launch {
            _pendingDelete.value = null
            _errorMessage.value = null
            when (val res = repository.deleteActivitySafely(target.id)) {
                is PocketMoneyActionResult.Success -> _feedbackMessage.value = res.message
                is PocketMoneyActionResult.ValidationError -> _errorMessage.value = res.message
                PocketMoneyActionResult.NotFound -> _errorMessage.value = "Activity record was not found."
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
        _errorMessage.value = null
    }

    private data class HistoryRepoSlice(
        val activities: List<PocketMoneyActivityEntity>,
        val subWallets: List<PocketMoneySubWalletEntity>,
        val categories: List<CategoryEntity>,
        val language: ReportLanguage,
        val currency: CurrencyOption
    )

    private data class HistoryDialogSlice(
        val editDialog: PocketMoneyEditActivityDialogState?,
        val pendingDelete: PocketMoneyActivityEntity?,
        val feedback: String?,
        val error: String?
    )
}
