package com.hisabkitab.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.TransactionWithWallet
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.repositories.FinanceRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionDeleteResult
import com.hisabkitab.app.repositories.TransactionFilterCriteria
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.utilities.DateTimeFormatter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

enum class TransactionHistoryViewMode {
    LIST,
    CALENDAR
}

data class TransactionDateGroup(
    val dayStartMillis: Long,
    val label: String,
    val dailyIncomeRupees: Long,
    val dailyExpenseRupees: Long,
    val transactions: List<TransactionWithWallet>
)

data class CalendarDaySummary(
    val dayStartMillis: Long,
    val incomeRupees: Long,
    val expenseRupees: Long,
    val count: Int
)

data class PendingUndoDeletion(
    val transactionId: Long,
    val categoryName: String,
    val amountRupees: Long,
    val type: TransactionType
)

data class TransactionsUiState(
    val viewMode: TransactionHistoryViewMode = TransactionHistoryViewMode.LIST,
    val filterCriteria: TransactionFilterCriteria = TransactionFilterCriteria(),
    val dateGroups: List<TransactionDateGroup> = emptyList(),
    val filteredTotalIncomeRupees: Long = 0L,
    val filteredTotalExpenseRupees: Long = 0L,
    val filteredCount: Int = 0,
    val calendarYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val calendarMonthZeroBased: Int = Calendar.getInstance().get(Calendar.MONTH),
    val selectedDateMillis: Long = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis()),
    val calendarDaySummaries: Map<Long, CalendarDaySummary> = emptyMap(),
    val selectedDayTransactions: List<TransactionWithWallet> = emptyList(),
    val selectedDayIncomeRupees: Long = 0L,
    val selectedDayExpenseRupees: Long = 0L,
    val wallets: List<WalletEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val currency: CurrencyOption = CurrencyOption.PKR,
    val isLoading: Boolean = true
)

private data class HistoryControlState(
    val viewMode: TransactionHistoryViewMode = TransactionHistoryViewMode.LIST,
    val filterCriteria: TransactionFilterCriteria = TransactionFilterCriteria(),
    val calendarYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val calendarMonthZeroBased: Int = Calendar.getInstance().get(Calendar.MONTH),
    val selectedDateMillis: Long = DateTimeFormatter.startOfDayLocal(System.currentTimeMillis())
)

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsViewModel(
    private val transactionRepository: TransactionRepository,
    financeRepository: FinanceRepository,
    settingsRepository: SettingsRepository,
    private val undoWindowMillis: Long = DEFAULT_UNDO_WINDOW_MILLIS
) : ViewModel() {

    private val controlState = MutableStateFlow(HistoryControlState())

    private val _pendingUndo = MutableStateFlow<PendingUndoDeletion?>(null)
    val pendingUndo: StateFlow<PendingUndoDeletion?> = _pendingUndo.asStateFlow()

    private var undoTimerJob: Job? = null

    private val filteredTransactionsFlow = controlState.flatMapLatest { control ->
        transactionRepository.observeFilteredTransactionsWithWallets(control.filterCriteria)
    }

    val uiState: StateFlow<TransactionsUiState> = combine(
        controlState,
        filteredTransactionsFlow,
        financeRepository.wallets,
        transactionRepository.observeAllCategories(),
        settingsRepository.userPreferences
    ) { control, filteredList, wallets, categories, prefs ->
        val groupedByDay = filteredList
            .groupBy { DateTimeFormatter.startOfDayLocal(it.transaction.transactionDateMillis) }
            .entries
            .sortedByDescending { it.key }
            .map { (dayStart, dayItems) ->
                val dayIncome = dayItems
                    .filter { it.transaction.type == TransactionType.INCOME }
                    .sumOf { it.transaction.amountRupees }
                val dayExpense = dayItems
                    .filter { it.transaction.type == TransactionType.EXPENSE }
                    .sumOf { it.transaction.amountRupees }
                TransactionDateGroup(
                    dayStartMillis = dayStart,
                    label = DateTimeFormatter.relativeDateLabel(dayStart),
                    dailyIncomeRupees = dayIncome,
                    dailyExpenseRupees = dayExpense,
                    transactions = dayItems
                )
            }

        val daySummaryMap = groupedByDay.associate { group ->
            group.dayStartMillis to CalendarDaySummary(
                dayStartMillis = group.dayStartMillis,
                incomeRupees = group.dailyIncomeRupees,
                expenseRupees = group.dailyExpenseRupees,
                count = group.transactions.size
            )
        }

        val selectedDayStart = DateTimeFormatter.startOfDayLocal(control.selectedDateMillis)
        val selectedDayItems = filteredList.filter {
            DateTimeFormatter.startOfDayLocal(it.transaction.transactionDateMillis) == selectedDayStart
        }

        TransactionsUiState(
            viewMode = control.viewMode,
            filterCriteria = control.filterCriteria,
            dateGroups = groupedByDay,
            filteredTotalIncomeRupees = filteredList
                .filter { it.transaction.type == TransactionType.INCOME }
                .sumOf { it.transaction.amountRupees },
            filteredTotalExpenseRupees = filteredList
                .filter { it.transaction.type == TransactionType.EXPENSE }
                .sumOf { it.transaction.amountRupees },
            filteredCount = filteredList.size,
            calendarYear = control.calendarYear,
            calendarMonthZeroBased = control.calendarMonthZeroBased,
            selectedDateMillis = selectedDayStart,
            calendarDaySummaries = daySummaryMap,
            selectedDayTransactions = selectedDayItems,
            selectedDayIncomeRupees = selectedDayItems
                .filter { it.transaction.type == TransactionType.INCOME }
                .sumOf { it.transaction.amountRupees },
            selectedDayExpenseRupees = selectedDayItems
                .filter { it.transaction.type == TransactionType.EXPENSE }
                .sumOf { it.transaction.amountRupees },
            wallets = wallets,
            categories = categories,
            currency = CurrencyOption.fromCode(prefs.currencyCode),
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState(isLoading = true)
    )

    fun setViewMode(mode: TransactionHistoryViewMode) {
        controlState.update { it.copy(viewMode = mode) }
    }

    fun onSearchQueryChanged(query: String) {
        controlState.update {
            it.copy(filterCriteria = it.filterCriteria.copy(searchQuery = query))
        }
    }

    fun onTypeFilterChanged(type: TransactionType?) {
        controlState.update {
            val updatedCategoryId = if (type != null) {
                val selectedCat = uiState.value.categories.firstOrNull { cat ->
                    cat.id == it.filterCriteria.categoryId
                }
                if (selectedCat != null && selectedCat.type != type) null else it.filterCriteria.categoryId
            } else {
                it.filterCriteria.categoryId
            }
            it.copy(
                filterCriteria = it.filterCriteria.copy(
                    type = type,
                    categoryId = updatedCategoryId
                )
            )
        }
    }

    fun onWalletFilterChanged(walletId: Long?) {
        controlState.update {
            it.copy(filterCriteria = it.filterCriteria.copy(walletId = walletId))
        }
    }

    fun onCategoryFilterChanged(categoryId: Long?) {
        controlState.update {
            it.copy(filterCriteria = it.filterCriteria.copy(categoryId = categoryId))
        }
    }

    fun onDateRangeChanged(startMillis: Long?, endMillis: Long?) {
        controlState.update {
            it.copy(
                filterCriteria = it.filterCriteria.copy(
                    startDateMillis = startMillis,
                    endDateMillis = endMillis
                )
            )
        }
    }

    fun clearAllFilters() {
        controlState.update {
            it.copy(filterCriteria = TransactionFilterCriteria())
        }
    }

    fun selectCalendarDate(dayStartMillis: Long) {
        controlState.update {
            it.copy(selectedDateMillis = DateTimeFormatter.startOfDayLocal(dayStartMillis))
        }
    }

    fun previousMonth() {
        controlState.update { current ->
            val cal = Calendar.getInstance().apply {
                clear()
                set(current.calendarYear, current.calendarMonthZeroBased, 1)
                add(Calendar.MONTH, -1)
            }
            current.copy(
                calendarYear = cal.get(Calendar.YEAR),
                calendarMonthZeroBased = cal.get(Calendar.MONTH),
                selectedDateMillis = cal.timeInMillis
            )
        }
    }

    fun nextMonth() {
        controlState.update { current ->
            val cal = Calendar.getInstance().apply {
                clear()
                set(current.calendarYear, current.calendarMonthZeroBased, 1)
                add(Calendar.MONTH, 1)
            }
            current.copy(
                calendarYear = cal.get(Calendar.YEAR),
                calendarMonthZeroBased = cal.get(Calendar.MONTH),
                selectedDateMillis = cal.timeInMillis
            )
        }
    }

    fun deleteTransactionWithUndo(transactionId: Long) {
        viewModelScope.launch {
            val previousPending = _pendingUndo.value
            if (previousPending != null) {
                undoTimerJob?.cancel()
                transactionRepository.finalizeDeleteTransaction(previousPending.transactionId)
                _pendingUndo.value = null
            }

            when (val result = transactionRepository.softDeleteTransaction(transactionId)) {
                is TransactionDeleteResult.SoftDeleted -> {
                    val tx = result.transaction
                    _pendingUndo.value = PendingUndoDeletion(
                        transactionId = tx.id,
                        categoryName = tx.categoryName,
                        amountRupees = tx.amountRupees,
                        type = tx.type
                    )
                    undoTimerJob = viewModelScope.launch {
                        delay(undoWindowMillis)
                        transactionRepository.finalizeDeleteTransaction(tx.id)
                        if (_pendingUndo.value?.transactionId == tx.id) {
                            _pendingUndo.value = null
                        }
                    }
                }
                TransactionDeleteResult.NotFoundOrAlreadyDeleted -> Unit
            }
        }
    }

    fun undoPendingDelete() {
        val pending = _pendingUndo.value ?: return
        undoTimerJob?.cancel()
        _pendingUndo.value = null
        viewModelScope.launch {
            transactionRepository.undoDeleteTransaction(pending.transactionId)
        }
    }

    fun finalizePendingDeleteNow() {
        val pending = _pendingUndo.value ?: return
        undoTimerJob?.cancel()
        _pendingUndo.value = null
        viewModelScope.launch {
            transactionRepository.finalizeDeleteTransaction(pending.transactionId)
        }
    }

    companion object {
        const val DEFAULT_UNDO_WINDOW_MILLIS = 8_000L
    }
}
