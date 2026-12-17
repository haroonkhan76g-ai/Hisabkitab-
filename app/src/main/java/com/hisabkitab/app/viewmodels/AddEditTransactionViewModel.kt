package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.EditPreviewResult
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.IncomeAllocationOutcome
import com.hisabkitab.app.repositories.IncomeAllocationSuggestion
import com.hisabkitab.app.repositories.PocketMoneyIncomeOutcome
import com.hisabkitab.app.repositories.PocketMoneyIncomeSuggestion
import com.hisabkitab.app.repositories.PocketMoneyRepository
import com.hisabkitab.app.repositories.SavingsRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.repositories.TransactionSaveResult
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.EditTransactionPreview
import com.hisabkitab.app.utilities.RupeeParseResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TransactionEntryMode {
    QUICK,
    DETAILED
}

data class OverdraftWarningState(
    val walletName: String,
    val currentBalanceRupees: Long,
    val projectedBalanceRupees: Long
)

data class AddEditTransactionUiState(
    val editingTransactionId: Long? = null,
    val entryMode: TransactionEntryMode = TransactionEntryMode.QUICK,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val selectedCategoryId: Long? = null,
    val selectedIncomeSourceId: Long? = null,
    val selectedWalletId: Long? = null,
    val transactionDateMillis: Long = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis()),
    val description: String = "",
    val availableWallets: List<WalletEntity> = emptyList(),
    val availableCategories: List<CategoryEntity> = emptyList(),
    val availableIncomeSources: List<IncomeSourceEntity> = emptyList(),
    val currency: CurrencyOption = CurrencyOption.PKR,
    val amountError: String? = null,
    val categoryError: String? = null,
    val walletError: String? = null,
    val generalError: String? = null,
    val editPreview: EditTransactionPreview? = null,
    val overdraftWarning: OverdraftWarningState? = null,
    val pendingAllocationSuggestion: IncomeAllocationSuggestion? = null,
    val pendingPocketMoneySuggestion: PocketMoneyIncomeSuggestion? = null,
    val autoAllocationNotice: String? = null,
    val budgetAlertNotice: String? = null,
    val isSaving: Boolean = false,
    val isLoaded: Boolean = false,
    val notFound: Boolean = false
)

class AddEditTransactionViewModel(
    private val editingTransactionId: Long?,
    initialType: TransactionType = TransactionType.EXPENSE,
    private val transactionRepository: TransactionRepository,
    private val financeRepository: FinanceRepository,
    private val settingsRepository: SettingsRepository,
    private val savingsRepository: SavingsRepository? = null,
    private val budgetRepository: BudgetRepository? = null,
    private val pocketMoneyRepository: PocketMoneyRepository? = null
) : ViewModel() {

    private var allCategories: List<CategoryEntity> = emptyList()
    private var allIncomeSources: List<IncomeSourceEntity> = emptyList()
    private var originalWalletId: Long? = null
    private var originalCategoryId: Long? = null
    private var originalIncomeSourceId: Long? = null

    private val _uiState = MutableStateFlow(
        AddEditTransactionUiState(
            editingTransactionId = editingTransactionId,
            entryMode = if (editingTransactionId != null) {
                TransactionEntryMode.DETAILED
            } else {
                TransactionEntryMode.QUICK
            },
            type = if (initialType == TransactionType.INCOME) {
                TransactionType.INCOME
            } else {
                TransactionType.EXPENSE
            }
        )
    )
    val uiState: StateFlow<AddEditTransactionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            transactionRepository.ensureDefaultCategoriesSeeded()
            val prefs = settingsRepository.userPreferences.first()
            val currency = CurrencyOption.fromCode(prefs.currencyCode)

            val initialExisting = if (editingTransactionId != null) {
                transactionRepository.getTransactionById(editingTransactionId)
            } else {
                null
            }

            if (editingTransactionId != null && (initialExisting == null || initialExisting.isDeleted)) {
                _uiState.update {
                    it.copy(
                        currency = currency,
                        isLoaded = true,
                        notFound = true
                    )
                }
                return@launch
            }

            if (initialExisting != null) {
                originalWalletId = initialExisting.walletId
                originalCategoryId = initialExisting.categoryId
                originalIncomeSourceId = initialExisting.incomeSourceId
            }

            var initialApplied = false
            combine(
                transactionRepository.observeAllCategories(),
                transactionRepository.observeAllIncomeSources(),
                financeRepository.wallets
            ) { cats, sources, allWallets ->
                Triple(cats, sources, allWallets)
            }.collect { (cats, sources, allWallets) ->
                allCategories = cats
                allIncomeSources = sources

                if (!initialApplied) {
                    initialApplied = true
                    if (initialExisting != null) {
                        val walletsForEdit = allWallets.filter { it.isActive || it.id == initialExisting.walletId }
                        val categoriesForType = filterCategories(cats, initialExisting.type)
                        val matchedCategoryId = initialExisting.categoryId?.takeIf { id ->
                            categoriesForType.any { it.id == id }
                        } ?: categoriesForType.firstOrNull {
                            it.name.equals(initialExisting.categoryName, ignoreCase = true)
                        }?.id ?: categoriesForType.firstOrNull()?.id

                        val sourcesForEdit = filterIncomeSources(sources)
                        val matchedSourceId = initialExisting.incomeSourceId?.takeIf { id ->
                            sourcesForEdit.any { it.id == id }
                        }

                        _uiState.update {
                            it.copy(
                                editingTransactionId = initialExisting.id,
                                entryMode = TransactionEntryMode.DETAILED,
                                type = initialExisting.type,
                                amountText = initialExisting.amountRupees.toString(),
                                selectedCategoryId = matchedCategoryId,
                                selectedIncomeSourceId = matchedSourceId,
                                selectedWalletId = initialExisting.walletId,
                                transactionDateMillis = initialExisting.transactionDateMillis,
                                description = initialExisting.description.orEmpty(),
                                availableWallets = walletsForEdit,
                                availableCategories = categoriesForType,
                                availableIncomeSources = sourcesForEdit,
                                currency = currency,
                                isLoaded = true
                            )
                        }
                    } else {
                        val activeWallets = allWallets.filter { it.isActive }
                        val currentType = _uiState.value.type
                        val categoriesForType = filterCategories(cats, currentType)
                        val defaultCategory = categoriesForType.firstOrNull { it.isDefault }
                            ?: categoriesForType.firstOrNull()
                        val defaultWallet = activeWallets.firstOrNull()
                        val activeSources = filterIncomeSources(sources)

                        _uiState.update {
                            it.copy(
                                availableWallets = activeWallets,
                                availableCategories = categoriesForType,
                                availableIncomeSources = activeSources,
                                selectedCategoryId = defaultCategory?.id,
                                selectedIncomeSourceId = null,
                                selectedWalletId = defaultWallet?.id,
                                currency = currency,
                                isLoaded = true
                            )
                        }
                    }
                } else {
                    _uiState.update { state ->
                        val walletsForState = allWallets.filter {
                            it.isActive || (state.editingTransactionId != null && it.id == originalWalletId)
                        }
                        val catsForType = filterCategories(cats, state.type)
                        val resolvedCatId = state.selectedCategoryId?.takeIf { id ->
                            catsForType.any { it.id == id }
                        } ?: catsForType.firstOrNull { it.isDefault }?.id ?: catsForType.firstOrNull()?.id

                        val srcsForState = filterIncomeSources(sources)
                        val resolvedSrcId = state.selectedIncomeSourceId?.takeIf { id ->
                            srcsForState.any { it.id == id }
                        }
                        val resolvedWalletId = state.selectedWalletId?.takeIf { id ->
                            walletsForState.any { it.id == id }
                        } ?: walletsForState.firstOrNull()?.id

                        state.copy(
                            availableWallets = walletsForState,
                            availableCategories = catsForType,
                            availableIncomeSources = srcsForState,
                            selectedCategoryId = resolvedCatId,
                            selectedIncomeSourceId = resolvedSrcId,
                            selectedWalletId = resolvedWalletId
                        )
                    }
                }
            }
        }
    }

    private fun filterCategories(cats: List<CategoryEntity>, type: TransactionType): List<CategoryEntity> {
        return cats.filter { cat ->
            cat.type == type && (cat.isActive || (editingTransactionId != null && cat.id == originalCategoryId))
        }
    }

    private fun filterIncomeSources(sources: List<IncomeSourceEntity>): List<IncomeSourceEntity> {
        return sources.filter { src ->
            src.isActive || (editingTransactionId != null && src.id == originalIncomeSourceId)
        }
    }

    fun onEntryModeChanged(mode: TransactionEntryMode) {
        if (_uiState.value.editingTransactionId != null) return
        _uiState.update { it.copy(entryMode = mode) }
    }

    fun onTypeSelected(type: TransactionType) {
        if (type != TransactionType.INCOME && type != TransactionType.EXPENSE) return
        val categoriesForType = filterCategories(allCategories, type)
        val defaultCategory = categoriesForType.firstOrNull { it.isDefault }
            ?: categoriesForType.firstOrNull()
        _uiState.update {
            it.copy(
                type = type,
                availableCategories = categoriesForType,
                selectedCategoryId = defaultCategory?.id,
                selectedIncomeSourceId = if (type == TransactionType.INCOME) it.selectedIncomeSourceId else null,
                categoryError = null,
                generalError = null
            )
        }
    }

    fun onAmountChanged(value: String) {
        _uiState.update {
            it.copy(
                amountText = value,
                amountError = null,
                generalError = null
            )
        }
    }

    fun onCategorySelected(categoryId: Long) {
        _uiState.update {
            it.copy(
                selectedCategoryId = categoryId,
                categoryError = null,
                generalError = null
            )
        }
    }

    fun onIncomeSourceSelected(incomeSourceId: Long?) {
        _uiState.update {
            it.copy(
                selectedIncomeSourceId = incomeSourceId,
                generalError = null
            )
        }
    }

    fun onWalletSelected(walletId: Long) {
        _uiState.update {
            it.copy(
                selectedWalletId = walletId,
                walletError = null,
                generalError = null
            )
        }
    }

    fun onDateSelected(localDayMillis: Long) {
        _uiState.update {
            it.copy(
                transactionDateMillis = DateTimeFormatter.startOfDayLocal(localDayMillis),
                generalError = null
            )
        }
    }

    fun onDescriptionChanged(value: String) {
        _uiState.update {
            it.copy(
                description = value,
                generalError = null
            )
        }
    }

    fun onSaveRequested(onSaved: () -> Unit) {
        val current = _uiState.value
        if (current.isSaving) return

        val amountResult = CurrencyFormatter.parseWholeRupees(
            rawInput = current.amountText,
            requirePositive = true
        )
        val amountError = (amountResult as? RupeeParseResult.Invalid)?.message
        val categoryError = if (current.selectedCategoryId == null) {
            "Please select a category."
        } else {
            null
        }
        val walletError = if (current.selectedWalletId == null) {
            if (current.availableWallets.isEmpty()) {
                "No active wallets found. Create a wallet first."
            } else {
                "Please select a wallet."
            }
        } else {
            null
        }

        if (amountError != null || categoryError != null || walletError != null) {
            _uiState.update {
                it.copy(
                    amountError = amountError,
                    categoryError = categoryError,
                    walletError = walletError
                )
            }
            return
        }

        val amountRupees = (amountResult as RupeeParseResult.Valid).rupees

        if (current.editingTransactionId == null) {
            executeSaveNew(
                amountRupees = amountRupees,
                allowNegativeBalance = false,
                onSaved = onSaved
            )
        } else {
            viewModelScope.launch {
                _uiState.update { it.copy(isSaving = true, generalError = null) }
                when (
                    val previewResult = transactionRepository.buildEditPreview(
                        transactionId = current.editingTransactionId,
                        updatedType = current.type,
                        updatedAmountRupees = amountRupees,
                        updatedWalletId = current.selectedWalletId,
                        updatedCategoryId = current.selectedCategoryId
                    )
                ) {
                    is EditPreviewResult.Ready -> {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                editPreview = previewResult.preview
                            )
                        }
                    }
                    is EditPreviewResult.ValidationError -> {
                        _uiState.update {
                            it.copy(isSaving = false, generalError = previewResult.message)
                        }
                    }
                    EditPreviewResult.NotFound -> {
                        _uiState.update {
                            it.copy(isSaving = false, generalError = "Transaction was not found.")
                        }
                    }
                }
            }
        }
    }

    fun dismissEditPreview() {
        _uiState.update { it.copy(editPreview = null) }
    }

    fun confirmEditPreview(onSaved: () -> Unit) {
        val current = _uiState.value
        val editId = current.editingTransactionId ?: return
        val amountResult = CurrencyFormatter.parseWholeRupees(current.amountText, requirePositive = true)
        if (amountResult !is RupeeParseResult.Valid) return

        _uiState.update { it.copy(editPreview = null) }
        executeSaveEdit(
            transactionId = editId,
            amountRupees = amountResult.rupees,
            allowNegativeBalance = false,
            onSaved = onSaved
        )
    }

    fun dismissOverdraftWarning() {
        _uiState.update { it.copy(overdraftWarning = null) }
    }

    fun confirmOverdraftProceed(onSaved: () -> Unit) {
        val current = _uiState.value
        val amountResult = CurrencyFormatter.parseWholeRupees(current.amountText, requirePositive = true)
        if (amountResult !is RupeeParseResult.Valid) return

        _uiState.update { it.copy(overdraftWarning = null) }
        val editId = current.editingTransactionId
        if (editId == null) {
            executeSaveNew(
                amountRupees = amountResult.rupees,
                allowNegativeBalance = true,
                onSaved = onSaved
            )
        } else {
            executeSaveEdit(
                transactionId = editId,
                amountRupees = amountResult.rupees,
                allowNegativeBalance = true,
                onSaved = onSaved
            )
        }
    }

    private fun executeSaveNew(
        amountRupees: Long,
        allowNegativeBalance: Boolean,
        onSaved: () -> Unit
    ) {
        val current = _uiState.value
        if (current.isSaving) return
        _uiState.update { it.copy(isSaving = true, generalError = null) }

        viewModelScope.launch {
            val alertBaselineMillis = budgetRepository?.currentTimeMillis() ?: System.currentTimeMillis()
            val dateToSave = if (current.entryMode == TransactionEntryMode.QUICK) {
                DateTimeFormatter.startOfDayLocal(alertBaselineMillis)
            } else {
                current.transactionDateMillis
            }
            val descToSave = if (current.entryMode == TransactionEntryMode.QUICK) {
                null
            } else {
                current.description
            }

            when (
                val result = transactionRepository.addTransaction(
                    type = current.type,
                    amountRupees = amountRupees,
                    walletId = current.selectedWalletId,
                    categoryId = current.selectedCategoryId,
                    transactionDateMillis = dateToSave,
                    description = descToSave,
                    allowNegativeBalance = allowNegativeBalance,
                    incomeSourceId = if (current.type == TransactionType.INCOME) {
                        current.selectedIncomeSourceId
                    } else {
                        null
                    }
                )
            ) {
                is TransactionSaveResult.Success -> {
                    if (current.type == TransactionType.INCOME && (savingsRepository != null || pocketMoneyRepository != null)) {
                        val savingsOutcome = savingsRepository?.evaluateIncomeAllocation(result.transactionId)
                        val pmOutcome = pocketMoneyRepository?.evaluateIncomeAllocation(result.transactionId)

                        val autoNotices = mutableListOf<String>()
                        if (savingsOutcome is IncomeAllocationOutcome.Allocated) {
                            val formatted = CurrencyFormatter.formatRupees(
                                savingsOutcome.amountRupees,
                                current.currency
                            )
                            autoNotices.add("Automatically saved $formatted to ${savingsOutcome.targetLabel}.")
                        }
                        if (pmOutcome is PocketMoneyIncomeOutcome.Allocated) {
                            val formatted = CurrencyFormatter.formatRupees(
                                pmOutcome.amountRupees,
                                current.currency
                            )
                            autoNotices.add("Automatically allocated $formatted to Pocket Money (${pmOutcome.targetLabel}).")
                        }

                        val pendingSavings = (savingsOutcome as? IncomeAllocationOutcome.NeedsConfirmation)?.suggestion
                        val pendingPm = (pmOutcome as? PocketMoneyIncomeOutcome.NeedsConfirmation)?.suggestion

                        if (pendingSavings == null && pendingPm == null && autoNotices.isEmpty()) {
                            _uiState.update { it.copy(isSaving = false) }
                            onSaved()
                        } else {
                            _uiState.update {
                                it.copy(
                                    isSaving = false,
                                    autoAllocationNotice = autoNotices.takeIf { list -> list.isNotEmpty() }?.joinToString("\n"),
                                    pendingAllocationSuggestion = pendingSavings,
                                    pendingPocketMoneySuggestion = pendingPm
                                )
                            }
                        }
                    } else if (current.type == TransactionType.EXPENSE && budgetRepository != null) {
                        val newAlerts = budgetRepository.recentAlerts.first()
                            .filter { it.triggeredAtMillis >= alertBaselineMillis && !it.isRead }
                        if (newAlerts.isNotEmpty()) {
                            _uiState.update {
                                it.copy(
                                    isSaving = false,
                                    budgetAlertNotice = newAlerts.joinToString("\n") { a -> a.message }
                                )
                            }
                        } else {
                            _uiState.update { it.copy(isSaving = false) }
                            onSaved()
                        }
                    } else {
                        _uiState.update { it.copy(isSaving = false) }
                        onSaved()
                    }
                }
                is TransactionSaveResult.ValidationError -> {
                    _uiState.update {
                        it.copy(isSaving = false, generalError = result.message)
                    }
                }
                is TransactionSaveResult.NegativeBalanceWarning -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            overdraftWarning = OverdraftWarningState(
                                walletName = result.walletName,
                                currentBalanceRupees = result.currentBalanceRupees,
                                projectedBalanceRupees = result.projectedBalanceRupees
                            )
                        )
                    }
                }
                TransactionSaveResult.NotFound -> {
                    _uiState.update {
                        it.copy(isSaving = false, generalError = "Unable to save transaction.")
                    }
                }
            }
        }
    }

    private fun executeSaveEdit(
        transactionId: Long,
        amountRupees: Long,
        allowNegativeBalance: Boolean,
        onSaved: () -> Unit
    ) {
        val current = _uiState.value
        if (current.isSaving) return
        _uiState.update { it.copy(isSaving = true, generalError = null) }

        viewModelScope.launch {
            val alertBaselineMillis = budgetRepository?.currentTimeMillis() ?: System.currentTimeMillis()
            when (
                val result = transactionRepository.editTransaction(
                    transactionId = transactionId,
                    updatedType = current.type,
                    updatedAmountRupees = amountRupees,
                    updatedWalletId = current.selectedWalletId,
                    updatedCategoryId = current.selectedCategoryId,
                    updatedDateMillis = current.transactionDateMillis,
                    updatedDescription = current.description,
                    allowNegativeBalance = allowNegativeBalance,
                    updatedIncomeSourceId = if (current.type == TransactionType.INCOME) {
                        current.selectedIncomeSourceId
                    } else {
                        null
                    }
                )
            ) {
                is TransactionSaveResult.Success -> {
                    if (current.type == TransactionType.EXPENSE && budgetRepository != null) {
                        val newAlerts = budgetRepository.recentAlerts.first()
                            .filter { it.triggeredAtMillis >= alertBaselineMillis && !it.isRead }
                        if (newAlerts.isNotEmpty()) {
                            _uiState.update {
                                it.copy(
                                    isSaving = false,
                                    budgetAlertNotice = newAlerts.joinToString("\n") { a -> a.message }
                                )
                            }
                        } else {
                            _uiState.update { it.copy(isSaving = false) }
                            onSaved()
                        }
                    } else {
                        _uiState.update { it.copy(isSaving = false) }
                        onSaved()
                    }
                }
                is TransactionSaveResult.ValidationError -> {
                    _uiState.update {
                        it.copy(isSaving = false, generalError = result.message)
                    }
                }
                is TransactionSaveResult.NegativeBalanceWarning -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            overdraftWarning = OverdraftWarningState(
                                walletName = result.walletName,
                                currentBalanceRupees = result.currentBalanceRupees,
                                projectedBalanceRupees = result.projectedBalanceRupees
                            )
                        )
                    }
                }
                TransactionSaveResult.NotFound -> {
                    _uiState.update {
                        it.copy(isSaving = false, generalError = "Transaction was not found.")
                    }
                }
            }
        }
    }

    fun confirmPendingAllocation(onCompleted: () -> Unit) {
        val suggestion = _uiState.value.pendingAllocationSuggestion ?: return
        val repo = savingsRepository ?: run {
            _uiState.update { it.copy(pendingAllocationSuggestion = null) }
            if (_uiState.value.pendingPocketMoneySuggestion == null && _uiState.value.autoAllocationNotice == null) {
                onCompleted()
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            repo.confirmIncomeAllocation(suggestion)
            _uiState.update { it.copy(isSaving = false, pendingAllocationSuggestion = null) }
            val after = _uiState.value
            if (after.pendingPocketMoneySuggestion == null && after.autoAllocationNotice == null) {
                onCompleted()
            }
        }
    }

    fun skipPendingAllocation(onCompleted: () -> Unit) {
        _uiState.update { it.copy(pendingAllocationSuggestion = null) }
        val after = _uiState.value
        if (after.pendingPocketMoneySuggestion == null && after.autoAllocationNotice == null) {
            onCompleted()
        }
    }

    fun confirmPendingPocketMoneyAllocation(onCompleted: () -> Unit) {
        val suggestion = _uiState.value.pendingPocketMoneySuggestion ?: return
        val repo = pocketMoneyRepository ?: run {
            _uiState.update { it.copy(pendingPocketMoneySuggestion = null) }
            if (_uiState.value.autoAllocationNotice == null) onCompleted()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            repo.confirmIncomeAllocation(suggestion)
            _uiState.update { it.copy(isSaving = false, pendingPocketMoneySuggestion = null) }
            if (_uiState.value.autoAllocationNotice == null) {
                onCompleted()
            }
        }
    }

    fun skipPendingPocketMoneyAllocation(onCompleted: () -> Unit) {
        _uiState.update { it.copy(pendingPocketMoneySuggestion = null) }
        if (_uiState.value.autoAllocationNotice == null) {
            onCompleted()
        }
    }

    fun dismissAutoAllocationNotice(onCompleted: () -> Unit) {
        _uiState.update { it.copy(autoAllocationNotice = null) }
        val after = _uiState.value
        if (after.pendingAllocationSuggestion == null && after.pendingPocketMoneySuggestion == null) {
            onCompleted()
        }
    }

    fun dismissBudgetAlertNotice(onCompleted: () -> Unit) {
        _uiState.update { it.copy(budgetAlertNotice = null) }
        onCompleted()
    }
}
