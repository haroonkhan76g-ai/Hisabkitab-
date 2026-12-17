package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.BudgetSnapshotCard
import com.hisabkitab.app.components.FinancialHealthScoreCard
import com.hisabkitab.app.components.InteractiveCategoryDonutChart
import com.hisabkitab.app.components.InteractiveGroupedBarChart
import com.hisabkitab.app.components.InteractiveSingleBarChart
import com.hisabkitab.app.components.InteractiveTrendLineChart
import com.hisabkitab.app.components.ReportKpiTile
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CategoryReportItem
import com.hisabkitab.app.utilities.CompleteReportBundle
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.ReportStrings
import com.hisabkitab.app.utilities.TrendBucketPoint

fun LazyListScope.renderExtraReportSectionItems(
    section: com.hisabkitab.app.models.ReportSection,
    bundle: CompleteReportBundle,
    currency: CurrencyOption,
    lang: ReportLanguage,
    selectedBucketKey: String?,
    onSelectBucket: (String?) -> Unit,
    onOpenBudgetDetails: (Long) -> Unit
) {
    val labels = ReportStrings.forLanguage(lang)
    when (section) {
        com.hisabkitab.app.models.ReportSection.WALLETS -> {
            val w = bundle.walletReport
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportKpiTile(labels.availableBalance, w.availableBalanceRupees, currency, lang, MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    ReportKpiTile(labels.totalSavings, w.savingsBalanceRupees, currency, lang, MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
                }
            }
            item {
                ReportKpiTile(labels.totalNetBalance, w.totalNetBalanceRupees, currency, lang, LocalHisabKitabColors.current.income, modifier = Modifier.fillMaxWidth())
            }
            items(w.walletItems, key = { it.wallet.id }) { item ->
                val appearance = LocalHisabKitabAppearance.current
                Surface(
                    shape = appearance.cardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Column(Modifier.padding(appearance.cardPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(item.wallet.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(labels.walletTypeLabel(item.wallet.walletType), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                ReportStrings.formatRupees(item.currentBalanceRupees, currency, lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "${labels.totalIncome}: ${ReportStrings.formatRupees(item.periodIncomeRupees, currency, lang)} • " +
                                "${labels.totalExpenses}: ${ReportStrings.formatRupees(item.periodExpenseRupees, currency, lang)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.balanceTrend.isNotEmpty()) {
                            InteractiveTrendLineChart(
                                points = item.balanceTrend,
                                seriesLabel = item.wallet.name,
                                currency = currency,
                                language = lang,
                                selectedBucketKey = selectedBucketKey,
                                onSelectBucket = { onSelectBucket(it?.key) }
                            )
                        }
                    }
                }
            }
            if (w.transferHistory.isNotEmpty()) {
                item {
                    Text(labels.walletTransfersHistory, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(w.transferHistory.take(20), key = { it.id }) { tr ->
                    DetailRowCard(
                        title = "${tr.sourceWalletName} → ${tr.destinationWalletName}",
                        subtitle = "${tr.title} • ${DateTimeFormatter.formatDate(tr.dateMillis)}",
                        amountText = ReportStrings.formatRupees(tr.amountRupees, currency, lang),
                        accent = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        com.hisabkitab.app.models.ReportSection.POCKET_MONEY -> {
            val pm = bundle.pocketMoneyReport
            if (!pm.snapshot.hasAnyRecords) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(labels.pocketMoneySection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(labels.noRecordsMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                item {
                    val themeColors = LocalHisabKitabColors.current
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReportKpiTile(labels.allocationHistory, pm.periodAllocatedRupees, currency, lang, themeColors.income, modifier = Modifier.weight(1f))
                        ReportKpiTile(labels.totalExpenses, pm.periodSpentRupees, currency, lang, themeColors.expense, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReportKpiTile(labels.returnedUnused, pm.periodReturnedRupees, currency, lang, MaterialTheme.colorScheme.tertiary, modifier = Modifier.weight(1f))
                        ReportKpiTile(labels.pocketMoneyBalance, pm.remainingBalanceRupees, currency, lang, MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    }
                }
                if (pm.spendingByCategory.isNotEmpty()) {
                    item {
                        InteractiveCategoryDonutChart(
                            items = pm.spendingByCategory,
                            currency = currency,
                            language = lang,
                            selectedCategoryName = null,
                            onSelectCategory = {}
                        )
                    }
                }
                if (pm.monthlyComparisons.isNotEmpty()) {
                    item {
                        InteractiveGroupedBarChart(
                            points = pm.monthlyComparisons.map {
                                TrendBucketPoint(it.monthKey, it.monthLabel, 0L, 0L, it.allocatedRupees, it.spentRupees)
                            },
                            primaryLabel = labels.allocationHistory,
                            secondaryLabel = labels.totalExpenses,
                            currency = currency,
                            language = lang,
                            selectedBucketKey = selectedBucketKey,
                            onSelectBucket = { onSelectBucket(it?.key) }
                        )
                    }
                }
                if (pm.snapshot.subWallets.isNotEmpty()) {
                    items(pm.snapshot.subWallets, key = { "pm_sub_${it.id}_${it.name}" }) { sub ->
                        DetailRowCard(
                            title = sub.name,
                            subtitle = "${labels.totalExpenses}: ${ReportStrings.formatRupees(sub.spentRupees, currency, lang)}",
                            amountText = ReportStrings.formatRupees(sub.remainingRupees, currency, lang),
                            accent = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                items(pm.snapshot.events.take(30), key = { it.id }) { ev ->
                    DetailRowCard(
                        title = "${labels.pocketMoneyKindLabel(ev.kind)} • ${ev.subWalletName}",
                        subtitle = "${ev.categoryName} • ${DateTimeFormatter.formatDate(ev.dateMillis)}",
                        amountText = ReportStrings.formatRupees(ev.amountRupees, currency, lang),
                        accent = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        com.hisabkitab.app.models.ReportSection.BUDGETS -> {
            val br = bundle.budgetReport
            item {
                val themeColors = LocalHisabKitabColors.current
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportKpiTile(labels.budgetLimit, br.combinedSummary.totalBudgetRupees, currency, lang, MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    ReportKpiTile(labels.budgetSpent, br.combinedSummary.totalSpentRupees, currency, lang, themeColors.expense, modifier = Modifier.weight(1f))
                }
            }
            if (br.categoryPerformance.isNotEmpty()) {
                item {
                    InteractiveCategoryDonutChart(
                        items = br.categoryPerformance,
                        currency = currency,
                        language = lang,
                        selectedCategoryName = null,
                        onSelectCategory = {}
                    )
                }
            }
            items(br.rolloverAnalyses, key = { it.snapshot.budget.id }) { analysis ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BudgetSnapshotCard(
                        snapshot = analysis.snapshot,
                        currency = currency,
                        onClick = { onOpenBudgetDetails(analysis.snapshot.budget.id) }
                    )
                    if (analysis.netRolloverImpactRupees != 0L || analysis.previousPeriodSpentRupees != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = "${labels.rolloverAnalysis}: ${ReportStrings.formatRupees(analysis.netRolloverImpactRupees, currency, lang)}" +
                                    (analysis.previousPeriodSpentRupees?.let {
                                        " • ${labels.previousPeriodChange}: ${ReportStrings.formatRupees(it, currency, lang)}"
                                    } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        com.hisabkitab.app.models.ReportSection.FINANCIAL_HEALTH -> {
            val fh = bundle.financialHealth
            item {
                FinancialHealthScoreCard(
                    scoreResult = fh.scoreResult,
                    language = lang
                )
            }
            item {
                val themeColors = LocalHisabKitabColors.current
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportKpiTile(labels.totalIncome, fh.totalIncomeRupees, currency, lang, themeColors.income, modifier = Modifier.weight(1f))
                    ReportKpiTile(labels.totalExpenses, fh.totalExpenseRupees, currency, lang, themeColors.expense, modifier = Modifier.weight(1f))
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportKpiTile(labels.totalSavings, fh.totalSavingsRupees, currency, lang, MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
                    ReportKpiTile(labels.totalNetBalance, fh.totalNetBalanceRupees, currency, lang, MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                }
            }
            item {
                val themeColors = LocalHisabKitabColors.current
                val appearance = LocalHisabKitabAppearance.current
                Surface(
                    shape = appearance.cardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Column(Modifier.padding(appearance.cardPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(labels.strengthsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = themeColors.income)
                        fh.scoreResult.strengths.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        if (fh.scoreResult.attentionAreas.isNotEmpty()) {
                            Text(labels.attentionAreasTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = themeColors.expense)
                            fh.scoreResult.attentionAreas.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        }
                        if (fh.scoreResult.suggestions.isNotEmpty()) {
                            Text(labels.suggestionsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            fh.scoreResult.suggestions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
            item {
                InteractiveTrendLineChart(
                    points = fh.monthlyTrends.map { it.copy(primaryValueRupees = it.netValueRupees) },
                    seriesLabel = labels.netCashflow,
                    currency = currency,
                    language = lang,
                    selectedBucketKey = selectedBucketKey,
                    onSelectBucket = { onSelectBucket(it?.key) },
                    lineColor = MaterialTheme.colorScheme.primary
                )
            }
        }

        com.hisabkitab.app.models.ReportSection.ANNUAL_SUMMARY -> {
            val ann = bundle.annualSummary
            item {
                val themeColors = LocalHisabKitabColors.current
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportKpiTile(
                        label = labels.totalIncome,
                        amountRupees = ann.annualIncomeRupees,
                        currency = currency,
                        language = lang,
                        accentColor = themeColors.income,
                        comparison = ann.incomeYoY,
                        modifier = Modifier.weight(1f)
                    )
                    ReportKpiTile(
                        label = labels.totalExpenses,
                        amountRupees = ann.annualExpenseRupees,
                        currency = currency,
                        language = lang,
                        accentColor = themeColors.expense,
                        comparison = ann.expenseYoY,
                        invertDeltaColor = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportKpiTile(
                        label = labels.netCashflow,
                        amountRupees = ann.annualNetSurplusRupees,
                        currency = currency,
                        language = lang,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    ReportKpiTile(
                        label = labels.savingsGrowthSection,
                        amountRupees = ann.annualSavingsGrowthRupees,
                        currency = currency,
                        language = lang,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        comparison = ann.savingsYoY,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                InteractiveGroupedBarChart(
                    points = ann.monthlyBreakdown.map {
                        TrendBucketPoint(it.monthKey, it.monthLabel.take(3), 0L, 0L, it.incomeRupees, it.expenseRupees)
                    },
                    primaryLabel = labels.totalIncome,
                    secondaryLabel = labels.totalExpenses,
                    currency = currency,
                    language = lang,
                    selectedBucketKey = selectedBucketKey,
                    onSelectBucket = { onSelectBucket(it?.key) }
                )
            }
            item {
                val themeColors = LocalHisabKitabColors.current
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ann.bestMonth?.let { best ->
                        DetailRowCard(
                            title = labels.bestMonthLabel,
                            subtitle = best.monthLabel,
                            amountText = ReportStrings.formatRupees(best.netSurplusRupees, currency, lang),
                            accent = themeColors.income,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    ann.worstMonth?.let { worst ->
                        DetailRowCard(
                            title = labels.worstMonthLabel,
                            subtitle = worst.monthLabel,
                            amountText = ReportStrings.formatRupees(worst.netSurplusRupees, currency, lang),
                            accent = themeColors.expense,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            items(ann.monthlyBreakdown, key = { it.monthKey }) { m ->
                val themeColors = LocalHisabKitabColors.current
                DetailRowCard(
                    title = m.monthLabel,
                    subtitle = "+${ReportStrings.formatRupees(m.incomeRupees, currency, lang)} | -${ReportStrings.formatRupees(m.expenseRupees, currency, lang)}",
                    amountText = ReportStrings.formatRupees(m.netSurplusRupees, currency, lang),
                    accent = if (m.netSurplusRupees >= 0L) themeColors.income else themeColors.expense
                )
            }
        }

        else -> Unit
    }
}

@androidx.compose.runtime.Composable
fun DetailRowCard(
    title: String,
    subtitle: String,
    amountText: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        shape = appearance.innerShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(amountText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}
