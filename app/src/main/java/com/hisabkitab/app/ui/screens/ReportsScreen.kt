package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.BudgetSnapshotCard
import com.hisabkitab.app.components.ExportPreviewDialog
import com.hisabkitab.app.components.FinancialHealthScoreCard
import com.hisabkitab.app.components.InteractiveCategoryDonutChart
import com.hisabkitab.app.components.InteractiveGroupedBarChart
import com.hisabkitab.app.components.InteractiveSingleBarChart
import com.hisabkitab.app.components.ReportKpiTile
import com.hisabkitab.app.components.ReportPeriodAndLanguageCard
import com.hisabkitab.app.models.ReportComparisonMode
import com.hisabkitab.app.models.ReportExportFormat
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CategoryReportItem
import com.hisabkitab.app.utilities.ReportStrings
import com.hisabkitab.app.viewmodels.ReportsUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    uiState: ReportsUiState,
    onPeriodTypeSelected: (ReportPeriodType) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onCustomRangeSelected: (Long, Long) -> Unit,
    onComparisonModeSelected: (ReportComparisonMode) -> Unit,
    onCustomComparisonSelected: (Long, Long) -> Unit,
    onLanguageSelected: (ReportLanguage) -> Unit,
    onToggleWalletFilter: (Long) -> Unit,
    onToggleIncomeSourceFilter: (Long) -> Unit = {},
    onClearFilters: () -> Unit,
    onSelectChartBucket: (String?) -> Unit,
    onSelectCategoryDrilldown: (CategoryReportItem?) -> Unit,
    onRefreshClick: () -> Unit,
    onExportClick: (ReportExportFormat) -> Unit,
    onOpenSectionDetail: (ReportSection) -> Unit,
    onOpenCustomBuilder: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBudgetDetails: (Long) -> Unit,
    onDismissPreview: () -> Unit,
    onClearFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val labels = ReportStrings.forLanguage(uiState.filter.reportLanguage)
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current

    LaunchedEffect(uiState.feedbackMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearFeedback()
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (uiState.filter.reportLanguage.isRtl) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            if (uiState.isLoading || uiState.bundle == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
                return@Scaffold
            }

            val bundle = uiState.bundle
            val overview = bundle.overview
            val currency = uiState.currency
            val lang = uiState.filter.reportLanguage

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    horizontal = appearance.screenPadding,
                    vertical = appearance.listSpacing
                ),
                verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = labels.reportsDashboardTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = labels.analyticsSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(
                                onClick = onRefreshClick,
                                modifier = Modifier.testTag("reports_refresh_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh analytics")
                            }
                            IconButton(
                                onClick = onOpenHistory,
                                modifier = Modifier.testTag("reports_history_button")
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = labels.reportHistoryLabel)
                            }
                            IconButton(
                                onClick = onOpenCustomBuilder,
                                modifier = Modifier.testTag("reports_builder_button")
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = labels.customBuilderLabel)
                            }
                        }
                    }
                }

                // Period, Comparison, and Report Language Selector
                item {
                    ReportPeriodAndLanguageCard(
                        filter = uiState.filter,
                        window = bundle.window,
                        comparisonWindow = bundle.comparisonWindow,
                        onPeriodTypeSelected = onPeriodTypeSelected,
                        onStepPeriod = onStepPeriod,
                        onCustomRangeSelected = onCustomRangeSelected,
                        onComparisonModeSelected = onComparisonModeSelected,
                        onCustomComparisonSelected = onCustomComparisonSelected,
                        onLanguageSelected = onLanguageSelected
                    )
                }

                // Wallet filter bar
                if (uiState.wallets.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = uiState.filter.selectedWalletIds.isEmpty() && uiState.filter.selectedIncomeSourceIds.isEmpty(),
                                onClick = onClearFilters,
                                label = { Text(labels.allWallets, style = MaterialTheme.typography.labelMedium) }
                            )
                            uiState.wallets.forEach { wallet ->
                                FilterChip(
                                    selected = wallet.id in uiState.filter.selectedWalletIds,
                                    onClick = { onToggleWalletFilter(wallet.id) },
                                    label = { Text(wallet.name, style = MaterialTheme.typography.labelMedium) }
                                )
                            }
                        }
                    }
                }

                // Income Source filter bar
                if (uiState.incomeSources.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = uiState.filter.selectedIncomeSourceIds.isEmpty(),
                                onClick = onClearFilters,
                                label = { Text(labels.allIncomeSources, style = MaterialTheme.typography.labelMedium) }
                            )
                            uiState.incomeSources.forEach { src ->
                                FilterChip(
                                    selected = src.id in uiState.filter.selectedIncomeSourceIds,
                                    onClick = { onToggleIncomeSourceFilter(src.id) },
                                    label = { Text(src.name, style = MaterialTheme.typography.labelMedium) },
                                    modifier = Modifier.testTag("report_source_filter_${src.id}")
                                )
                            }
                        }
                    }
                }

                // Quick Export & Builder Bar
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onExportClick(ReportExportFormat.PDF) },
                            enabled = !uiState.isExporting,
                            modifier = Modifier.testTag("export_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(labels.exportPdfLabel)
                        }
                        OutlinedButton(
                            onClick = { onExportClick(ReportExportFormat.EXCEL) },
                            enabled = !uiState.isExporting,
                            modifier = Modifier.testTag("export_excel_button")
                        ) {
                            Icon(Icons.Rounded.TableChart, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(labels.exportExcelLabel)
                        }
                        OutlinedButton(
                            onClick = onOpenCustomBuilder,
                            modifier = Modifier.testTag("open_builder_chip_button")
                        ) {
                            Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(labels.customBuilderLabel)
                        }
                    }
                }

                // Executive Balance Card
                item {
                    val isDark = themeColors.isDark
                    val heroBrush = if (isDark) {
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.colorScheme.tertiaryContainer
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                                MaterialTheme.colorScheme.tertiary
                            )
                        )
                    }
                    val heroTitleColor = if (isDark) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    }
                    val heroAccentColor = if (isDark) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                    val heroPillColor = if (isDark) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f)
                    } else {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
                    }

                    Surface(
                        shape = appearance.cardShape,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f)
                        ),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .background(heroBrush)
                                .padding(appearance.cardPadding)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = labels.totalNetBalance,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = heroTitleColor.copy(alpha = 0.82f)
                                )
                                Text(
                                    text = ReportStrings.formatRupees(overview.totalNetBalanceRupees, currency, lang),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = heroTitleColor
                                )
                                Text(
                                    text = "${labels.availableBalance}: ${ReportStrings.formatRupees(overview.availableBalanceRupees, currency, lang)} • " +
                                        "${labels.totalSavings}: ${ReportStrings.formatRupees(overview.savingsBalanceRupees, currency, lang)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = heroAccentColor
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        color = heroPillColor,
                                        shape = appearance.innerShape,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(Modifier.padding(10.dp)) {
                                            Text(labels.netCashflow, style = MaterialTheme.typography.labelSmall, color = heroTitleColor.copy(alpha = 0.82f))
                                            Text(
                                                text = ReportStrings.formatRupees(overview.netCashflowComparison.currentRupees, currency, lang),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = heroTitleColor
                                            )
                                        }
                                    }
                                    Surface(
                                        color = heroPillColor,
                                        shape = appearance.innerShape,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(Modifier.padding(10.dp)) {
                                            Text(labels.savingsRate, style = MaterialTheme.typography.labelSmall, color = heroTitleColor.copy(alpha = 0.82f))
                                            Text(
                                                text = "${bundle.financialHealth.savingsRatePercent}%",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = heroAccentColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION 1: Income vs Expenses
                item {
                    SectionCardContainer(
                        title = labels.incomeVsExpensesSection,
                        actionLabel = labels.viewDetailedReport,
                        onActionClick = { onOpenSectionDetail(ReportSection.EXPENSES) },
                        testTag = "section_income_vs_expenses"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReportKpiTile(
                                label = labels.totalIncome,
                                amountRupees = overview.incomeComparison.currentRupees,
                                currency = currency,
                                language = lang,
                                accentColor = themeColors.income,
                                comparison = overview.incomeComparison,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenSectionDetail(ReportSection.INCOME) }
                            )
                            ReportKpiTile(
                                label = labels.totalExpenses,
                                amountRupees = overview.expenseComparison.currentRupees,
                                currency = currency,
                                language = lang,
                                accentColor = themeColors.expense,
                                comparison = overview.expenseComparison,
                                invertDeltaColor = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenSectionDetail(ReportSection.EXPENSES) }
                            )
                        }

                        InteractiveGroupedBarChart(
                            points = overview.cashflowTrend,
                            primaryLabel = labels.totalIncome,
                            secondaryLabel = labels.totalExpenses,
                            currency = currency,
                            language = lang,
                            selectedBucketKey = uiState.selectedChartBucketKey,
                            onSelectBucket = { pt -> onSelectChartBucket(pt?.key) }
                        )

                        if (overview.topExpenseCategories.isNotEmpty()) {
                            Text(
                                text = labels.highestSpendingCategories,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            InteractiveCategoryDonutChart(
                                items = overview.topExpenseCategories,
                                currency = currency,
                                language = lang,
                                selectedCategoryName = uiState.selectedCategoryDrilldown?.categoryName,
                                onSelectCategory = onSelectCategoryDrilldown
                            )
                            uiState.selectedCategoryDrilldown?.let { selectedCat ->
                                OutlinedButton(
                                    onClick = { onOpenSectionDetail(ReportSection.EXPENSES) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("${labels.viewDetailedReport}: ${selectedCat.categoryName}")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenSectionDetail(ReportSection.INCOME) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(labels.sectionTitle(ReportSection.INCOME), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onOpenSectionDetail(ReportSection.EXPENSES) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(labels.sectionTitle(ReportSection.EXPENSES), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // SECTION 2: Savings Growth
                item {
                    SectionCardContainer(
                        title = labels.savingsGrowthSection,
                        actionLabel = labels.viewDetailedReport,
                        onActionClick = { onOpenSectionDetail(ReportSection.SAVINGS) },
                        testTag = "section_savings_growth"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReportKpiTile(
                                label = labels.totalSavings,
                                amountRupees = bundle.savingsReport.overview.totalSavingsRupees,
                                currency = currency,
                                language = lang,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            ReportKpiTile(
                                label = labels.savingsGrowthSection,
                                amountRupees = bundle.savingsReport.periodNetGrowthRupees,
                                currency = currency,
                                language = lang,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        InteractiveSingleBarChart(
                            points = bundle.savingsReport.monthlyComparisons,
                            seriesLabel = labels.totalSavings,
                            currency = currency,
                            language = lang,
                            selectedBucketKey = uiState.selectedChartBucketKey,
                            onSelectBucket = { pt -> onSelectChartBucket(pt?.key) },
                            barColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                // SECTION 3: Budget Performance
                item {
                    SectionCardContainer(
                        title = labels.budgetPerformanceSection,
                        actionLabel = labels.viewDetailedReport,
                        onActionClick = { onOpenSectionDetail(ReportSection.BUDGETS) },
                        testTag = "section_budget_performance"
                    ) {
                        val bSum = bundle.budgetReport.combinedSummary
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReportKpiTile(
                                label = labels.budgetLimit,
                                amountRupees = bSum.totalBudgetRupees,
                                currency = currency,
                                language = lang,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            ReportKpiTile(
                                label = labels.budgetSpent,
                                amountRupees = bSum.totalSpentRupees,
                                currency = currency,
                                language = lang,
                                accentColor = if (bSum.exceededBudgetCount > 0) themeColors.expense else MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BudgetCountChip("${labels.activeBudgets}: ${bSum.activeBudgetCount}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            BudgetCountChip("${labels.approachingBudgets}: ${bSum.approachingBudgetCount}", themeColors.warning, Modifier.weight(1f))
                            BudgetCountChip("${labels.exceededBudgets}: ${bSum.exceededBudgetCount}", themeColors.expense, Modifier.weight(1f))
                        }
                        bundle.budgetReport.activeSnapshots.take(2).forEach { snap ->
                            BudgetSnapshotCard(
                                snapshot = snap,
                                currency = currency,
                                onClick = { onOpenBudgetDetails(snap.budget.id) }
                            )
                        }
                    }
                }

                // SECTION 4: Wallet Balances
                item {
                    SectionCardContainer(
                        title = labels.walletBalancesSection,
                        actionLabel = labels.viewDetailedReport,
                        onActionClick = { onOpenSectionDetail(ReportSection.WALLETS) },
                        testTag = "section_wallet_balances"
                    ) {
                        val walletsData = bundle.walletReport
                        if (walletsData.walletItems.isEmpty()) {
                            Text(
                                text = labels.noRecordsMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            walletsData.walletItems.forEach { item ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = item.wallet.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${ReportStrings.formatRupees(item.currentBalanceRupees, currency, lang)} (${item.shareOfNetBalancePercent}%)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (item.shareOfNetBalancePercent / 100f).coerceIn(0f, 1f) },
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }
                    }
                }

                // Financial Health Score Card
                item {
                    FinancialHealthScoreCard(
                        scoreResult = bundle.financialHealth.scoreResult,
                        language = lang,
                        onOpenDetailClick = { onOpenSectionDetail(ReportSection.FINANCIAL_HEALTH) }
                    )
                }

                // Deep Report Navigation Tiles (Pocket Money, Annual Summary, Savings, Wallets, Builder, History)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickReportLinkTile(
                            title = labels.sectionTitle(ReportSection.ANNUAL_SUMMARY),
                            subtitle = "${bundle.annualSummary.currentYearWindow.periodLabel} • " +
                                "${labels.netCashflow}: ${ReportStrings.formatRupees(bundle.annualSummary.annualNetSurplusRupees, currency, lang)}",
                            icon = Icons.Rounded.CalendarMonth,
                            onClick = { onOpenSectionDetail(ReportSection.ANNUAL_SUMMARY) },
                            testTag = "tile_annual_summary"
                        )
                        QuickReportLinkTile(
                            title = labels.sectionTitle(ReportSection.POCKET_MONEY),
                            subtitle = if (bundle.pocketMoneyReport.snapshot.hasAnyRecords) {
                                "${labels.pocketMoneyBalance}: ${ReportStrings.formatRupees(bundle.pocketMoneyReport.remainingBalanceRupees, currency, lang)}"
                            } else {
                                labels.noRecordsMessage
                            },
                            icon = Icons.Rounded.ChildCare,
                            onClick = { onOpenSectionDetail(ReportSection.POCKET_MONEY) },
                            testTag = "tile_pocket_money"
                        )
                        QuickReportLinkTile(
                            title = labels.sectionTitle(ReportSection.SAVINGS),
                            subtitle = "${labels.totalSavings}: ${ReportStrings.formatRupees(bundle.savingsReport.overview.totalSavingsRupees, currency, lang)}",
                            icon = Icons.Rounded.Savings,
                            onClick = { onOpenSectionDetail(ReportSection.SAVINGS) },
                            testTag = "tile_savings_report"
                        )
                        QuickReportLinkTile(
                            title = labels.sectionTitle(ReportSection.WALLETS),
                            subtitle = "${bundle.walletReport.walletItems.size} ${labels.walletHeader}",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            onClick = { onOpenSectionDetail(ReportSection.WALLETS) },
                            testTag = "tile_wallet_report"
                        )
                    }
                }
            }

            uiState.previewState?.let { preview ->
                ExportPreviewDialog(
                    previewState = preview,
                    currency = uiState.currency,
                    onDismiss = onDismissPreview
                )
            }
        }
    }
}

@Composable
private fun SectionCardContainer(
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(appearance.elementSpacing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onActionClick) {
                    Text(actionLabel)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(16.dp))
                }
            }
            content()
        }
    }
}

@Composable
private fun BudgetCountChip(label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun QuickReportLinkTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(appearance.cardShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = appearance.innerShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
        }
    }
}
