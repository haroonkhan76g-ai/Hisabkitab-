package com.hisabkitab.app.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.BudgetAlertLogEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.DashboardCardType
import com.hisabkitab.app.models.DashboardQuickActionType
import com.hisabkitab.app.models.FinancialReminderRecord
import com.hisabkitab.app.models.FinancialReminderStatus
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringScheduleOverview
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.navigation.HisabKitabDestination
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.BudgetProgressSnapshot
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DashboardLocalizedStrings
import com.hisabkitab.app.utilities.DashboardStrings
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.ReportStrings
import com.hisabkitab.app.utilities.SavingsCalculator
import com.hisabkitab.app.viewmodels.HomeDashboardUiState

@Composable
fun ReorderableDashboardCardFrame(
    cardType: DashboardCardType,
    isReorderMode: Boolean,
    isDragging: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canHide: Boolean,
    labels: DashboardLocalizedStrings,
    dragHandleModifier: Modifier,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val borderColor = if (isDragging) {
        MaterialTheme.colorScheme.primary
    } else if (isReorderMode) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    } else {
        Color.Transparent
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isReorderMode || isDragging) {
                    Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (isDragging) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                        .padding(6.dp)
                } else {
                    Modifier
                }
            ),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isReorderMode) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = dragHandleModifier
                                .size(48.dp)
                                .testTag("home_drag_handle_${cardType.storageKey}")
                                .semantics {
                                    contentDescription = "${labels.dragHandleDescription}: ${labels.cardTitle(cardType)}"
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragIndicator,
                                contentDescription = labels.dragHandleDescription,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = labels.cardTitle(cardType),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = canMoveUp,
                            modifier = Modifier.testTag("home_move_up_${cardType.storageKey}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = labels.moveUpDescription
                            )
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = canMoveDown,
                            modifier = Modifier.testTag("home_move_down_${cardType.storageKey}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = labels.moveDownDescription
                            )
                        }
                        IconButton(
                            onClick = onHide,
                            enabled = canHide,
                            modifier = Modifier.testTag("home_hide_card_${cardType.storageKey}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = labels.hiddenLabel,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
        content()
    }
}

@Composable
fun DashboardCardRenderer(
    cardType: DashboardCardType,
    uiState: HomeDashboardUiState,
    labels: DashboardLocalizedStrings,
    onNavigate: (HisabKitabDestination) -> Unit,
    onNavigateRoute: (String) -> Unit,
    onAddTransactionClick: (TransactionType) -> Unit,
    onEditTransactionClick: (Long) -> Unit,
    onWalletClick: (Long) -> Unit,
    onAddWalletClick: () -> Unit,
    onQuickActionClick: (DashboardQuickActionType) -> Unit,
    onSelectSpendingCategory: (String?) -> Unit,
    onSelectIncomeSource: (String?) -> Unit
) {
    val currency = uiState.currency
    val language = uiState.language
    val themeColors = LocalHisabKitabColors.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_card_${cardType.storageKey}")
    ) {
        when (cardType) {
            DashboardCardType.TOTAL_NET_BALANCE -> {
                EmeraldHeroCard(
                    currency = currency,
                    overview = uiState.overview,
                    language = language
                )
            }

            DashboardCardType.AVAILABLE_BALANCE -> {
                val activeSpendableCount = uiState.wallets.count {
                    it.isActive && it.walletType != WalletType.SAVINGS_WALLET
                }
                DashboardMetricSummaryCard(
                    title = labels.cardTitle(cardType),
                    valueText = CurrencyFormatter.formatRupees(uiState.overview.availableBalanceRupees, currency),
                    subtitle = "$activeSpendableCount ${labels.activeLabel} ${labels.walletsLabel}",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    accentColor = MaterialTheme.colorScheme.primary,
                    actionLabel = labels.manageAction,
                    onClick = { onNavigate(HisabKitabDestination.Wallets) }
                )
            }

            DashboardCardType.SAVINGS_BALANCE -> {
                val sav = uiState.savingsOverview
                val targetText = if (sav.overallTargetRupees > 0L) {
                    "${sav.overallProgressPercent}% • ${CurrencyFormatter.formatRupees(sav.overallTargetRupees, currency)}"
                } else {
                    "${labels.savingsShortLabel}: ${CurrencyFormatter.formatRupees(sav.generalSavingsRupees, currency)}"
                }
                DashboardMetricSummaryCard(
                    title = labels.cardTitle(cardType),
                    valueText = CurrencyFormatter.formatRupees(sav.totalSavingsRupees, currency),
                    subtitle = targetText,
                    icon = Icons.Rounded.Savings,
                    accentColor = themeColors.income,
                    actionLabel = labels.viewDetailsAction,
                    progressFraction = if (sav.overallTargetRupees > 0L) sav.overallProgressFraction else null,
                    onClick = { onNavigate(HisabKitabDestination.Savings) }
                )
            }

            DashboardCardType.POCKET_MONEY_BALANCE -> {
                val pm = uiState.pocketMoneySummary
                DashboardMetricSummaryCard(
                    title = labels.cardTitle(cardType),
                    valueText = CurrencyFormatter.formatRupees(pm.totalPocketMoneyRupees, currency),
                    subtitle = "${uiState.activePocketMoneySubWallets.size} ${labels.activeLabel}",
                    icon = Icons.Rounded.Payments,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    actionLabel = labels.manageAction,
                    onClick = { onNavigate(HisabKitabDestination.PocketMoney) }
                )
            }

            DashboardCardType.INCOME_SUMMARY -> {
                val cmp = uiState.monthlyIncomeComparison
                val deltaText = if (cmp != null && cmp.hasComparison) {
                    ReportStrings.formatSignedDelta(cmp.deltaRupees, cmp.deltaPercent, currency, language)
                } else {
                    labels.thisMonthIncomeSubtitle
                }
                DashboardMetricSummaryCard(
                    title = labels.cardTitle(cardType),
                    valueText = CurrencyFormatter.formatRupees(uiState.monthlyIncomeRupees, currency),
                    subtitle = deltaText,
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    accentColor = themeColors.income,
                    actionLabel = labels.viewDetailsAction,
                    onClick = {
                        onNavigateRoute(HisabKitabDestination.ReportSectionDetail.createRoute(ReportSection.INCOME))
                    }
                )
            }

            DashboardCardType.EXPENSE_SUMMARY -> {
                val cmp = uiState.monthlyExpenseComparison
                val topCat = uiState.spendingCategories.firstOrNull()
                val subtitle = when {
                    topCat != null -> "${topCat.categoryName}: ${CurrencyFormatter.formatRupees(topCat.amountRupees, currency)}"
                    cmp != null && cmp.hasComparison ->
                        ReportStrings.formatSignedDelta(cmp.deltaRupees, cmp.deltaPercent, currency, language)
                    else -> labels.thisMonthExpenseSubtitle
                }
                DashboardMetricSummaryCard(
                    title = labels.cardTitle(cardType),
                    valueText = CurrencyFormatter.formatRupees(uiState.monthlyExpenseRupees, currency),
                    subtitle = subtitle,
                    icon = Icons.AutoMirrored.Rounded.TrendingDown,
                    accentColor = themeColors.expense,
                    actionLabel = labels.viewDetailsAction,
                    onClick = {
                        onNavigateRoute(HisabKitabDestination.ReportSectionDetail.createRoute(ReportSection.EXPENSES))
                    }
                )
            }

            DashboardCardType.SAVINGS_GOALS -> {
                SavingsGoalsDashboardCard(
                    goals = uiState.activeSavingsGoals,
                    currency = currency,
                    labels = labels,
                    onSeeAllClick = { onNavigate(HisabKitabDestination.Savings) },
                    onGoalClick = { id ->
                        onNavigateRoute(HisabKitabDestination.SavingsGoalDetails.createRoute(id))
                    }
                )
            }

            DashboardCardType.BUDGET_OVERVIEW -> {
                BudgetOverviewDashboardCard(
                    uiState = uiState,
                    labels = labels,
                    onSeeAllClick = { onNavigate(HisabKitabDestination.Budgets) },
                    onBudgetClick = { id ->
                        onNavigateRoute(HisabKitabDestination.BudgetDetails.createRoute(id))
                    }
                )
            }

            DashboardCardType.BUDGET_ALERTS -> {
                BudgetAlertsDashboardCard(
                    unreadAlerts = uiState.unreadBudgetAlerts,
                    exceeded = uiState.budgetDashboardData.exceededSnapshots,
                    approaching = uiState.budgetDashboardData.approachingSnapshots,
                    currency = currency,
                    labels = labels,
                    onOpenBudgets = { onNavigate(HisabKitabDestination.Budgets) },
                    onOpenBudgetDetails = { id ->
                        onNavigateRoute(HisabKitabDestination.BudgetDetails.createRoute(id))
                    }
                )
            }

            DashboardCardType.RECENT_TRANSACTIONS -> {
                RecentTransactionsDashboardCard(
                    uiState = uiState,
                    labels = labels,
                    onSeeAllClick = { onNavigate(HisabKitabDestination.Transactions) },
                    onEditTransactionClick = onEditTransactionClick
                )
            }

            DashboardCardType.SPENDING_CHARTS -> {
                DashboardChartCard(
                    title = labels.cardTitle(cardType),
                    actionLabel = labels.viewDetailsAction,
                    onActionClick = {
                        onNavigateRoute(HisabKitabDestination.ReportSectionDetail.createRoute(ReportSection.EXPENSES))
                    }
                ) {
                    InteractiveCategoryDonutChart(
                        items = uiState.spendingCategories,
                        currency = currency,
                        language = language,
                        selectedCategoryName = uiState.selectedSpendingCategoryName,
                        onSelectCategory = { item -> onSelectSpendingCategory(item?.categoryName) }
                    )
                }
            }

            DashboardCardType.INCOME_CHARTS -> {
                DashboardChartCard(
                    title = labels.cardTitle(cardType),
                    actionLabel = labels.viewDetailsAction,
                    onActionClick = {
                        onNavigateRoute(HisabKitabDestination.ReportSectionDetail.createRoute(ReportSection.INCOME))
                    }
                ) {
                    if (uiState.incomeSources.isNotEmpty()) {
                        InteractiveIncomeSourceDonutChart(
                            items = uiState.incomeSources,
                            currency = currency,
                            language = language,
                            selectedSourceName = uiState.selectedIncomeSourceName,
                            onSelectSource = { src -> onSelectIncomeSource(src?.sourceName) }
                        )
                    } else {
                        InteractiveCategoryDonutChart(
                            items = uiState.incomeCategories,
                            currency = currency,
                            language = language,
                            selectedCategoryName = uiState.selectedIncomeSourceName,
                            onSelectCategory = { item -> onSelectIncomeSource(item?.categoryName) }
                        )
                    }
                }
            }

            DashboardCardType.FINANCIAL_HEALTH_SCORE -> {
                uiState.financialHealthScore?.let { scoreResult ->
                    FinancialHealthScoreCard(
                        scoreResult = scoreResult,
                        language = language,
                        onOpenDetailClick = {
                            onNavigateRoute(
                                HisabKitabDestination.ReportSectionDetail.createRoute(ReportSection.FINANCIAL_HEALTH)
                            )
                        }
                    )
                }
            }

            DashboardCardType.WALLET_OVERVIEW -> {
                WalletOverviewDashboardCard(
                    wallets = uiState.wallets,
                    currency = currency,
                    labels = labels,
                    onManageClick = { onNavigate(HisabKitabDestination.Wallets) },
                    onWalletClick = onWalletClick,
                    onAddWalletClick = onAddWalletClick
                )
            }

            DashboardCardType.RECURRING_TRANSACTIONS -> {
                RecurringDashboardCard(
                    schedules = uiState.activeRecurringSchedules,
                    currency = currency,
                    labels = labels,
                    onSeeAllClick = { onNavigate(HisabKitabDestination.RecurringTransactions) }
                )
            }

            DashboardCardType.UPCOMING_FINANCIAL_REMINDERS -> {
                FinancialRemindersDashboardCard(
                    reminders = uiState.upcomingReminders,
                    labels = labels,
                    onSeeAllClick = {
                        onNavigateRoute(HisabKitabDestination.FinancialReminders.createRoute())
                    },
                    onReminderClick = { id ->
                        onNavigateRoute(HisabKitabDestination.FinancialReminders.createRoute(id))
                    }
                )
            }

            DashboardCardType.QUICK_ACTIONS -> {
                QuickActionsDashboardCard(
                    visibleActions = uiState.activeLayout.visibleQuickActionsInOrder,
                    labels = labels,
                    onActionClick = onQuickActionClick
                )
            }
        }
    }
}

@Composable
private fun DashboardMetricSummaryCard(
    title: String,
    valueText: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    actionLabel: String,
    progressFraction: Float? = null,
    onClick: () -> Unit
) {
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        onClick = onClick,
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = valueText,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )

            if (progressFraction != null) {
                LinearProgressIndicator(
                    progress = { progressFraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.15f),
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun WalletOverviewDashboardCard(
    wallets: List<WalletEntity>,
    currency: CurrencyOption,
    labels: DashboardLocalizedStrings,
    onManageClick: () -> Unit,
    onWalletClick: (Long) -> Unit,
    onAddWalletClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = labels.cardTitle(DashboardCardType.WALLET_OVERVIEW),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            TextButton(onClick = onManageClick) {
                Text(labels.manageAction)
            }
        }

        if (wallets.isEmpty()) {
            Surface(
                onClick = onAddWalletClick,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = labels.noWalletsPrompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = labels.noWalletsPrompt,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items = wallets, key = { "home_wallet_${it.id}" }) { wallet ->
                    val accent = wallet.color.toAccentColor()
                    Surface(
                        onClick = { onWalletClick(wallet.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .width(168.dp)
                            .testTag("home_wallet_tile_${wallet.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = accent.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = wallet.icon.toImageVector(),
                                            contentDescription = wallet.name,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = wallet.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = CurrencyFormatter.formatMinorUnits(wallet.balanceMinor, currency),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = wallet.walletType.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavingsGoalsDashboardCard(
    goals: List<SavingsGoalEntity>,
    currency: CurrencyOption,
    labels: DashboardLocalizedStrings,
    onSeeAllClick: () -> Unit,
    onGoalClick: (Long) -> Unit
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Savings,
                        contentDescription = null,
                        tint = themeColors.income,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${labels.cardTitle(DashboardCardType.SAVINGS_GOALS)} (${goals.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onSeeAllClick) {
                    Text(labels.seeAllAction)
                }
            }

            if (goals.isEmpty()) {
                Text(
                    text = labels.noSavingsGoalsMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                goals.take(3).forEach { goal ->
                    val fraction = SavingsCalculator.computeGoalProgressFraction(goal)
                    val pct = SavingsCalculator.computeGoalProgressPercent(goal)
                    val accent = goal.color.toAccentColor()
                    Surface(
                        onClick = { onGoalClick(goal.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = goal.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = accent,
                                trackColor = accent.copy(alpha = 0.16f),
                                strokeCap = StrokeCap.Round
                            )
                            Text(
                                text = "${CurrencyFormatter.formatRupees(goal.savedAmountRupees, currency)} / ${CurrencyFormatter.formatRupees(goal.targetAmountRupees, currency)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetOverviewDashboardCard(
    uiState: HomeDashboardUiState,
    labels: DashboardLocalizedStrings,
    onSeeAllClick: () -> Unit,
    onBudgetClick: (Long) -> Unit
) {
    val summary = uiState.budgetDashboardData.summary
    val snapshots = uiState.budgetDashboardData.activeSnapshots
    val currency = uiState.currency
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current

    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PieChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${labels.cardTitle(DashboardCardType.BUDGET_OVERVIEW)} (${summary.activeBudgetCount})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onSeeAllClick) {
                    Text(labels.seeAllAction)
                }
            }

            if (snapshots.isEmpty()) {
                Text(
                    text = labels.noBudgetsMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val pct = summary.overallPercentage.coerceIn(0, 100)
                val statusColor = when {
                    summary.exceededBudgetCount > 0 -> themeColors.expense
                    summary.approachingBudgetCount > 0 -> themeColors.warning
                    else -> themeColors.income
                }
                Text(
                    text = "${CurrencyFormatter.formatRupees(summary.totalSpentRupees, currency)} / ${CurrencyFormatter.formatRupees(summary.totalBudgetRupees, currency)} (${summary.overallPercentage}%)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
                LinearProgressIndicator(
                    progress = { (pct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                    color = statusColor,
                    trackColor = statusColor.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round
                )

                snapshots.take(2).forEach { snap ->
                    val bColor = when {
                        snap.isExceeded -> themeColors.expense
                        snap.isApproachingLimit -> themeColors.warning
                        else -> snap.budget.color.toAccentColor()
                    }
                    Surface(
                        onClick = { onBudgetClick(snap.budget.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = snap.budget.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${snap.percentageUsed}% • ${CurrencyFormatter.formatRupees(snap.spentRupees, currency)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = bColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetAlertsDashboardCard(
    unreadAlerts: List<BudgetAlertLogEntity>,
    exceeded: List<BudgetProgressSnapshot>,
    approaching: List<BudgetProgressSnapshot>,
    currency: CurrencyOption,
    labels: DashboardLocalizedStrings,
    onOpenBudgets: () -> Unit,
    onOpenBudgetDetails: (Long) -> Unit
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            if (exceeded.isNotEmpty() || unreadAlerts.isNotEmpty()) {
                themeColors.warning.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (exceeded.isNotEmpty()) themeColors.expense else themeColors.warning,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = labels.cardTitle(DashboardCardType.BUDGET_ALERTS),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onOpenBudgets) {
                    Text(labels.seeAllAction)
                }
            }

            if (unreadAlerts.isEmpty() && exceeded.isEmpty() && approaching.isEmpty()) {
                Text(
                    text = labels.noAlertsMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                unreadAlerts.take(3).forEach { alert ->
                    val alertColor = if (alert.thresholdPercent >= 100) themeColors.expense else themeColors.warning
                    Surface(
                        onClick = { onOpenBudgetDetails(alert.budgetId) },
                        shape = RoundedCornerShape(12.dp),
                        color = alertColor.copy(alpha = 0.1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = alert.budgetName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${alert.actualPercent}% (${CurrencyFormatter.formatRupees(alert.spentRupees, currency)} / ${CurrencyFormatter.formatRupees(alert.effectiveLimitRupees, currency)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = alertColor
                                )
                            }
                        }
                    }
                }
                if (unreadAlerts.isEmpty()) {
                    (exceeded + approaching).take(3).forEach { snap ->
                        val alertColor = if (snap.isExceeded) themeColors.expense else themeColors.warning
                        Surface(
                            onClick = { onOpenBudgetDetails(snap.budget.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = alertColor.copy(alpha = 0.1f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = snap.budget.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${snap.percentageUsed}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = alertColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentTransactionsDashboardCard(
    uiState: HomeDashboardUiState,
    labels: DashboardLocalizedStrings,
    onSeeAllClick: () -> Unit,
    onEditTransactionClick: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = labels.cardTitle(DashboardCardType.RECENT_TRANSACTIONS),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            TextButton(
                onClick = onSeeAllClick,
                modifier = Modifier.testTag("home_see_all_transactions")
            ) {
                Text(labels.seeAllAction)
            }
        }

        if (uiState.recentTransactions.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = labels.noTransactionsTitle,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = labels.noTransactionsSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                uiState.recentTransactions.forEach { txWithWallet ->
                    TransactionItemCard(
                        item = txWithWallet,
                        currency = uiState.currency,
                        showDate = true,
                        onEditClick = { onEditTransactionClick(txWithWallet.transaction.id) },
                        onDeleteClick = null
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardChartCard(
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onActionClick) {
                    Text(actionLabel)
                }
            }
            content()
        }
    }
}

@Composable
private fun RecurringDashboardCard(
    schedules: List<RecurringScheduleOverview>,
    currency: CurrencyOption,
    labels: DashboardLocalizedStrings,
    onSeeAllClick: () -> Unit
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventRepeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${labels.cardTitle(DashboardCardType.RECURRING_TRANSACTIONS)} (${schedules.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onSeeAllClick) {
                    Text(labels.seeAllAction)
                }
            }

            if (schedules.isEmpty()) {
                Text(
                    text = labels.noRecurringMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                schedules.take(3).forEach { overview ->
                    val s = overview.schedule
                    val isIncome = s.type == TransactionType.INCOME
                    val amountColor = if (isIncome) themeColors.income else themeColors.expense
                    val methodBadge = if (s.recordingMethod == RecurringRecordingMethod.AUTOMATIC) {
                        labels.autoRecordBadge
                    } else {
                        labels.reminderOnlyBadge
                    }
                    Surface(
                        onClick = onSeeAllClick,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = s.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val nextDue = s.nextDueDateMillis?.let { DateTimeFormatter.formatDate(it) } ?: "—"
                                Text(
                                    text = "${overview.walletName} • ${labels.dueLabel}: $nextDue • $methodBadge",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = CurrencyFormatter.formatRupees(s.amountRupees, currency),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = amountColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinancialRemindersDashboardCard(
    reminders: List<FinancialReminderRecord>,
    labels: DashboardLocalizedStrings,
    onSeeAllClick: () -> Unit,
    onReminderClick: (Long) -> Unit
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${labels.cardTitle(DashboardCardType.UPCOMING_FINANCIAL_REMINDERS)} (${reminders.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onSeeAllClick) {
                    Text(labels.seeAllAction)
                }
            }

            if (reminders.isEmpty()) {
                Text(
                    text = labels.noRemindersMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                reminders.take(3).forEach { rem ->
                    val triggerAt = rem.effectiveTriggerAtMillis() ?: rem.scheduledAtMillis
                    Surface(
                        onClick = { onReminderClick(rem.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = rem.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = DateTimeFormatter.formatDateTime(triggerAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (rem.status == FinancialReminderStatus.SNOOZED) {
                                Surface(
                                    shape = CircleShape,
                                    color = themeColors.warningContainer
                                ) {
                                    Text(
                                        text = labels.snoozedBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = themeColors.warning,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickActionsDashboardCard(
    visibleActions: List<DashboardQuickActionType>,
    labels: DashboardLocalizedStrings,
    onActionClick: (DashboardQuickActionType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = labels.cardTitle(DashboardCardType.QUICK_ACTIONS),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        val primaryActions = visibleActions.filter {
            it == DashboardQuickActionType.ADD_INCOME || it == DashboardQuickActionType.ADD_EXPENSE
        }
        val extraActions = visibleActions.filterNot {
            it == DashboardQuickActionType.ADD_INCOME || it == DashboardQuickActionType.ADD_EXPENSE
        }

        val themeColors = LocalHisabKitabColors.current
        val appearance = LocalHisabKitabAppearance.current
        if (primaryActions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                visibleActions.forEach { action ->
                    if (action == DashboardQuickActionType.ADD_INCOME) {
                        Button(
                            onClick = { onActionClick(action) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = themeColors.income,
                                contentColor = if (themeColors.isDark) Color(0xFF032319) else Color.White
                            ),
                            shape = appearance.buttonShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("home_add_income_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = labels.quickActionLabel(action),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (action == DashboardQuickActionType.ADD_EXPENSE) {
                        OutlinedButton(
                            onClick = { onActionClick(action) },
                            border = BorderStroke(1.25.dp, themeColors.expense.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = themeColors.expense),
                            shape = appearance.buttonShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("home_add_expense_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = labels.quickActionLabel(action),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (extraActions.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                extraActions.forEach { action ->
                    Surface(
                        onClick = { onActionClick(action) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quick_action_${action.storageKey}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = quickActionIcon(action),
                                contentDescription = labels.quickActionLabel(action),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = labels.quickActionLabel(action),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

fun quickActionIcon(action: DashboardQuickActionType): ImageVector = when (action) {
    DashboardQuickActionType.ADD_INCOME -> Icons.AutoMirrored.Rounded.TrendingUp
    DashboardQuickActionType.ADD_EXPENSE -> Icons.AutoMirrored.Rounded.TrendingDown
    DashboardQuickActionType.TRANSFER_MONEY -> Icons.Rounded.SwapHoriz
    DashboardQuickActionType.ADD_SAVINGS -> Icons.Rounded.Savings
    DashboardQuickActionType.ADD_POCKET_MONEY -> Icons.Rounded.Payments
    DashboardQuickActionType.VIEW_REPORTS -> Icons.Rounded.BarChart
    DashboardQuickActionType.ADD_FINANCIAL_REMINDER -> Icons.Rounded.NotificationsActive
    DashboardQuickActionType.VIEW_WALLETS -> Icons.Rounded.AccountBalanceWallet
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferDestinationBottomSheet(
    labels: DashboardLocalizedStrings,
    onDismiss: () -> Unit,
    onTransferToSavings: () -> Unit,
    onTransferToPocketMoney: () -> Unit,
    onTransferBetweenPocketWallets: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = labels.transferSheetTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider()
            TransferOptionTile(
                title = labels.transferToSavingsLabel,
                subtitle = labels.transferToSavingsSubtitle,
                icon = Icons.Rounded.Savings,
                testTag = "transfer_option_savings",
                onClick = {
                    onDismiss()
                    onTransferToSavings()
                }
            )
            TransferOptionTile(
                title = labels.transferToPocketMoneyLabel,
                subtitle = labels.transferToPocketMoneySubtitle,
                icon = Icons.Rounded.Payments,
                testTag = "transfer_option_allocate_pm",
                onClick = {
                    onDismiss()
                    onTransferToPocketMoney()
                }
            )
            TransferOptionTile(
                title = labels.transferBetweenPocketWalletsLabel,
                subtitle = labels.transferBetweenPocketWalletsSubtitle,
                icon = Icons.Rounded.SwapHoriz,
                testTag = "transfer_option_pm_transfer",
                onClick = {
                    onDismiss()
                    onTransferBetweenPocketWallets()
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TransferOptionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
