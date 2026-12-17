package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.BudgetAlertLogRow
import com.hisabkitab.app.components.BudgetSnapshotCard
import com.hisabkitab.app.components.CategorySpendingBreakdownRow
import com.hisabkitab.app.components.toAccentColor
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CombinedBudgetDashboardSummary
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.viewmodels.BudgetsDashboardUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BudgetsScreen(
    uiState: BudgetsDashboardUiState,
    onBackClick: () -> Unit,
    onCreateBudgetClick: (BudgetType) -> Unit,
    onOpenOverallBudgetClick: (Long?) -> Unit,
    onViewAllBudgetsClick: () -> Unit,
    onBudgetClick: (Long) -> Unit,
    onOpenBudgetSettingsClick: () -> Unit,
    onTogglePauseResume: (Long, BudgetStatus) -> Unit,
    onMarkAllAlertsRead: () -> Unit,
    onMarkAlertRead: (Long) -> Unit,
    onEditTransactionClick: (Long) -> Unit,
    onClearActionFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.actionMessage, uiState.actionError) {
        val msg = uiState.actionError ?: uiState.actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearActionFeedback()
        }
    }

    val dashboard = uiState.dashboard
    val currency = uiState.currency

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Budgets",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("budgets_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onViewAllBudgetsClick,
                        modifier = Modifier.testTag("budgets_view_all_icon")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ListAlt,
                            contentDescription = "View All Budgets"
                        )
                    }
                    IconButton(
                        onClick = onOpenBudgetSettingsClick,
                        modifier = Modifier.testTag("budgets_settings_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Budget Settings"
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
                onClick = { onCreateBudgetClick(BudgetType.CATEGORY) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("budgets_fab_create")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Create Budget"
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
            if (!uiState.isLoaded) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                val themeColors = LocalHisabKitabColors.current
                val appearance = LocalHisabKitabAppearance.current
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(horizontal = appearance.screenPadding, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
                ) {
                    item {
                        BudgetDashboardHeroCard(
                            summary = dashboard.summary,
                            currency = currency
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Quick Actions",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BudgetQuickActionChip(
                                    label = "Create Budget",
                                    icon = Icons.Rounded.Add,
                                    onClick = { onCreateBudgetClick(BudgetType.CATEGORY) },
                                    testTag = "quick_action_create_budget"
                                )
                                BudgetQuickActionChip(
                                    label = if (dashboard.overallBudget != null) "Overall Budget" else "Add Overall Budget",
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    onClick = { onOpenOverallBudgetClick(dashboard.overallBudget?.budget?.id) },
                                    testTag = "quick_action_overall_budget"
                                )
                                BudgetQuickActionChip(
                                    label = "Category Budget",
                                    icon = Icons.Rounded.Category,
                                    onClick = { onCreateBudgetClick(BudgetType.CATEGORY) },
                                    testTag = "quick_action_category_budget"
                                )
                                BudgetQuickActionChip(
                                    label = "Custom Budget",
                                    icon = Icons.Rounded.Star,
                                    onClick = { onCreateBudgetClick(BudgetType.CUSTOM) },
                                    testTag = "quick_action_custom_budget"
                                )
                                BudgetQuickActionChip(
                                    label = "View All Budgets",
                                    icon = Icons.AutoMirrored.Rounded.ListAlt,
                                    onClick = onViewAllBudgetsClick,
                                    testTag = "quick_action_view_all_budgets"
                                )
                            }
                        }
                    }

                    if (dashboard.recentAlerts.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsActive,
                                            contentDescription = null,
                                            tint = themeColors.warning,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (dashboard.unreadAlertCount > 0) {
                                                "Budget Alerts (${dashboard.unreadAlertCount} unread)"
                                            } else {
                                                "Recent Budget Alerts"
                                            },
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    if (dashboard.unreadAlertCount > 0) {
                                        TextButton(
                                            onClick = onMarkAllAlertsRead,
                                            modifier = Modifier.testTag("mark_all_alerts_read")
                                        ) {
                                            Text("Mark all read")
                                        }
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    dashboard.recentAlerts.take(4).forEach { alert ->
                                        BudgetAlertLogRow(
                                            alert = alert,
                                            onMarkRead = { onMarkAlertRead(alert.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (dashboard.exceededSnapshots.isNotEmpty()) {
                        item {
                            SectionHeaderWithIcon(
                                title = "Exceeded Budgets (${dashboard.exceededSnapshots.size})",
                                icon = Icons.Rounded.ErrorOutline,
                                tint = themeColors.expense
                            )
                        }
                        items(dashboard.exceededSnapshots, key = { "exceeded_${it.budget.id}" }) { snapshot ->
                            BudgetSnapshotCard(
                                snapshot = snapshot,
                                currency = currency,
                                onClick = { onBudgetClick(snapshot.budget.id) }
                            )
                        }
                    }

                    if (dashboard.approachingSnapshots.isNotEmpty()) {
                        item {
                            SectionHeaderWithIcon(
                                title = "Approaching Limits (${dashboard.approachingSnapshots.size})",
                                icon = Icons.Rounded.WarningAmber,
                                tint = themeColors.warning
                            )
                        }
                        items(dashboard.approachingSnapshots, key = { "approaching_${it.budget.id}" }) { snapshot ->
                            BudgetSnapshotCard(
                                snapshot = snapshot,
                                currency = currency,
                                onClick = { onBudgetClick(snapshot.budget.id) }
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Active Budgets (${dashboard.activeSnapshots.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(
                                onClick = onViewAllBudgetsClick,
                                modifier = Modifier.testTag("budgets_manage_all_button")
                            ) {
                                Text("Manage All")
                            }
                        }
                    }

                    if (dashboard.activeSnapshots.isEmpty()) {
                        item {
                            EmptyBudgetsDashboardCard(
                                onCreateOverall = { onOpenOverallBudgetClick(null) },
                                onCreateCategory = { onCreateBudgetClick(BudgetType.CATEGORY) },
                                onCreateCustom = { onCreateBudgetClick(BudgetType.CUSTOM) }
                            )
                        }
                    } else {
                        items(dashboard.activeSnapshots, key = { "active_${it.budget.id}" }) { snapshot ->
                            BudgetSnapshotCard(
                                snapshot = snapshot,
                                currency = currency,
                                onClick = { onBudgetClick(snapshot.budget.id) },
                                trailingAction = {
                                    IconButton(
                                        onClick = { onTogglePauseResume(snapshot.budget.id, snapshot.budget.status) },
                                        modifier = Modifier.testTag("pause_budget_${snapshot.budget.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (snapshot.budget.status == BudgetStatus.PAUSED) {
                                                Icons.Rounded.PlayArrow
                                            } else {
                                                Icons.Rounded.Pause
                                            },
                                            contentDescription = "Pause or Resume Budget"
                                        )
                                    }
                                }
                            )
                        }
                    }

                    if (dashboard.categoryBreakdown.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Category-Wise Spending",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    dashboard.categoryBreakdown.forEach { cat ->
                                        CategorySpendingBreakdownRow(
                                            item = cat,
                                            currency = currency
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (dashboard.recentBudgetTransactions.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Recent Budget Activity",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    dashboard.recentBudgetTransactions.forEach { txWithWallet ->
                                        val tx = txWithWallet.transaction
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onEditTransactionClick(tx.id) }
                                                .padding(vertical = 8.dp, horizontal = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = tx.categoryName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "${txWithWallet.walletName} • ${DateTimeFormatter.formatDate(tx.transactionDateMillis)}" +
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
                }
            }
        }
    }
}

@Composable
private fun BudgetDashboardHeroCard(
    summary: CombinedBudgetDashboardSummary,
    currency: CurrencyOption
) {
    val scheme = MaterialTheme.colorScheme
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val isDarkSurface = themeColors.isDark || scheme.background.luminance() < 0.45f
    val gradientBrush = if (isDarkSurface) {
        Brush.linearGradient(
            colors = listOf(
                scheme.surfaceContainerHighest,
                scheme.primaryContainer,
                scheme.surfaceContainerHigh
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                lerp(scheme.primary, Color.Black, 0.25f),
                scheme.primary,
                lerp(scheme.primary, scheme.tertiary, 0.42f)
            )
        )
    }
    val heroForeground = if (isDarkSurface) scheme.onSurface else scheme.onPrimary
    val heroBorder = if (isDarkSurface) scheme.primary.copy(alpha = 0.45f) else scheme.secondary.copy(alpha = 0.35f)
    val chipBg = if (isDarkSurface) scheme.surface.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.14f)
    val trackColor = if (isDarkSurface) scheme.onSurface.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.18f)
    val positiveTint = if (isDarkSurface) themeColors.income else Color(0xFF6EE7B7)
    val negativeTint = if (isDarkSurface) themeColors.expense else Color(0xFFFCA5A5)
    val warnTint = if (isDarkSurface) themeColors.warning else lerp(scheme.secondaryContainer, Color.White, 0.35f)

    val fraction = if (summary.totalBudgetRupees <= 0L) {
        0f
    } else {
        (summary.totalSpentRupees.toFloat() / summary.totalBudgetRupees.toFloat()).coerceIn(0f, 1f)
    }
    val barColor = when {
        summary.overallOverspentRupees > 0L -> negativeTint
        summary.overallPercentage >= 75 -> warnTint
        else -> positiveTint
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = appearance.cardShape,
        border = BorderStroke(1.dp, heroBorder),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .background(gradientBrush)
                .padding(appearance.cardPadding + 4.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Total Budget Allocation",
                            style = MaterialTheme.typography.labelLarge,
                            color = heroForeground.copy(alpha = 0.8f)
                        )
                        Text(
                            text = CurrencyFormatter.formatRupees(summary.totalBudgetRupees, currency),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = heroForeground
                        )
                    }
                    Surface(
                        color = chipBg,
                        shape = appearance.innerShape
                    ) {
                        Text(
                            text = "${summary.overallPercentage}% Used",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = barColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { fraction },
                    color = barColor,
                    trackColor = trackColor,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroBudgetMetricBox(
                        label = "Total Spent",
                        value = CurrencyFormatter.formatRupees(summary.totalSpentRupees, currency),
                        tint = negativeTint,
                        foreground = heroForeground,
                        boxColor = chipBg,
                        modifier = Modifier.weight(1f)
                    )
                    HeroBudgetMetricBox(
                        label = if (summary.overallOverspentRupees > 0L) "Overspent" else "Remaining",
                        value = CurrencyFormatter.formatRupees(
                            if (summary.overallOverspentRupees > 0L) {
                                summary.overallOverspentRupees
                            } else {
                                summary.remainingBudgetRupees
                            },
                            currency
                        ),
                        tint = if (summary.overallOverspentRupees > 0L) negativeTint else positiveTint,
                        foreground = heroForeground,
                        boxColor = chipBg,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroCountBadge("Active", summary.activeBudgetCount, heroForeground, chipBg, Modifier.weight(1f))
                    HeroCountBadge("Near Limit", summary.approachingBudgetCount, heroForeground, chipBg, Modifier.weight(1f))
                    HeroCountBadge("Exceeded", summary.exceededBudgetCount, heroForeground, chipBg, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HeroBudgetMetricBox(
    label: String,
    value: String,
    tint: Color,
    foreground: Color,
    boxColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(LocalHisabKitabAppearance.current.innerShape)
            .background(boxColor)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = foreground.copy(alpha = 0.78f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

@Composable
private fun HeroCountBadge(
    label: String,
    count: Int,
    foreground: Color,
    boxColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(boxColor)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = foreground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = foreground.copy(alpha = 0.78f)
        )
    }
}

@Composable
private fun BudgetQuickActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SectionHeaderWithIcon(
    title: String,
    icon: ImageVector,
    tint: Color
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = tint
        )
    }
}

@Composable
private fun EmptyBudgetsDashboardCard(
    onCreateOverall: () -> Unit,
    onCreateCategory: () -> Unit,
    onCreateCustom: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PieChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(38.dp)
            )
            Text(
                text = "No Active Budgets Yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Set an Overall spending limit, individual Category caps, or flexible Custom budgets for projects and trips.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onCreateOverall,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_create_overall_budget")
            ) {
                Text("Create Overall Budget")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCreateCategory,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Category Budget")
                }
                OutlinedButton(
                    onClick = onCreateCustom,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Custom Budget")
                }
            }
        }
    }
}
