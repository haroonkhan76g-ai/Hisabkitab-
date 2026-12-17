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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.ExportPreviewDialog
import com.hisabkitab.app.components.InteractiveCategoryDonutChart
import com.hisabkitab.app.components.InteractiveIncomeSourceDonutChart
import com.hisabkitab.app.components.InteractiveSingleBarChart
import com.hisabkitab.app.components.InteractiveTrendLineChart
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
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.IncomeSourceReportItem
import com.hisabkitab.app.utilities.ReportStrings
import com.hisabkitab.app.viewmodels.ReportsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSectionDetailScreen(
    section: ReportSection,
    uiState: ReportsUiState,
    onBackClick: () -> Unit,
    onPeriodTypeSelected: (ReportPeriodType) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onCustomRangeSelected: (Long, Long) -> Unit,
    onComparisonModeSelected: (ReportComparisonMode) -> Unit,
    onCustomComparisonSelected: (Long, Long) -> Unit,
    onLanguageSelected: (ReportLanguage) -> Unit,
    onSelectChartBucket: (String?) -> Unit,
    onSelectCategoryDrilldown: (CategoryReportItem?) -> Unit,
    onSelectIncomeSourceDrilldown: (IncomeSourceReportItem?) -> Unit = {},
    onExportSection: (ReportExportFormat, ReportSection) -> Unit,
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
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text(labels.sectionTitle(section)) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = labels.backAction)
                        }
                    }
                )
            }
        ) { innerPadding ->
            val bundle = uiState.bundle
            if (uiState.isLoading || bundle == null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
                return@Scaffold
            }

            val currency = uiState.currency
            val lang = uiState.filter.reportLanguage
            var trendGranularityIdx by remember { mutableIntStateOf(0) } // 0 = Daily, 1 = Weekly, 2 = Monthly

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    horizontal = appearance.screenPadding,
                    vertical = appearance.listSpacing
                ),
                verticalArrangement = Arrangement.spacedBy(appearance.elementSpacing)
            ) {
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

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onExportSection(ReportExportFormat.PDF, section) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(labels.exportPdfLabel)
                        }
                        OutlinedButton(
                            onClick = { onExportSection(ReportExportFormat.EXCEL, section) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.TableChart, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(labels.exportExcelLabel)
                        }
                    }
                }

                when (section) {
                    ReportSection.INCOME, ReportSection.OVERVIEW -> {
                        val inc = bundle.incomeReport
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ReportKpiTile(
                                    label = labels.totalIncome,
                                    amountRupees = inc.totalIncomeRupees,
                                    currency = currency,
                                    language = lang,
                                    accentColor = themeColors.income,
                                    comparison = inc.comparison,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = appearance.innerShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(labels.transactionDetails, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${inc.transactionCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(ReportPeriodType.DAILY, ReportPeriodType.WEEKLY, ReportPeriodType.MONTHLY).forEachIndexed { idx, period ->
                                    FilterChip(
                                        selected = trendGranularityIdx == idx,
                                        onClick = { trendGranularityIdx = idx },
                                        label = { Text(labels.periodTypeTitle(period)) }
                                    )
                                }
                            }
                        }
                        item {
                            val points = when (trendGranularityIdx) {
                                1 -> inc.weeklyTrends
                                2 -> inc.monthlyTrends
                                else -> inc.dailyTrends
                            }
                            InteractiveTrendLineChart(
                                points = points,
                                seriesLabel = labels.totalIncome,
                                currency = currency,
                                language = lang,
                                selectedBucketKey = uiState.selectedChartBucketKey,
                                onSelectBucket = { onSelectChartBucket(it?.key) },
                                lineColor = themeColors.income
                            )
                        }
                        if (inc.byIncomeSource.isNotEmpty()) {
                            item {
                                Text(labels.incomeBySourceSection, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                InteractiveIncomeSourceDonutChart(
                                    items = inc.byIncomeSource,
                                    currency = currency,
                                    language = lang,
                                    selectedSourceName = uiState.selectedIncomeSourceDrilldown?.sourceName,
                                    onSelectSource = onSelectIncomeSourceDrilldown
                                )
                            }
                        }
                        item {
                            Text(labels.incomeByCategorySection, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            InteractiveCategoryDonutChart(
                                items = inc.byCategory,
                                currency = currency,
                                language = lang,
                                selectedCategoryName = uiState.selectedCategoryDrilldown?.categoryName,
                                onSelectCategory = onSelectCategoryDrilldown
                            )
                        }
                        val filteredByCategory = uiState.selectedCategoryDrilldown?.let { sel ->
                            inc.transactions.filter { it.transaction.categoryName == sel.categoryName }
                        } ?: inc.transactions
                        val filteredList = uiState.selectedIncomeSourceDrilldown?.let { src ->
                            filteredByCategory.filter { item ->
                                val itemSourceName = item.transaction.incomeSourceName?.takeIf { it.isNotBlank() }
                                    ?: labels.unspecifiedSourceLabel
                                itemSourceName == src.sourceName && item.transaction.incomeSourceId == src.sourceId
                            }
                        } ?: filteredByCategory
                        items(filteredList.take(40), key = { it.transaction.id }) { item ->
                            val sourcePrefix = item.transaction.incomeSourceName
                                ?.takeIf { it.isNotBlank() }
                                ?.let { "$it • " }
                                .orEmpty()
                            DetailRowCard(
                                title = item.transaction.categoryName,
                                subtitle = "$sourcePrefix${item.walletName} • ${DateTimeFormatter.formatDate(item.transaction.transactionDateMillis)}",
                                amountText = ReportStrings.formatRupees(item.transaction.amountRupees, currency, lang),
                                accent = themeColors.income
                            )
                        }
                    }

                    ReportSection.EXPENSES -> {
                        val exp = bundle.expenseReport
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ReportKpiTile(
                                    label = labels.totalExpenses,
                                    amountRupees = exp.totalExpenseRupees,
                                    currency = currency,
                                    language = lang,
                                    accentColor = themeColors.expense,
                                    comparison = exp.comparison,
                                    invertDeltaColor = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = appearance.innerShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(labels.transactionDetails, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${exp.transactionCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(ReportPeriodType.DAILY, ReportPeriodType.WEEKLY, ReportPeriodType.MONTHLY).forEachIndexed { idx, period ->
                                    FilterChip(
                                        selected = trendGranularityIdx == idx,
                                        onClick = { trendGranularityIdx = idx },
                                        label = { Text(labels.periodTypeTitle(period)) }
                                    )
                                }
                            }
                        }
                        item {
                            val points = when (trendGranularityIdx) {
                                1 -> exp.weeklyTrends
                                2 -> exp.monthlyTrends
                                else -> exp.dailyTrends
                            }
                            InteractiveSingleBarChart(
                                points = points,
                                seriesLabel = labels.totalExpenses,
                                currency = currency,
                                language = lang,
                                selectedBucketKey = uiState.selectedChartBucketKey,
                                onSelectBucket = { onSelectChartBucket(it?.key) },
                                barColor = themeColors.expense
                            )
                        }
                        item {
                            Text(labels.highestSpendingCategories, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            InteractiveCategoryDonutChart(
                                items = exp.byCategory,
                                currency = currency,
                                language = lang,
                                selectedCategoryName = uiState.selectedCategoryDrilldown?.categoryName,
                                onSelectCategory = onSelectCategoryDrilldown
                            )
                        }
                        val filteredList = uiState.selectedCategoryDrilldown?.let { sel ->
                            exp.transactions.filter { it.transaction.categoryName == sel.categoryName }
                        } ?: exp.transactions
                        items(filteredList.take(40), key = { it.transaction.id }) { item ->
                            DetailRowCard(
                                title = item.transaction.categoryName,
                                subtitle = "${item.walletName} • ${DateTimeFormatter.formatDate(item.transaction.transactionDateMillis)}",
                                amountText = ReportStrings.formatRupees(item.transaction.amountRupees, currency, lang),
                                accent = themeColors.expense
                            )
                        }
                    }

                    ReportSection.SAVINGS -> {
                        val sav = bundle.savingsReport
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ReportKpiTile(labels.totalSavings, sav.overview.totalSavingsRupees, currency, lang, MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
                                ReportKpiTile(labels.availableBalance, sav.overview.availableSpendingBalanceRupees, currency, lang, MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ReportKpiTile(labels.contributionsHistory, sav.periodContributionsRupees, currency, lang, themeColors.income, modifier = Modifier.weight(1f))
                                ReportKpiTile(labels.withdrawalsHistory, sav.periodWithdrawalsRupees, currency, lang, themeColors.expense, modifier = Modifier.weight(1f))
                            }
                        }
                        item {
                            InteractiveSingleBarChart(
                                points = sav.monthlyComparisons,
                                seriesLabel = labels.savingsGrowthSection,
                                currency = currency,
                                language = lang,
                                selectedBucketKey = uiState.selectedChartBucketKey,
                                onSelectBucket = { onSelectChartBucket(it?.key) },
                                barColor = MaterialTheme.colorScheme.secondary
                            )
                        }
                        items(sav.goalPerformance, key = { it.goal.id }) { gp ->
                            Surface(
                                shape = appearance.innerShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(gp.goal.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${gp.progressPercent}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                    LinearProgressIndicator(
                                        progress = { (gp.progressPercent / 100f).coerceIn(0f, 1f) },
                                        color = MaterialTheme.colorScheme.secondary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                    Text(
                                        "${ReportStrings.formatRupees(gp.goal.savedAmountRupees, currency, lang)} / ${ReportStrings.formatRupees(gp.goal.targetAmountRupees, currency, lang)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        items(sav.contributionsHistory.take(15), key = { it.id }) { act ->
                            val localizedType = labels.savingsActivityLabel(act.activityType)
                            DetailRowCard(
                                title = act.goalName ?: localizedType,
                                subtitle = "$localizedType • ${DateTimeFormatter.formatDate(act.activityDateMillis)}",
                                amountText = ReportStrings.formatRupees(act.amountRupees, currency, lang),
                                accent = themeColors.income
                            )
                        }
                        items(sav.withdrawalsHistory.take(15), key = { it.id }) { act ->
                            val localizedType = labels.savingsActivityLabel(act.activityType)
                            DetailRowCard(
                                title = act.goalName ?: localizedType,
                                subtitle = "$localizedType • ${DateTimeFormatter.formatDate(act.activityDateMillis)}",
                                amountText = ReportStrings.formatRupees(act.amountRupees, currency, lang),
                                accent = themeColors.expense
                            )
                        }
                    }

                    else -> {
                        renderExtraReportSectionItems(
                            section = section,
                            bundle = bundle,
                            currency = currency,
                            lang = lang,
                            selectedBucketKey = uiState.selectedChartBucketKey,
                            onSelectBucket = onSelectChartBucket,
                            onOpenBudgetDetails = onOpenBudgetDetails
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
