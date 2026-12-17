package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.TransactionCalendarCard
import com.hisabkitab.app.components.TransactionFilterSheet
import com.hisabkitab.app.components.TransactionItemCard
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.viewmodels.PendingUndoDeletion
import com.hisabkitab.app.viewmodels.TransactionHistoryViewMode
import com.hisabkitab.app.viewmodels.TransactionsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    uiState: TransactionsUiState,
    pendingUndo: PendingUndoDeletion?,
    onAddTransactionClick: () -> Unit,
    onEditTransactionClick: (Long) -> Unit,
    onDeleteTransactionClick: (Long) -> Unit,
    onUndoDeleteClick: () -> Unit,
    onDismissUndoSnackbar: () -> Unit,
    onViewModeChanged: (TransactionHistoryViewMode) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onTypeFilterChanged: (TransactionType?) -> Unit,
    onWalletFilterChanged: (Long?) -> Unit,
    onCategoryFilterChanged: (Long?) -> Unit,
    onDateRangeChanged: (Long?, Long?) -> Unit,
    onClearAllFilters: () -> Unit,
    onCalendarDateSelected: (Long) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenRecurringClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showFilterSheet by remember { mutableStateOf(false) }

    val categoryIconsById = remember(uiState.categories) {
        uiState.categories.associate { it.id to it.iconKey }
    }

    LaunchedEffect(pendingUndo) {
        if (pendingUndo == null) {
            snackbarHostState.currentSnackbarData?.dismiss()
        } else {
            val formattedAmount = CurrencyFormatter.formatRupees(
                pendingUndo.amountRupees,
                uiState.currency
            )
            val result = snackbarHostState.showSnackbar(
                message = "Deleted ${pendingUndo.categoryName} ($formattedAmount)",
                actionLabel = "Undo",
                duration = SnackbarDuration.Indefinite
            )
            when (result) {
                SnackbarResult.ActionPerformed -> onUndoDeleteClick()
                SnackbarResult.Dismissed -> onDismissUndoSnackbar()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Transactions",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    IconButton(
                        onClick = onOpenRecurringClick,
                        modifier = Modifier.testTag("tx_open_recurring_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventRepeat,
                            contentDescription = "Recurring transactions"
                        )
                    }
                    IconButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier.testTag("tx_filter_button")
                    ) {
                        BadgedBox(
                            badge = {
                                val count = uiState.filterCriteria.activeFilterCount
                                if (count > 0) {
                                    Badge { Text(count.toString()) }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = "Filter transactions"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTransactionClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_transaction")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add Transaction"
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                val appearance = LocalHisabKitabAppearance.current
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 700.dp),
                    contentPadding = PaddingValues(
                        start = appearance.screenPadding,
                        end = appearance.screenPadding,
                        top = 8.dp,
                        bottom = 92.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
                ) {
                    item {
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SegmentedButton(
                                selected = uiState.viewMode == TransactionHistoryViewMode.LIST,
                                onClick = { onViewModeChanged(TransactionHistoryViewMode.LIST) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                icon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.testTag("tx_view_mode_list")
                            ) {
                                Text("List View")
                            }
                            SegmentedButton(
                                selected = uiState.viewMode == TransactionHistoryViewMode.CALENDAR,
                                onClick = { onViewModeChanged(TransactionHistoryViewMode.CALENDAR) },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.testTag("tx_view_mode_calendar")
                            ) {
                                Text("Calendar View")
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = uiState.filterCriteria.searchQuery,
                            onValueChange = onSearchQueryChanged,
                            placeholder = { Text("Search description or category...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search"
                                )
                            },
                            trailingIcon = {
                                if (uiState.filterCriteria.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChanged("") }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear search"
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_search_input")
                        )
                    }

                    if (uiState.filterCriteria.hasActiveFilters) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${uiState.filterCriteria.activeFilterCount} filter(s) active • ${uiState.filteredCount} matching",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    TextButton(
                                        onClick = onClearAllFilters,
                                        modifier = Modifier.testTag("tx_clear_filters_inline")
                                    ) {
                                        Text("Clear All")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        HistorySummaryCard(
                            incomeRupees = uiState.filteredTotalIncomeRupees,
                            expenseRupees = uiState.filteredTotalExpenseRupees,
                            count = uiState.filteredCount,
                            currency = uiState.currency
                        )
                    }

                    if (uiState.viewMode == TransactionHistoryViewMode.LIST) {
                        if (uiState.dateGroups.isEmpty()) {
                            item {
                                TransactionsEmptyState(
                                    hasActiveFilters = uiState.filterCriteria.hasActiveFilters,
                                    onAddTransactionClick = onAddTransactionClick,
                                    onClearAllFilters = onClearAllFilters
                                )
                            }
                        } else {
                            uiState.dateGroups.forEach { group ->
                                item(key = "header_${group.dayStartMillis}") {
                                    DateGroupHeaderRow(
                                        label = group.label,
                                        dailyIncomeRupees = group.dailyIncomeRupees,
                                        dailyExpenseRupees = group.dailyExpenseRupees,
                                        currency = uiState.currency
                                    )
                                }
                                items(
                                    items = group.transactions,
                                    key = { it.transaction.id }
                                ) { item ->
                                    TransactionItemCard(
                                        item = item,
                                        currency = uiState.currency,
                                        categoryIconKey = item.transaction.categoryId?.let {
                                            categoryIconsById[it]
                                        },
                                        onEditClick = { onEditTransactionClick(item.transaction.id) },
                                        onDeleteClick = { onDeleteTransactionClick(item.transaction.id) }
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            TransactionCalendarCard(
                                year = uiState.calendarYear,
                                monthZeroBased = uiState.calendarMonthZeroBased,
                                selectedDateMillis = uiState.selectedDateMillis,
                                daySummaries = uiState.calendarDaySummaries,
                                onSelectDate = onCalendarDateSelected,
                                onPreviousMonth = onPreviousMonth,
                                onNextMonth = onNextMonth
                            )
                        }

                        item {
                            DateGroupHeaderRow(
                                label = DateTimeFormatter.relativeDateLabel(uiState.selectedDateMillis),
                                dailyIncomeRupees = uiState.selectedDayIncomeRupees,
                                dailyExpenseRupees = uiState.selectedDayExpenseRupees,
                                currency = uiState.currency
                            )
                        }

                        if (uiState.selectedDayTransactions.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "No transactions on ${DateTimeFormatter.formatDate(uiState.selectedDateMillis)}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Select another highlighted date or add a transaction.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(
                                items = uiState.selectedDayTransactions,
                                key = { "cal_${it.transaction.id}" }
                            ) { item ->
                                TransactionItemCard(
                                    item = item,
                                    currency = uiState.currency,
                                    categoryIconKey = item.transaction.categoryId?.let {
                                        categoryIconsById[it]
                                    },
                                    onEditClick = { onEditTransactionClick(item.transaction.id) },
                                    onDeleteClick = { onDeleteTransactionClick(item.transaction.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        TransactionFilterSheet(
            criteria = uiState.filterCriteria,
            wallets = uiState.wallets,
            categories = uiState.categories,
            onTypeSelected = onTypeFilterChanged,
            onWalletSelected = onWalletFilterChanged,
            onCategorySelected = onCategoryFilterChanged,
            onDateRangeSelected = onDateRangeChanged,
            onClearAll = onClearAllFilters,
            onDismiss = { showFilterSheet = false }
        )
    }
}

@Composable
private fun HistorySummaryCard(
    incomeRupees: Long,
    expenseRupees: Long,
    count: Int,
    currency: CurrencyOption
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = appearance.cardPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Income",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = CurrencyFormatter.formatRupees(incomeRupees, currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.income
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Expenses",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = CurrencyFormatter.formatRupees(expenseRupees, currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.expense
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Entries",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun DateGroupHeaderRow(
    label: String,
    dailyIncomeRupees: Long,
    dailyExpenseRupees: Long,
    currency: CurrencyOption
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        val themeColors = LocalHisabKitabColors.current
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (dailyIncomeRupees > 0L) {
                Text(
                    text = "+${CurrencyFormatter.formatRupees(dailyIncomeRupees, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = themeColors.income
                )
            }
            if (dailyExpenseRupees > 0L) {
                Text(
                    text = "-${CurrencyFormatter.formatRupees(dailyExpenseRupees, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = themeColors.expense
                )
            }
        }
    }
}

@Composable
private fun TransactionsEmptyState(
    hasActiveFilters: Boolean,
    onAddTransactionClick: () -> Unit,
    onClearAllFilters: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transactions_empty_state"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.size(60.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Text(
                text = if (hasActiveFilters) "No Matching Transactions" else "No Transactions Yet",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = if (hasActiveFilters) {
                    "Try adjusting your search keywords or clearing active filters."
                } else {
                    "Record your daily income and expenses to keep every wallet balance updated automatically."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            if (hasActiveFilters) {
                OutlinedButton(
                    onClick = onClearAllFilters,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Clear All Filters")
                }
            } else {
                Button(
                    onClick = onAddTransactionClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("empty_add_transaction_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Add Your First Transaction")
                }
            }
        }
    }
}
