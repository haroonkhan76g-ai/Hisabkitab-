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
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.WorkOutline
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
fun IncomeScreen(
    homeUiState: HomeDashboardUiState,
    transactionsUiState: TransactionsUiState,
    pendingUndo: PendingUndoDeletion?,
    onAddIncomeClick: () -> Unit,
    onEditTransactionClick: (Long) -> Unit,
    onDeleteTransactionClick: (Long) -> Unit,
    onUndoDeleteClick: () -> Unit,
    onDismissUndoSnackbar: () -> Unit,
    onNavigate: (HisabKitabDestination) -> Unit,
    onBackClick: () -> Unit,
    onOpenCategoriesTab: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val appearance = LocalHisabKitabAppearance.current
    val themeColors = LocalHisabKitabColors.current
    val currency = homeUiState.currency

    val categoryIconsById = remember(transactionsUiState.categories) {
        transactionsUiState.categories.associate { it.id to it.iconKey }
    }

    val incomeRecurringCount = remember(homeUiState.activeRecurringSchedules) {
        homeUiState.activeRecurringSchedules.count {
            it.schedule.type == TransactionType.INCOME &&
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
                        text = "Income",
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
                        onClick = { onOpenCategoriesTab(1) },
                        modifier = Modifier.testTag("income_sources_action")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkOutline,
                            contentDescription = "Manage Income Sources"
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
                onClick = onAddIncomeClick,
                modifier = Modifier.testTag("income_add_button"),
                containerColor = themeColors.income,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add Income"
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
                        color = themeColors.incomeContainer.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            themeColors.income.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("income_hero_card")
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
                                        color = themeColors.income.copy(alpha = 0.16f),
                                        shape = appearance.innerShape,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                                contentDescription = null,
                                                tint = themeColors.income,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "This Month's Income",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = CurrencyFormatter.formatRupees(
                                                homeUiState.monthlyIncomeRupees,
                                                currency
                                            ),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = themeColors.income
                                        )
                                    }
                                }
                                Button(
                                    onClick = onAddIncomeClick,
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
                                                homeUiState.overview.totalIncomeRupees,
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
                                        Text(
                                            text = "Entries / Recurring",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${transactionsUiState.filteredCount} entries • $incomeRecurringCount active",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            homeUiState.monthlyIncomeComparison?.takeIf { it.hasComparison }?.let { cmp ->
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
                                    color = if (cmp.deltaRupees >= 0L) {
                                        themeColors.income
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                if (homeUiState.incomeSources.isNotEmpty()) {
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
                                        text = "Top Income Sources (This Month)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    TextButton(
                                        onClick = { onOpenCategoriesTab(1) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Manage")
                                    }
                                }
                                homeUiState.incomeSources.take(5).forEach { source ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${source.sourceName} (${source.sharePercentage}%)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = CurrencyFormatter.formatRupees(
                                                    source.amountRupees,
                                                    currency
                                                ),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = themeColors.income
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { (source.sharePercentage / 100f).coerceIn(0f, 1f) },
                                            color = themeColors.income,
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
                                    onClick = { onOpenCategoriesTab(0) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("link_income_categories")
                                ) {
                                    Icon(Icons.Rounded.Category, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Income Categories", modifier = Modifier.padding(start = 6.dp))
                                }
                                FilledTonalButton(
                                    onClick = { onOpenCategoriesTab(1) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("link_income_sources")
                                ) {
                                    Icon(Icons.Rounded.WorkOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Income Sources", modifier = Modifier.padding(start = 6.dp))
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
                                FilledTonalButton(
                                    onClick = { onNavigate(HisabKitabDestination.Savings) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("link_savings")
                                ) {
                                    Icon(Icons.Rounded.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Savings", modifier = Modifier.padding(start = 6.dp))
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
                            text = "Recorded Income (${transactionsUiState.filteredCount})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = onAddIncomeClick,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("+ Record Income")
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
                                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = themeColors.income,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "No income recorded yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Record salary, business earnings, or freelance payouts to track monthly inflows.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onAddIncomeClick,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Add First Income")
                                }
                            }
                        }
                    }
                } else {
                    transactionsUiState.dateGroups.forEach { group ->
                        item(key = "income_group_${group.dayStartMillis}") {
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
                                    text = "+${CurrencyFormatter.formatRupees(group.dailyIncomeRupees, currency)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = themeColors.income,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        items(
                            items = group.transactions,
                            key = { "income_tx_${it.transaction.id}" }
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
