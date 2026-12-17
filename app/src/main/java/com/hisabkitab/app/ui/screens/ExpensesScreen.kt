package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.TransactionItemCard
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.navigation.HisabKitabDestination
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.viewmodels.HomeDashboardUiState
import com.hisabkitab.app.viewmodels.PendingUndoDeletion
import com.hisabkitab.app.viewmodels.TransactionsUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpensesScreen(
    homeUiState: HomeDashboardUiState,
    transactionsUiState: TransactionsUiState,
    pendingUndo: PendingUndoDeletion?,
    onAddExpenseClick: () -> Unit,
    onEditTransactionClick: (Long) -> Unit,
    onDeleteTransactionClick: (Long) -> Unit,
    onUndoDeleteClick: () -> Unit,
    onDismissUndoSnackbar: () -> Unit,
    onNavigate: (HisabKitabDestination) -> Unit,
    onBackClick: () -> Unit,
    onOpenExpenseCategories: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val appearance = LocalHisabKitabAppearance.current
    val themeColors = LocalHisabKitabColors.current
    val currency = homeUiState.currency

    val categoryIconsById = remember(transactionsUiState.categories) {
        transactionsUiState.categories.associate { it.id to it.iconKey }
    }

    val expenseRecurringCount = remember(homeUiState.activeRecurringSchedules) {
        homeUiState.activeRecurringSchedules.count {
            it.schedule.type == TransactionType.EXPENSE &&
                it.schedule.status == RecurringStatus.ACTIVE
        }
    }

    LaunchedEffect(pendingUndo) {
        if (pendingUndo == null) {
            snackbarHostState.currentSnackbarData?.dismiss()
        } else {
            val formattedAmount = CurrencyFormatter.formatRupees(
                pendingUndo.amountRupees,
                transactionsUiState.currency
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
                        text = "Expenses",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenExpenseCategories,
                        modifier = Modifier.testTag("expense_categories_action")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Category,
                            contentDescription = "Manage Expense Categories"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddExpenseClick,
                modifier = Modifier.testTag("expense_add_button"),
                containerColor = themeColors.expense,
                contentColor = MaterialTheme.colorScheme.onError
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add Expense"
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
            ) {
                item {
                    Surface(
                        shape = appearance.cardShape,
                        color = themeColors.expenseContainer.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            themeColors.expense.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expense_hero_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(appearance.cardPadding + 4.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        color = themeColors.expense.copy(alpha = 0.16f),
                                        shape = appearance.innerShape,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.ShoppingBag,
                                                contentDescription = null,
                                                tint = themeColors.expense,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "This Month's Spending",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = CurrencyFormatter.formatRupees(
                                                homeUiState.monthlyExpenseRupees,
                                                currency
                                            ),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = themeColors.expense
                                        )
                                    }
                                }
                                Button(
                                    onClick = onAddExpenseClick,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Add",
                                        modifier = Modifier.padding(start = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = appearance.innerShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "All-Time Recorded",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = CurrencyFormatter.formatRupees(
                                                homeUiState.overview.totalExpenseRupees,
                                                currency
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Surface(
                                    shape = appearance.innerShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        val budgetSummary = homeUiState.budgetDashboardData.summary
                                        Text(
                                            text = if (budgetSummary.activeBudgetCount > 0) {
                                                "Active Budgets Used"
                                            } else {
                                                "Entries / Recurring"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (budgetSummary.activeBudgetCount > 0) {
                                                "${budgetSummary.overallPercentage}% • ${budgetSummary.activeBudgetCount} active"
                                            } else {
                                                "${transactionsUiState.filteredCount} entries • $expenseRecurringCount bills"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            homeUiState.monthlyExpenseComparison?.takeIf { it.hasComparison }?.let { cmp ->
                                val deltaText = if (cmp.deltaRupees >= 0L) {
                                    "+${CurrencyFormatter.formatRupees(cmp.deltaRupees, currency)}"
                                } else {
                                    CurrencyFormatter.formatRupees(cmp.deltaRupees, currency)
                                }
                                val pctText = cmp.deltaPercent?.let { pct ->
                                    val prefix = if (pct > 0) "+" else ""
                                    " ($prefix$pct%)"
                                }.orEmpty()
                                Text(
                                    text = "vs previous month: $deltaText$pctText",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (homeUiState.spendingCategories.isNotEmpty()) {
                    item {
                        Surface(
                            shape = appearance.cardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(appearance.cardPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Top Spending Categories (This Month)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    TextButton(
                                        onClick = onOpenExpenseCategories,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Categories")
                                    }
                                }
                                homeUiState.spendingCategories.take(5).forEach { cat ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${cat.categoryName} (${cat.sharePercentage}%)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = CurrencyFormatter.formatRupees(
                                                    cat.amountRupees,
                                                    currency
                                                ),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = themeColors.expense
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { (cat.sharePercentage / 100f).coerceIn(0f, 1f) },
                                            color = themeColors.expense,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            strokeCap = StrokeCap.Round,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = appearance.cardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(appearance.cardPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Related Shortcuts",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onOpenExpenseCategories,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("link_expense_categories")
                                ) {
                                    Icon(Icons.Rounded.Category, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Expense Categories", modifier = Modifier.padding(start = 6.dp))
                                }
                                FilledTonalButton(
                                    onClick = { onNavigate(HisabKitabDestination.Budgets) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("link_budgets")
                                ) {
                                    Icon(Icons.Rounded.PieChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Budgets", modifier = Modifier.padding(start = 6.dp))
                                }
                                FilledTonalButton(
                                    onClick = { onNavigate(HisabKitabDestination.RecurringTransactions) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("link_recurring")
                                ) {
                                    Icon(Icons.Rounded.EventRepeat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Recurring", modifier = Modifier.padding(start = 6.dp))
                                }
                                FilledTonalButton(
                                    onClick = { onNavigate(HisabKitabDestination.Transactions) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("link_transactions")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("All Transactions", modifier = Modifier.padding(start = 6.dp))
                                }
                                FilledTonalButton(
                                    onClick = { onNavigate(HisabKitabDestination.Wallets) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("link_wallets")
                                ) {
                                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Wallets", modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recorded Expenses (${transactionsUiState.filteredCount})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = onAddExpenseClick,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("+ Record Expense")
                        }
                    }
                }

                if (transactionsUiState.isLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (transactionsUiState.dateGroups.isEmpty()) {
                    item {
                        Surface(
                            shape = appearance.cardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingBag,
                                    contentDescription = null,
                                    tint = themeColors.expense,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "No expenses recorded yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Record daily purchases, bills, or household expenses to see category breakdowns and budget usage.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onAddExpenseClick,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Add First Expense")
                                }
                            }
                        }
                    }
                } else {
                    transactionsUiState.dateGroups.forEach { group ->
                        item(key = "expense_group_${group.dayStartMillis}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "-${CurrencyFormatter.formatRupees(group.dailyExpenseRupees, currency)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = themeColors.expense,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        items(
                            items = group.transactions,
                            key = { "expense_tx_${it.transaction.id}" }
                        ) { item ->
                            TransactionItemCard(
                                item = item,
                                currency = currency,
                                onEditClick = { onEditTransactionClick(item.transaction.id) },
                                onDeleteClick = { onDeleteTransactionClick(item.transaction.id) },
                                showDate = true,
                                categoryIconKey = categoryIconsById[item.transaction.categoryId]
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }
}
