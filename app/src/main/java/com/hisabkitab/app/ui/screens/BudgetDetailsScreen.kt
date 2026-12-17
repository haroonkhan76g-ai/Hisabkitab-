package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.BudgetAlertLogRow
import com.hisabkitab.app.components.BudgetStatusBadge
import com.hisabkitab.app.components.CategorySpendingBreakdownRow
import com.hisabkitab.app.components.DeleteBudgetConfirmationDialog
import com.hisabkitab.app.components.toAccentColor
import com.hisabkitab.app.components.toImageVector
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.viewmodels.BudgetDetailsUiState
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BudgetDetailsScreen(
    uiState: BudgetDetailsUiState,
    onBackClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    onSetStatus: (BudgetStatus) -> Unit,
    onDeleteBudget: () -> Unit,
    onReassignExpenseToBudget: (transactionId: Long, targetBudgetId: Long) -> Unit,
    onEditTransactionClick: (Long) -> Unit,
    onClearActionFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.actionMessage, uiState.actionError) {
        val msg = uiState.actionError ?: uiState.actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearActionFeedback()
        }
    }

    val details = uiState.details
    val currency = uiState.currency

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = details?.snapshot?.budget?.name ?: "Budget Details",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("budget_details_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (details != null) {
                        IconButton(
                            onClick = { onEditClick(details.snapshot.budget.id) },
                            modifier = Modifier.testTag("budget_details_edit")
                        ) {
                            Icon(imageVector = Icons.Rounded.Edit, contentDescription = "Edit Budget")
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("budget_details_delete")
                        ) {
                            Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = "Delete Budget")
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!uiState.isLoaded) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (details == null || uiState.notFound) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Budget not found", style = MaterialTheme.typography.headlineSmall)
                    Button(onClick = onBackClick) {
                        Text("Back")
                    }
                }
            } else {
                val snapshot = details.snapshot
                val budget = snapshot.budget
                val themeColors = LocalHisabKitabColors.current
                val appearance = LocalHisabKitabAppearance.current
                val accent = budget.color.toAccentColor()
                val progressColor = when {
                    budget.status == BudgetStatus.PAUSED -> MaterialTheme.colorScheme.outline
                    snapshot.isExceeded -> themeColors.expense
                    snapshot.isApproachingLimit -> themeColors.warning
                    else -> accent
                }
                val fraction = if (snapshot.effectiveLimitRupees <= 0L) {
                    if (snapshot.spentRupees > 0L) 1f else 0f
                } else {
                    (snapshot.spentRupees.toFloat() / snapshot.effectiveLimitRupees.toFloat()).coerceIn(0f, 1f)
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(horizontal = appearance.screenPadding, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
                ) {
                    item {
                        Surface(
                            shape = appearance.cardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        ) {
                            Column(
                                modifier = Modifier.padding(appearance.cardPadding),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = accent.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.size(46.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = budget.icon.toImageVector(),
                                                    contentDescription = budget.name,
                                                    tint = accent
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = budget.budgetType.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = accent
                                            )
                                            Text(
                                                text = snapshot.periodWindow.periodLabel,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${DateTimeFormatter.formatDate(snapshot.periodWindow.startMillis)} – ${DateTimeFormatter.formatDate(snapshot.periodWindow.endMillis)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    BudgetStatusBadge(snapshot = snapshot)
                                }

                                LinearProgressIndicator(
                                    progress = { fraction },
                                    color = progressColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    DetailStatColumn(
                                        label = "Base Limit",
                                        value = CurrencyFormatter.formatRupees(snapshot.baseBudgetRupees, currency)
                                    )
                                    DetailStatColumn(
                                        label = "Rollover",
                                        value = when {
                                            snapshot.carriedForwardRupees > 0L -> "+${CurrencyFormatter.formatRupees(snapshot.carriedForwardRupees, currency)}"
                                            snapshot.carriedForwardRupees < 0L -> "-${CurrencyFormatter.formatRupees(abs(snapshot.carriedForwardRupees), currency)}"
                                            else -> CurrencyFormatter.formatRupees(0L, currency)
                                        }
                                    )
                                    DetailStatColumn(
                                        label = "Effective",
                                        value = CurrencyFormatter.formatRupees(snapshot.effectiveLimitRupees, currency)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    DetailStatColumn(
                                        label = "Spent",
                                        value = CurrencyFormatter.formatRupees(snapshot.spentRupees, currency),
                                        valueColor = if (snapshot.isExceeded) themeColors.expense else MaterialTheme.colorScheme.onSurface
                                    )
                                    DetailStatColumn(
                                        label = if (snapshot.overspentRupees > 0L) "Overspent" else "Remaining",
                                        value = CurrencyFormatter.formatRupees(
                                            if (snapshot.overspentRupees > 0L) snapshot.overspentRupees else snapshot.remainingRupees,
                                            currency
                                        ),
                                        valueColor = if (snapshot.overspentRupees > 0L) themeColors.expense else themeColors.income
                                    )
                                    DetailStatColumn(
                                        label = "Usage",
                                        value = "${snapshot.percentageUsed}%",
                                        valueColor = progressColor
                                    )
                                }

                                if (!budget.description.isNullOrBlank()) {
                                    Text(
                                        text = budget.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onEditClick(budget.id) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(imageVector = Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(" Edit", modifier = Modifier.padding(start = 4.dp))
                                    }
                                    if (budget.status != BudgetStatus.COMPLETED) {
                                        OutlinedButton(
                                            onClick = {
                                                val target = if (budget.status == BudgetStatus.PAUSED) {
                                                    BudgetStatus.ACTIVE
                                                } else {
                                                    BudgetStatus.PAUSED
                                                }
                                                onSetStatus(target)
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("details_toggle_pause")
                                        ) {
                                            Icon(
                                                imageVector = if (budget.status == BudgetStatus.PAUSED) {
                                                    Icons.Rounded.PlayArrow
                                                } else {
                                                    Icons.Rounded.Pause
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (budget.status == BudgetStatus.PAUSED) " Resume" else " Pause",
                                                modifier = Modifier.padding(start = 4.dp)
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onSetStatus(BudgetStatus.COMPLETED) },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("details_mark_completed")
                                        ) {
                                            Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text(" Complete", modifier = Modifier.padding(start = 4.dp))
                                        }
                                    } else {
                                        Button(
                                            onClick = { onSetStatus(BudgetStatus.ACTIVE) },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("Reactivate")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Rules & Scope", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Period: ${budget.periodType.label} • Rollover: ${budget.rolloverMode.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (budget.budgetType == BudgetType.CUSTOM) {
                                    Text(
                                        text = "Overlap Handling: ${budget.overlapMode.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (budget.budgetType == BudgetType.OVERALL) {
                                        "Categories: All expense categories"
                                    } else {
                                        "Categories: ${details.categories.joinToString(", ") { it.name }.ifEmpty { "None" }}"
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = if (details.excludedWallets.isEmpty()) {
                                        "Excluded Wallets: None (all wallets included)"
                                    } else {
                                        "Excluded Wallets: ${details.excludedWallets.joinToString(", ") { it.name }}"
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    if (details.overlapOptions.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("Overlapping Custom Budget Expenses", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "These expenses match multiple Custom Budgets. When using Single-Selected overlap mode, pick which Custom Budget counts each expense.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    details.overlapOptions.forEach { option ->
                                        val tx = option.transaction
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${tx.categoryName} (${DateTimeFormatter.formatDate(tx.transactionDateMillis)})",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = CurrencyFormatter.formatRupees(tx.amountRupees, currency),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                option.matchingCustomBudgets.forEach { candidate ->
                                                    FilterChip(
                                                        selected = option.assignedBudgetId == candidate.id,
                                                        onClick = {
                                                            onReassignExpenseToBudget(tx.id, candidate.id)
                                                        },
                                                        label = { Text(candidate.name) },
                                                        modifier = Modifier.testTag("reassign_tx_${tx.id}_to_${candidate.id}")
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (details.categoryBreakdown.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Category Breakdown", style = MaterialTheme.typography.titleMedium)
                                    details.categoryBreakdown.forEach { cat ->
                                        CategorySpendingBreakdownRow(item = cat, currency = currency)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Included Expenses (${details.includedTransactions.size})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (details.includedTransactions.isEmpty()) {
                                    Text(
                                        text = "No eligible expenses recorded in this period yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    details.includedTransactions.forEach { item ->
                                        val tx = item.transaction
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onEditTransactionClick(tx.id) }
                                                .padding(vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = tx.categoryName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = "${item.walletName} • ${DateTimeFormatter.formatDate(tx.transactionDateMillis)}" +
                                                        (tx.description?.let { " • $it" } ?: ""),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "-${CurrencyFormatter.formatRupees(tx.amountRupees, currency)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = themeColors.expense
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (details.periodHistory.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Period History", style = MaterialTheme.typography.titleMedium)
                                    details.periodHistory.forEach { period ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = period.periodLabel + if (period.isClosed) " (Closed)" else " (Current)",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = "Effective: ${CurrencyFormatter.formatRupees(period.effectiveBudgetRupees, currency)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            val spentDisplay = period.closedSpentRupees ?: snapshot.spentRupees
                                            Text(
                                                text = "Spent ${CurrencyFormatter.formatRupees(spentDisplay, currency)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (details.alertsForBudget.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Alert Log", style = MaterialTheme.typography.titleMedium)
                                    details.alertsForBudget.forEach { alert ->
                                        BudgetAlertLogRow(alert = alert)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && details != null) {
        DeleteBudgetConfirmationDialog(
            budgetName = details.snapshot.budget.name,
            onConfirm = {
                showDeleteConfirm = false
                onDeleteBudget()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun DetailStatColumn(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}
