package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.repositories.CatalogSaveResult
import com.hisabkitab.app.repositories.CatalogSectionKind
import com.hisabkitab.app.repositories.CatalogUsageSummary
import com.hisabkitab.app.repositories.CategoryAndSourceRepository
import com.hisabkitab.app.repositories.SafeDeleteDisposition
import com.hisabkitab.app.repositories.SafeDeletePreview
import com.hisabkitab.app.repositories.SafeDeleteResult
import com.hisabkitab.app.repositories.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CatalogStatusFilter {
    ALL,
    ACTIVE,
    INACTIVE
}

data class CatalogEditorState(
    val kind: CatalogSectionKind,
    val editingId: Long? = null,
    val name: String = "",
    val description: String = "",
    val iconKey: String = "category",
    val color: WalletColor = WalletColor.EMERALD,
    val isActive: Boolean = true,
    val isSaving: Boolean = false,
    val validationError: String? = null
)

data class SafeDeleteDialogState(
    val preview: SafeDeletePreview,
    val selectedReplacementId: Long? = preview.replacementOptions.firstOrNull()?.id,
    val isCurrentActive: Boolean = true,
    val isDeleting: Boolean = false,
    val error: String? = null
)

data class CatalogOverviewStats(
    val incomeCategoryTotal: Int = 0,
    val incomeCategoryActive: Int = 0,
    val incomeSourceTotal: Int = 0,
    val incomeSourceActive: Int = 0,
    val expenseCategoryTotal: Int = 0,
    val expenseCategoryActive: Int = 0
)

private data class CategoriesControlState(
    val selectedTab: CatalogSectionKind = CatalogSectionKind.INCOME_CATEGORY,
    val searchQuery: String = "",
    val statusFilter: CatalogStatusFilter = CatalogStatusFilter.ALL,
    val language: ReportLanguage = ReportLanguage.ENGLISH,
    val editorState: CatalogEditorState? = null,
    val safeDeleteDialog: SafeDeleteDialogState? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

data class CategoriesUiState(
    val isLoading: Boolean = true,
    val currency: CurrencyOption = CurrencyOption.PKR,
    val language: ReportLanguage = ReportLanguage.ENGLISH,
    val selectedTab: CatalogSectionKind = CatalogSectionKind.INCOME_CATEGORY,
    val searchQuery: String = "",
    val statusFilter: CatalogStatusFilter = CatalogStatusFilter.ALL,
    val overviewStats: CatalogOverviewStats = CatalogOverviewStats(),
    val incomeCategories: List<CategoryEntity> = emptyList(),
    val incomeSources: List<IncomeSourceEntity> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val categoryUsageMap: Map<Long, CatalogUsageSummary> = emptyMap(),
    val incomeSourceUsageMap: Map<Long, CatalogUsageSummary> = emptyMap(),
    val editorState: CatalogEditorState? = null,
    val safeDeleteDialog: SafeDeleteDialogState? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class CategoriesViewModel(
    initialTabIndex: Int = 0,
    private val repository: CategoryAndSourceRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val _controlState = MutableStateFlow(
        CategoriesControlState(
            selectedTab = sectionKindForIndex(initialTabIndex)
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
        }
    }

    private val catalogFlow = combine(
        repository.incomeCategories,
        repository.incomeSources,
        repository.expenseCategories,
        repository.categoryUsageMap,
        repository.incomeSourceUsageMap
    ) { incomeCats, sources, expenseCats, catUsage, srcUsage ->
        CatalogSnapshot(
            incomeCategories = incomeCats,
            incomeSources = sources,
            expenseCategories = expenseCats,
            categoryUsage = catUsage,
            incomeSourceUsage = srcUsage
        )
    }

    val uiState: StateFlow<CategoriesUiState> = combine(
        catalogFlow,
        settingsRepository.userPreferences,
        _controlState
    ) { catalog, prefs, control ->
        val query = control.searchQuery.trim()
        val filter = control.statusFilter

        val filteredIncomeCats = catalog.incomeCategories.filter { cat ->
            matchesStatus(cat.isActive, filter) &&
                (query.isEmpty() || cat.name.contains(query, ignoreCase = true))
        }
        val filteredSources = catalog.incomeSources.filter { src ->
            matchesStatus(src.isActive, filter) &&
                (query.isEmpty() ||
                    src.name.contains(query, ignoreCase = true) ||
                    src.description.orEmpty().contains(query, ignoreCase = true))
        }
        val filteredExpenseCats = catalog.expenseCategories.filter { cat ->
            matchesStatus(cat.isActive, filter) &&
                (query.isEmpty() || cat.name.contains(query, ignoreCase = true))
        }

        CategoriesUiState(
            isLoading = false,
            currency = CurrencyOption.fromCode(prefs.currencyCode),
            language = control.language,
            selectedTab = control.selectedTab,
            searchQuery = control.searchQuery,
            statusFilter = control.statusFilter,
            overviewStats = CatalogOverviewStats(
                incomeCategoryTotal = catalog.incomeCategories.size,
                incomeCategoryActive = catalog.incomeCategories.count { it.isActive },
                incomeSourceTotal = catalog.incomeSources.size,
                incomeSourceActive = catalog.incomeSources.count { it.isActive },
                expenseCategoryTotal = catalog.expenseCategories.size,
                expenseCategoryActive = catalog.expenseCategories.count { it.isActive }
            ),
            incomeCategories = filteredIncomeCats,
            incomeSources = filteredSources,
            expenseCategories = filteredExpenseCats,
            categoryUsageMap = catalog.categoryUsage,
            incomeSourceUsageMap = catalog.incomeSourceUsage,
            editorState = control.editorState,
            safeDeleteDialog = control.safeDeleteDialog,
            feedbackMessage = control.feedbackMessage,
            errorMessage = control.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CategoriesUiState(
            selectedTab = sectionKindForIndex(initialTabIndex)
        )
    )

    fun selectTab(kind: CatalogSectionKind) {
        _controlState.update { it.copy(selectedTab = kind) }
    }

    fun selectTabIndex(index: Int) {
        selectTab(sectionKindForIndex(index))
    }

    fun onSearchQueryChanged(query: String) {
        _controlState.update { it.copy(searchQuery = query) }
    }

    fun selectStatusFilter(filter: CatalogStatusFilter) {
        _controlState.update { it.copy(statusFilter = filter) }
    }

    fun setLanguage(language: ReportLanguage) {
        _controlState.update { it.copy(language = language) }
    }

    fun openAddDialog() {
        val kind = _controlState.value.selectedTab
        val defaultIcon = when (kind) {
            CatalogSectionKind.INCOME_CATEGORY -> "trending_up"
            CatalogSectionKind.INCOME_SOURCE -> "payments"
            CatalogSectionKind.EXPENSE_CATEGORY -> "category"
        }
        val defaultColor = when (kind) {
            CatalogSectionKind.INCOME_CATEGORY -> WalletColor.EMERALD
            CatalogSectionKind.INCOME_SOURCE -> WalletColor.TEAL
            CatalogSectionKind.EXPENSE_CATEGORY -> WalletColor.WARM_BRONZE
        }
        _controlState.update {
            it.copy(
                editorState = CatalogEditorState(
                    kind = kind,
                    editingId = null,
                    name = "",
                    description = "",
                    iconKey = defaultIcon,
                    color = defaultColor,
                    isActive = true
                )
            )
        }
    }

    fun openEditCategoryDialog(category: CategoryEntity) {
        val kind = if (category.type == TransactionType.INCOME) {
            CatalogSectionKind.INCOME_CATEGORY
        } else {
            CatalogSectionKind.EXPENSE_CATEGORY
        }
        _controlState.update {
            it.copy(
                editorState = CatalogEditorState(
                    kind = kind,
                    editingId = category.id,
                    name = category.name,
                    iconKey = category.iconKey,
                    color = category.color,
                    isActive = category.isActive
                )
            )
        }
    }

    fun openEditIncomeSourceDialog(source: IncomeSourceEntity) {
        _controlState.update {
            it.copy(
                editorState = CatalogEditorState(
                    kind = CatalogSectionKind.INCOME_SOURCE,
                    editingId = source.id,
                    name = source.name,
                    description = source.description.orEmpty(),
                    iconKey = source.iconKey,
                    color = source.color,
                    isActive = source.isActive
                )
            )
        }
    }

    fun onEditorNameChanged(name: String) {
        _controlState.update { state ->
            state.copy(
                editorState = state.editorState?.copy(
                    name = name.take(40),
                    validationError = null
                )
            )
        }
    }

    fun onEditorDescriptionChanged(description: String) {
        _controlState.update { state ->
            state.copy(
                editorState = state.editorState?.copy(
                    description = description.take(120),
                    validationError = null
                )
            )
        }
    }

    fun onEditorIconSelected(iconKey: String) {
        _controlState.update { state ->
            state.copy(
                editorState = state.editorState?.copy(
                    iconKey = iconKey,
                    validationError = null
                )
            )
        }
    }

    fun onEditorColorSelected(color: WalletColor) {
        _controlState.update { state ->
            state.copy(
                editorState = state.editorState?.copy(
                    color = color,
                    validationError = null
                )
            )
        }
    }

    fun onEditorActiveChanged(isActive: Boolean) {
        _controlState.update { state ->
            state.copy(
                editorState = state.editorState?.copy(
                    isActive = isActive,
                    validationError = null
                )
            )
        }
    }

    fun dismissEditorDialog() {
        _controlState.update { it.copy(editorState = null) }
    }

    fun saveEditor() {
        val editor = _controlState.value.editorState ?: return
        if (editor.isSaving) return

        _controlState.update {
            it.copy(editorState = editor.copy(isSaving = true, validationError = null))
        }

        viewModelScope.launch {
            val result = when (editor.kind) {
                CatalogSectionKind.INCOME_CATEGORY,
                CatalogSectionKind.EXPENSE_CATEGORY -> {
                    val txType = if (editor.kind == CatalogSectionKind.INCOME_CATEGORY) {
                        TransactionType.INCOME
                    } else {
                        TransactionType.EXPENSE
                    }
                    if (editor.editingId == null) {
                        repository.createCategory(
                            name = editor.name,
                            type = txType,
                            iconKey = editor.iconKey,
                            color = editor.color,
                            isActive = editor.isActive
                        )
                    } else {
                        repository.updateCategory(
                            categoryId = editor.editingId,
                            name = editor.name,
                            iconKey = editor.iconKey,
                            color = editor.color,
                            isActive = editor.isActive
                        )
                    }
                }

                CatalogSectionKind.INCOME_SOURCE -> {
                    if (editor.editingId == null) {
                        repository.createIncomeSource(
                            name = editor.name,
                            iconKey = editor.iconKey,
                            color = editor.color,
                            description = editor.description,
                            isActive = editor.isActive
                        )
                    } else {
                        repository.updateIncomeSource(
                            sourceId = editor.editingId,
                            name = editor.name,
                            iconKey = editor.iconKey,
                            color = editor.color,
                            description = editor.description,
                            isActive = editor.isActive
                        )
                    }
                }
            }

            when (result) {
                is CatalogSaveResult.Success -> {
                    _controlState.update {
                        it.copy(
                            editorState = null,
                            feedbackMessage = result.message,
                            errorMessage = null
                        )
                    }
                }

                is CatalogSaveResult.ValidationError -> {
                    _controlState.update { state ->
                        state.copy(
                            editorState = state.editorState?.copy(
                                isSaving = false,
                                validationError = result.message
                            )
                        )
                    }
                }

                CatalogSaveResult.NotFound -> {
                    _controlState.update {
                        it.copy(
                            editorState = null,
                            errorMessage = "Item could not be found."
                        )
                    }
                }
            }
        }
    }

    fun toggleCategoryActive(category: CategoryEntity) {
        viewModelScope.launch {
            when (val res = repository.setCategoryActive(category.id, !category.isActive)) {
                is CatalogSaveResult.Success -> _controlState.update {
                    it.copy(feedbackMessage = res.message, errorMessage = null)
                }
                is CatalogSaveResult.ValidationError -> _controlState.update {
                    it.copy(errorMessage = res.message)
                }
                CatalogSaveResult.NotFound -> _controlState.update {
                    it.copy(errorMessage = "Category was not found.")
                }
            }
        }
    }

    fun toggleIncomeSourceActive(source: IncomeSourceEntity) {
        viewModelScope.launch {
            when (val res = repository.setIncomeSourceActive(source.id, !source.isActive)) {
                is CatalogSaveResult.Success -> _controlState.update {
                    it.copy(feedbackMessage = res.message, errorMessage = null)
                }
                is CatalogSaveResult.ValidationError -> _controlState.update {
                    it.copy(errorMessage = res.message)
                }
                CatalogSaveResult.NotFound -> _controlState.update {
                    it.copy(errorMessage = "Income source was not found.")
                }
            }
        }
    }

    fun requestDeleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            val preview = repository.buildCategoryDeletePreview(category.id)
            if (preview == null) {
                _controlState.update { it.copy(errorMessage = "Category was not found.") }
                return@launch
            }
            _controlState.update {
                it.copy(
                    safeDeleteDialog = SafeDeleteDialogState(
                        preview = preview,
                        selectedReplacementId = preview.replacementOptions.firstOrNull()?.id,
                        isCurrentActive = category.isActive
                    )
                )
            }
        }
    }

    fun requestDeleteIncomeSource(source: IncomeSourceEntity) {
        viewModelScope.launch {
            val preview = repository.buildIncomeSourceDeletePreview(source.id)
            if (preview == null) {
                _controlState.update { it.copy(errorMessage = "Income source was not found.") }
                return@launch
            }
            _controlState.update {
                it.copy(
                    safeDeleteDialog = SafeDeleteDialogState(
                        preview = preview,
                        selectedReplacementId = preview.replacementOptions.firstOrNull()?.id,
                        isCurrentActive = source.isActive
                    )
                )
            }
        }
    }

    fun onSelectReassignmentTarget(targetId: Long) {
        _controlState.update { state ->
            state.copy(
                safeDeleteDialog = state.safeDeleteDialog?.copy(
                    selectedReplacementId = targetId,
                    error = null
                )
            )
        }
    }

    fun confirmDeactivateInsteadOfDelete() {
        val dialog = _controlState.value.safeDeleteDialog ?: return
        if (dialog.isDeleting) return
        _controlState.update {
            it.copy(safeDeleteDialog = dialog.copy(isDeleting = true, error = null))
        }
        viewModelScope.launch {
            val res = when (dialog.preview.kind) {
                CatalogSectionKind.INCOME_CATEGORY,
                CatalogSectionKind.EXPENSE_CATEGORY ->
                    repository.setCategoryActive(dialog.preview.itemId, false)
                CatalogSectionKind.INCOME_SOURCE ->
                    repository.setIncomeSourceActive(dialog.preview.itemId, false)
            }
            when (res) {
                is CatalogSaveResult.Success -> _controlState.update {
                    it.copy(safeDeleteDialog = null, feedbackMessage = res.message)
                }
                is CatalogSaveResult.ValidationError -> _controlState.update { state ->
                    state.copy(
                        safeDeleteDialog = state.safeDeleteDialog?.copy(
                            isDeleting = false,
                            error = res.message
                        )
                    )
                }
                CatalogSaveResult.NotFound -> _controlState.update {
                    it.copy(safeDeleteDialog = null, errorMessage = "Item was not found.")
                }
            }
        }
    }

    fun confirmReassignAndDelete() {
        val dialog = _controlState.value.safeDeleteDialog ?: return
        val targetId = dialog.selectedReplacementId
        if (targetId == null) {
            _controlState.update {
                it.copy(
                    safeDeleteDialog = dialog.copy(
                        error = "Select an active replacement item first."
                    )
                )
            }
            return
        }
        executeSafeDelete(SafeDeleteDisposition.ReassignTo(targetId))
    }

    fun confirmDeleteKeepingSnapshots() {
        executeSafeDelete(SafeDeleteDisposition.KeepHistoricalSnapshotOnly)
    }

    private fun executeSafeDelete(disposition: SafeDeleteDisposition) {
        val dialog = _controlState.value.safeDeleteDialog ?: return
        if (dialog.isDeleting) return
        _controlState.update {
            it.copy(safeDeleteDialog = dialog.copy(isDeleting = true, error = null))
        }
        viewModelScope.launch {
            val result = when (dialog.preview.kind) {
                CatalogSectionKind.INCOME_CATEGORY,
                CatalogSectionKind.EXPENSE_CATEGORY ->
                    repository.deleteCategorySafely(dialog.preview.itemId, disposition)
                CatalogSectionKind.INCOME_SOURCE ->
                    repository.deleteIncomeSourceSafely(dialog.preview.itemId, disposition)
            }
            when (result) {
                is SafeDeleteResult.Deleted -> _controlState.update {
                    it.copy(safeDeleteDialog = null, feedbackMessage = result.message)
                }
                is SafeDeleteResult.RequiresConfirmation -> _controlState.update {
                    it.copy(
                        safeDeleteDialog = SafeDeleteDialogState(
                            preview = result.preview,
                            selectedReplacementId = result.preview.replacementOptions.firstOrNull()?.id,
                            isCurrentActive = dialog.isCurrentActive
                        )
                    )
                }
                is SafeDeleteResult.ValidationError -> _controlState.update { state ->
                    state.copy(
                        safeDeleteDialog = state.safeDeleteDialog?.copy(
                            isDeleting = false,
                            error = result.message
                        )
                    )
                }
                SafeDeleteResult.NotFound -> _controlState.update {
                    it.copy(safeDeleteDialog = null, errorMessage = "Item was not found.")
                }
            }
        }
    }

    fun dismissSafeDeleteDialog() {
        _controlState.update { it.copy(safeDeleteDialog = null) }
    }

    fun clearMessages() {
        _controlState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    private fun matchesStatus(isActive: Boolean, filter: CatalogStatusFilter): Boolean = when (filter) {
        CatalogStatusFilter.ALL -> true
        CatalogStatusFilter.ACTIVE -> isActive
        CatalogStatusFilter.INACTIVE -> !isActive
    }

    private fun sectionKindForIndex(index: Int): CatalogSectionKind = when (index) {
        1 -> CatalogSectionKind.INCOME_SOURCE
        2 -> CatalogSectionKind.EXPENSE_CATEGORY
        else -> CatalogSectionKind.INCOME_CATEGORY
    }

    private data class CatalogSnapshot(
        val incomeCategories: List<CategoryEntity>,
        val incomeSources: List<IncomeSourceEntity>,
        val expenseCategories: List<CategoryEntity>,
        val categoryUsage: Map<Long, CatalogUsageSummary>,
        val incomeSourceUsage: Map<Long, CatalogUsageSummary>
    )
}
