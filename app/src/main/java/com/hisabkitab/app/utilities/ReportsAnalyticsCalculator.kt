package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetPeriodEntity
import com.hisabkitab.app.models.BudgetRolloverMode
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.ReportComparisonMode
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.models.SavingsActivityEntity
import com.hisabkitab.app.models.SavingsActivityType
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.TransactionWithWallet
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ReportFilterState(
    val periodType: ReportPeriodType = ReportPeriodType.MONTHLY,
    val referenceMillis: Long = System.currentTimeMillis(),
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val comparisonMode: ReportComparisonMode = ReportComparisonMode.PREVIOUS_PERIOD,
    val customCompareStartMillis: Long? = null,
    val customCompareEndMillis: Long? = null,
    val selectedWalletIds: Set<Long> = emptySet(),
    val selectedCategoryIds: Set<Long> = emptySet(),
    val selectedIncomeSourceIds: Set<Long> = emptySet(),
    val reportLanguage: ReportLanguage = ReportLanguage.ENGLISH
)

data class ReportDateWindow(
    val periodKey: String,
    val periodLabel: String,
    val startMillis: Long,
    val endMillis: Long
)

data class MetricComparison(
    val currentRupees: Long,
    val previousRupees: Long?,
    val deltaRupees: Long,
    val deltaPercent: Int?,
    val hasComparison: Boolean
)

data class TrendBucketPoint(
    val key: String,
    val label: String,
    val startMillis: Long,
    val endMillis: Long,
    val primaryValueRupees: Long,
    val secondaryValueRupees: Long = 0L,
    val netValueRupees: Long = primaryValueRupees - secondaryValueRupees
)

data class CategoryReportItem(
    val categoryId: Long?,
    val categoryName: String,
    val amountRupees: Long,
    val previousAmountRupees: Long?,
    val deltaRupees: Long,
    val deltaPercent: Int?,
    val transactionCount: Int,
    val sharePercentage: Int,
    val iconKey: String? = null,
    val color: WalletColor? = null
)

data class IncomeSourceReportItem(
    val sourceId: Long?,
    val sourceName: String,
    val amountRupees: Long,
    val previousAmountRupees: Long?,
    val deltaRupees: Long,
    val deltaPercent: Int?,
    val transactionCount: Int,
    val sharePercentage: Int,
    val iconKey: String? = null,
    val color: WalletColor? = null
)

data class IncomeReportData(
    val totalIncomeRupees: Long,
    val comparison: MetricComparison,
    val transactionCount: Int,
    val byCategory: List<CategoryReportItem>,
    val highestSources: List<CategoryReportItem>,
    val dailyTrends: List<TrendBucketPoint>,
    val weeklyTrends: List<TrendBucketPoint>,
    val monthlyTrends: List<TrendBucketPoint>,
    val transactions: List<TransactionWithWallet>,
    val byIncomeSource: List<IncomeSourceReportItem> = emptyList()
)

data class ExpenseReportData(
    val totalExpenseRupees: Long,
    val comparison: MetricComparison,
    val transactionCount: Int,
    val byCategory: List<CategoryReportItem>,
    val highestCategories: List<CategoryReportItem>,
    val dailyTrends: List<TrendBucketPoint>,
    val weeklyTrends: List<TrendBucketPoint>,
    val monthlyTrends: List<TrendBucketPoint>,
    val transactions: List<TransactionWithWallet>
)

data class SavingsGoalPerformanceItem(
    val goal: SavingsGoalEntity,
    val progressPercent: Int,
    val remainingRupees: Long,
    val periodContributedRupees: Long,
    val periodWithdrawnRupees: Long
)

data class SavingsReportData(
    val overview: SavingsOverviewSummary,
    val periodContributionsRupees: Long,
    val periodWithdrawalsRupees: Long,
    val periodReversalsRupees: Long,
    val periodNetGrowthRupees: Long,
    val previousPeriodNetGrowthRupees: Long?,
    val growthDeltaPercent: Int?,
    val goalPerformance: List<SavingsGoalPerformanceItem>,
    val contributionsHistory: List<SavingsActivityEntity>,
    val withdrawalsHistory: List<SavingsActivityEntity>,
    val monthlyComparisons: List<TrendBucketPoint>
)

data class WalletTransferRecord(
    val id: Long,
    val title: String,
    val sourceWalletName: String,
    val destinationWalletName: String,
    val amountRupees: Long,
    val dateMillis: Long,
    val description: String?
)

data class WalletReportItem(
    val wallet: WalletEntity,
    val currentBalanceRupees: Long,
    val openingBalanceRupees: Long,
    val periodIncomeRupees: Long,
    val periodExpenseRupees: Long,
    val periodNetCashflowRupees: Long,
    val transactionCount: Int,
    val shareOfNetBalancePercent: Int,
    val balanceTrend: List<TrendBucketPoint>
)

data class WalletReportData(
    val totalNetBalanceRupees: Long,
    val availableBalanceRupees: Long,
    val savingsBalanceRupees: Long,
    val pocketMoneyBalanceRupees: Long,
    val walletItems: List<WalletReportItem>,
    val transferHistory: List<WalletTransferRecord>,
    val recentWalletTransactions: List<TransactionWithWallet>
)

data class PocketMoneyReportData(
    val snapshot: PocketMoneyLedgerSnapshot,
    val periodAllocatedRupees: Long,
    val periodSpentRupees: Long,
    val periodReturnedRupees: Long,
    val remainingBalanceRupees: Long,
    val spendingByCategory: List<CategoryReportItem>,
    val monthlyComparisons: List<PocketMoneyMonthlyComparison>,
    val allocationHistory: List<PocketMoneyEventRecord>,
    val internalTransfers: List<PocketMoneyEventRecord>,
    val returnedHistory: List<PocketMoneyEventRecord>,
    val spendingHistory: List<PocketMoneyEventRecord>
)

data class BudgetRolloverAnalysisItem(
    val snapshot: BudgetProgressSnapshot,
    val periodHistory: List<BudgetPeriodEntity>,
    val previousPeriodSpentRupees: Long?,
    val spentChangePercent: Int?,
    val netRolloverImpactRupees: Long
)

data class BudgetReportData(
    val combinedSummary: CombinedBudgetDashboardSummary,
    val activeSnapshots: List<BudgetProgressSnapshot>,
    val allSnapshots: List<BudgetProgressSnapshot>,
    val approachingBudgets: List<BudgetProgressSnapshot>,
    val exceededBudgets: List<BudgetProgressSnapshot>,
    val categoryPerformance: List<CategoryReportItem>,
    val rolloverAnalyses: List<BudgetRolloverAnalysisItem>,
    val historicalPeriods: List<BudgetPeriodEntity>
)

enum class HealthScoreAvailability {
    INSUFFICIENT_DATA,
    PROVISIONAL,
    FULL
}

data class HealthPillarScore(
    val key: String,
    val title: String,
    val score: Int,
    val maxScore: Int,
    val hasSufficientEvidence: Boolean,
    val summary: String
)

data class FinancialHealthScoreResult(
    val score: Int?,
    val availability: HealthScoreAvailability,
    val dataAvailabilityPercent: Int,
    val missingDimensions: List<String>,
    val pillarScores: List<HealthPillarScore>,
    val methodologySteps: List<String>,
    val strengths: List<String>,
    val attentionAreas: List<String>,
    val suggestions: List<String>,
    val disclaimer: String
) {
    val isProvisional: Boolean
        get() = availability == HealthScoreAvailability.PROVISIONAL
}

data class FinancialHealthReportData(
    val totalIncomeRupees: Long,
    val totalExpenseRupees: Long,
    val totalSavingsRupees: Long,
    val availableBalanceRupees: Long,
    val pocketMoneyBalanceRupees: Long,
    val totalNetBalanceRupees: Long,
    val netCashflowRupees: Long,
    val savingsRatePercent: Int,
    val expenseToIncomeRatioPercent: Int,
    val monthlyTrends: List<TrendBucketPoint>,
    val scoreResult: FinancialHealthScoreResult
)

data class AnnualMonthPerformance(
    val monthKey: String,
    val monthLabel: String,
    val incomeRupees: Long,
    val expenseRupees: Long,
    val netSurplusRupees: Long,
    val savingsNetRupees: Long
)

data class AnnualFinancialSummaryData(
    val currentYearWindow: ReportDateWindow,
    val previousYearWindow: ReportDateWindow,
    val financialYearStartMonth: Int,
    val annualIncomeRupees: Long,
    val annualExpenseRupees: Long,
    val annualNetSurplusRupees: Long,
    val annualSavingsGrowthRupees: Long,
    val incomeYoY: MetricComparison,
    val expenseYoY: MetricComparison,
    val savingsYoY: MetricComparison,
    val bestMonth: AnnualMonthPerformance?,
    val worstMonth: AnnualMonthPerformance?,
    val monthlyBreakdown: List<AnnualMonthPerformance>,
    val budgetSummary: CombinedBudgetDashboardSummary
)

data class MainAnalyticsOverview(
    val incomeComparison: MetricComparison,
    val expenseComparison: MetricComparison,
    val netCashflowComparison: MetricComparison,
    val savingsSummary: SavingsOverviewSummary,
    val periodSavingsGrowthRupees: Long,
    val budgetSummary: CombinedBudgetDashboardSummary,
    val totalNetBalanceRupees: Long,
    val availableBalanceRupees: Long,
    val savingsBalanceRupees: Long,
    val pocketMoneyBalanceRupees: Long,
    val activeWalletCount: Int,
    val cashflowTrend: List<TrendBucketPoint>,
    val topExpenseCategories: List<CategoryReportItem>
)

data class CompleteReportBundle(
    val filter: ReportFilterState,
    val window: ReportDateWindow,
    val comparisonWindow: ReportDateWindow?,
    val financialYearStartMonth: Int,
    val overview: MainAnalyticsOverview,
    val incomeReport: IncomeReportData,
    val expenseReport: ExpenseReportData,
    val savingsReport: SavingsReportData,
    val walletReport: WalletReportData,
    val pocketMoneyReport: PocketMoneyReportData,
    val budgetReport: BudgetReportData,
    val financialHealth: FinancialHealthReportData,
    val annualSummary: AnnualFinancialSummaryData,
    val filteredTransactions: List<TransactionWithWallet>,
    val generatedAtMillis: Long
)

object ReportsAnalyticsCalculator {

    private fun keyDateFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun keyMonthFormat() = SimpleDateFormat("yyyy-MM", Locale.US)
    private fun shortDayFormat() = SimpleDateFormat("dd MMM", Locale.getDefault())
    private fun monthYearFormat() = SimpleDateFormat("MMM yyyy", Locale.getDefault())

    fun resolvePeriodWindow(
        periodType: ReportPeriodType,
        referenceMillis: Long,
        financialYearStartMonth: Int = 1,
        customStartMillis: Long? = null,
        customEndMillis: Long? = null
    ): ReportDateWindow {
        val fyMonth = financialYearStartMonth.coerceIn(1, 12)
        return when (periodType) {
            ReportPeriodType.DAILY -> {
                val start = DateTimeFormatter.startOfDayLocal(referenceMillis)
                val end = DateTimeFormatter.endOfDayLocal(referenceMillis)
                ReportDateWindow(
                    periodKey = "DAILY:${keyDateFormat().format(Date(start))}",
                    periodLabel = DateTimeFormatter.formatDate(start),
                    startMillis = start,
                    endMillis = end
                )
            }
            ReportPeriodType.WEEKLY -> {
                val weekStart = DateTimeFormatter.startOfThisWeekLocal(referenceMillis)
                val endCal = Calendar.getInstance().apply {
                    timeInMillis = weekStart
                    add(Calendar.DAY_OF_YEAR, 6)
                }
                val weekEnd = DateTimeFormatter.endOfDayLocal(endCal.timeInMillis)
                ReportDateWindow(
                    periodKey = "WEEKLY:${keyDateFormat().format(Date(weekStart))}",
                    periodLabel = "${shortDayFormat().format(Date(weekStart))} - ${shortDayFormat().format(Date(weekEnd))}",
                    startMillis = weekStart,
                    endMillis = weekEnd
                )
            }
            ReportPeriodType.MONTHLY -> {
                val cal = Calendar.getInstance().apply {
                    timeInMillis = DateTimeFormatter.startOfDayLocal(referenceMillis)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                val start = DateTimeFormatter.startOfDayLocal(cal.timeInMillis)
                val endCal = (cal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                }
                val end = DateTimeFormatter.endOfDayLocal(endCal.timeInMillis)
                ReportDateWindow(
                    periodKey = "MONTHLY:${keyMonthFormat().format(Date(start))}",
                    periodLabel = monthYearFormat().format(Date(start)),
                    startMillis = start,
                    endMillis = end
                )
            }
            ReportPeriodType.YEARLY -> buildFinancialYearWindow(referenceMillis, fyMonth)
            ReportPeriodType.CUSTOM_RANGE -> {
                val rawStart = customStartMillis ?: DateTimeFormatter.startOfThisMonthLocal(referenceMillis)
                val rawEnd = customEndMillis ?: referenceMillis
                val start = DateTimeFormatter.startOfDayLocal(minOf(rawStart, rawEnd))
                val end = DateTimeFormatter.endOfDayLocal(maxOf(rawStart, rawEnd))
                ReportDateWindow(
                    periodKey = "CUSTOM:${keyDateFormat().format(Date(start))}_${keyDateFormat().format(Date(end))}",
                    periodLabel = "${DateTimeFormatter.formatDate(start)} - ${DateTimeFormatter.formatDate(end)}",
                    startMillis = start,
                    endMillis = end
                )
            }
        }
    }

    fun resolveComparisonWindow(
        primaryWindow: ReportDateWindow,
        periodType: ReportPeriodType,
        comparisonMode: ReportComparisonMode,
        financialYearStartMonth: Int = 1,
        customCompareStartMillis: Long? = null,
        customCompareEndMillis: Long? = null
    ): ReportDateWindow? {
        return when (comparisonMode) {
            ReportComparisonMode.NONE -> null
            ReportComparisonMode.CUSTOM_RANGE -> {
                if (customCompareStartMillis != null && customCompareEndMillis != null) {
                    val start = DateTimeFormatter.startOfDayLocal(minOf(customCompareStartMillis, customCompareEndMillis))
                    val end = DateTimeFormatter.endOfDayLocal(maxOf(customCompareStartMillis, customCompareEndMillis))
                    ReportDateWindow(
                        periodKey = "CMP_CUSTOM:${keyDateFormat().format(Date(start))}_${keyDateFormat().format(Date(end))}",
                        periodLabel = "${DateTimeFormatter.formatDate(start)} - ${DateTimeFormatter.formatDate(end)}",
                        startMillis = start,
                        endMillis = end
                    )
                } else {
                    resolvePreviousPeriodWindow(primaryWindow, periodType, financialYearStartMonth)
                }
            }
            ReportComparisonMode.PREVIOUS_PERIOD ->
                resolvePreviousPeriodWindow(primaryWindow, periodType, financialYearStartMonth)
        }
    }

    private fun countCalendarDaysInclusive(startMillis: Long, endMillis: Long): Int {
        val startDay = DateTimeFormatter.startOfDayLocal(minOf(startMillis, endMillis))
        val endDay = DateTimeFormatter.startOfDayLocal(maxOf(startMillis, endMillis))
        val cal = Calendar.getInstance().apply { timeInMillis = startDay }
        var count = 1
        while (count < 3660 && cal.timeInMillis < endDay) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            count++
        }
        return count
    }

    private fun resolvePreviousPeriodWindow(
        primaryWindow: ReportDateWindow,
        periodType: ReportPeriodType,
        financialYearStartMonth: Int
    ): ReportDateWindow {
        val prevDayCal = Calendar.getInstance().apply {
            timeInMillis = primaryWindow.startMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return when (periodType) {
            ReportPeriodType.DAILY -> resolvePeriodWindow(
                ReportPeriodType.DAILY,
                prevDayCal.timeInMillis,
                financialYearStartMonth
            )
            ReportPeriodType.WEEKLY -> resolvePeriodWindow(
                ReportPeriodType.WEEKLY,
                prevDayCal.timeInMillis,
                financialYearStartMonth
            )
            ReportPeriodType.MONTHLY -> resolvePeriodWindow(
                ReportPeriodType.MONTHLY,
                prevDayCal.timeInMillis,
                financialYearStartMonth
            )
            ReportPeriodType.YEARLY -> resolvePeriodWindow(
                ReportPeriodType.YEARLY,
                prevDayCal.timeInMillis,
                financialYearStartMonth
            )
            ReportPeriodType.CUSTOM_RANGE -> {
                val spanDays = countCalendarDaysInclusive(primaryWindow.startMillis, primaryWindow.endMillis)
                val prevEnd = DateTimeFormatter.endOfDayLocal(prevDayCal.timeInMillis)
                val prevStartCal = (prevDayCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -(spanDays - 1))
                }
                val prevStart = DateTimeFormatter.startOfDayLocal(prevStartCal.timeInMillis)
                ReportDateWindow(
                    periodKey = "PREV_CUSTOM:${keyDateFormat().format(Date(prevStart))}_${keyDateFormat().format(Date(prevEnd))}",
                    periodLabel = "${DateTimeFormatter.formatDate(prevStart)} - ${DateTimeFormatter.formatDate(prevEnd)}",
                    startMillis = prevStart,
                    endMillis = prevEnd
                )
            }
        }
    }

    private fun buildFinancialYearWindow(
        referenceMillis: Long,
        financialYearStartMonth: Int
    ): ReportDateWindow {
        val fyMonth = financialYearStartMonth.coerceIn(1, 12)
        val refCal = Calendar.getInstance().apply {
            timeInMillis = DateTimeFormatter.startOfDayLocal(referenceMillis)
        }
        val startMonthZero = fyMonth - 1
        val refYear = refCal.get(Calendar.YEAR)
        val refMonth = refCal.get(Calendar.MONTH)
        val fyStartYear = if (refMonth >= startMonthZero) refYear else refYear - 1

        val startCal = Calendar.getInstance().apply {
            clear()
            set(fyStartYear, startMonthZero, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.YEAR, 1)
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val start = DateTimeFormatter.startOfDayLocal(startCal.timeInMillis)
        val end = DateTimeFormatter.endOfDayLocal(endCal.timeInMillis)
        return if (fyMonth == 1) {
            ReportDateWindow(
                periodKey = "YEARLY:$fyStartYear",
                periodLabel = "Year $fyStartYear",
                startMillis = start,
                endMillis = end
            )
        } else {
            val endYear = endCal.get(Calendar.YEAR)
            ReportDateWindow(
                periodKey = "FY:$fyStartYear-$endYear-M$fyMonth",
                periodLabel = "FY ${monthYearFormat().format(Date(start))} - ${monthYearFormat().format(Date(end))}",
                startMillis = start,
                endMillis = end
            )
        }
    }

    fun computeMetricComparison(
        currentRupees: Long,
        previousRupees: Long?
    ): MetricComparison {
        if (previousRupees == null) {
            return MetricComparison(
                currentRupees = currentRupees,
                previousRupees = null,
                deltaRupees = 0L,
                deltaPercent = null,
                hasComparison = false
            )
        }
        val delta = currentRupees - previousRupees
        val deltaPct = when {
            previousRupees == 0L && currentRupees == 0L -> 0
            previousRupees == 0L -> null
            else -> ((delta.toDouble() / abs(previousRupees).toDouble()) * 100.0).roundToInt()
        }
        return MetricComparison(
            currentRupees = currentRupees,
            previousRupees = previousRupees,
            deltaRupees = delta,
            deltaPercent = deltaPct,
            hasComparison = true
        )
    }

    fun buildCompleteReportBundle(
        filter: ReportFilterState,
        financialYearStartMonth: Int,
        transactions: List<TransactionEntity>,
        wallets: List<WalletEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        savingsSettings: SavingsSettingsEntity,
        savingsActivities: List<SavingsActivityEntity>,
        budgetSnapshots: List<BudgetProgressSnapshot>,
        budgetPeriods: List<BudgetPeriodEntity>,
        pocketMoneySnapshot: PocketMoneyLedgerSnapshot,
        currency: CurrencyOption = CurrencyOption.PKR,
        categories: List<CategoryEntity> = emptyList(),
        incomeSources: List<IncomeSourceEntity> = emptyList()
    ): CompleteReportBundle {
        val fyMonth = financialYearStartMonth.coerceIn(1, 12)
        val labels = ReportStrings.forLanguage(filter.reportLanguage)
        val window = resolvePeriodWindow(
            periodType = filter.periodType,
            referenceMillis = filter.referenceMillis,
            financialYearStartMonth = fyMonth,
            customStartMillis = filter.customStartMillis,
            customEndMillis = filter.customEndMillis
        )
        val comparisonWindow = resolveComparisonWindow(
            primaryWindow = window,
            periodType = filter.periodType,
            comparisonMode = filter.comparisonMode,
            financialYearStartMonth = fyMonth,
            customCompareStartMillis = filter.customCompareStartMillis,
            customCompareEndMillis = filter.customCompareEndMillis
        )

        val activeUniqueTransactions = transactions
            .filter { !it.isDeleted }
            .distinctBy { it.id }

        val walletMap = wallets.associateBy { it.id }
        val categoryById = categories.associateBy { it.id }
        val categoryByName = categories.associateBy { "${it.type.name}:${it.name.trim().lowercase()}" }
        val sourceById = incomeSources.associateBy { it.id }
        val sourceByName = incomeSources.associateBy { it.name.trim().lowercase() }

        val walletFilter = filter.selectedWalletIds
        val categoryFilter = filter.selectedCategoryIds
        val sourceFilter = filter.selectedIncomeSourceIds

        val scopedTransactions = activeUniqueTransactions.filter { tx ->
            (walletFilter.isEmpty() || tx.walletId in walletFilter) &&
                (categoryFilter.isEmpty() || (tx.categoryId != null && tx.categoryId in categoryFilter)) &&
                (sourceFilter.isEmpty() || (tx.type == TransactionType.INCOME && tx.incomeSourceId != null && tx.incomeSourceId in sourceFilter))
        }

        val pmExpenseTransactions = if (
            pocketMoneySnapshot.includeSpendingInGlobalExpenses &&
            walletFilter.isEmpty() &&
            sourceFilter.isEmpty()
        ) {
            pocketMoneySnapshot.events
                .filter { it.kind == PocketMoneyEventKind.SPENDING }
                .filter { ev -> categoryFilter.isEmpty() || (ev.categoryId != null && ev.categoryId in categoryFilter) }
                .map { ev ->
                    TransactionEntity(
                        id = -1_000_000L - ev.id,
                        type = TransactionType.EXPENSE,
                        amountRupees = ev.amountRupees,
                        walletId = -1L,
                        categoryId = ev.categoryId,
                        categoryName = ev.categoryName,
                        transactionDateMillis = ev.dateMillis,
                        description = ev.description ?: ev.subWalletName
                    )
                }
        } else {
            emptyList()
        }
        val scopedWithPocketMoney = scopedTransactions + pmExpenseTransactions
        val allActiveWithPocketMoney = activeUniqueTransactions + pmExpenseTransactions

        val currentPeriodTxs = scopedTransactions.filter {
            it.transactionDateMillis in window.startMillis..window.endMillis
        }
        val currentPeriodTxsWithPm = scopedWithPocketMoney.filter {
            it.transactionDateMillis in window.startMillis..window.endMillis
        }
        val previousPeriodTxsWithPm = comparisonWindow?.let { cmp ->
            scopedWithPocketMoney.filter { it.transactionDateMillis in cmp.startMillis..cmp.endMillis }
        }

        val currentIncomeTxs = currentPeriodTxsWithPm.filter { it.type == TransactionType.INCOME }
        val currentExpenseTxs = currentPeriodTxsWithPm.filter { it.type == TransactionType.EXPENSE }
        val prevIncomeTxs = previousPeriodTxsWithPm?.filter { it.type == TransactionType.INCOME }
        val prevExpenseTxs = previousPeriodTxsWithPm?.filter { it.type == TransactionType.EXPENSE }

        val totalIncome = currentIncomeTxs.sumOf { it.amountRupees }
        val prevIncome = prevIncomeTxs?.sumOf { it.amountRupees }
        val totalExpense = currentExpenseTxs.sumOf { it.amountRupees }
        val prevExpense = prevExpenseTxs?.sumOf { it.amountRupees }

        val incomeComparison = computeMetricComparison(totalIncome, prevIncome)
        val expenseComparison = computeMetricComparison(totalExpense, prevExpense)
        val netCashflowComparison = computeMetricComparison(
            totalIncome - totalExpense,
            if (prevIncome != null && prevExpense != null) prevIncome - prevExpense else null
        )

        val incomeCategories = buildCategoryComparisons(
            currentTxs = currentIncomeTxs,
            previousTxs = prevIncomeTxs,
            expectedType = TransactionType.INCOME,
            categoryById = categoryById,
            categoryByName = categoryByName
        )
        val incomeBySource = buildIncomeSourceComparisons(
            currentTxs = currentIncomeTxs,
            previousTxs = prevIncomeTxs,
            unspecifiedLabel = labels.unspecifiedSourceLabel,
            sourceById = sourceById,
            sourceByName = sourceByName
        )
        val expenseCategories = buildCategoryComparisons(
            currentTxs = currentExpenseTxs,
            previousTxs = prevExpenseTxs,
            expectedType = TransactionType.EXPENSE,
            categoryById = categoryById,
            categoryByName = categoryByName
        )

        val incomeWithWallets = currentIncomeTxs.toWithWallet(walletMap)
        val expenseWithWallets = currentExpenseTxs.toWithWallet(walletMap)
        val allPeriodWithWallets = currentPeriodTxs
            .filter { it.type == TransactionType.INCOME || it.type == TransactionType.EXPENSE }
            .toWithWallet(walletMap)

        val incomeDaily = buildDailyTrend(currentIncomeTxs, window)
        val incomeWeekly = buildWeeklyTrend(currentIncomeTxs, window)
        val incomeMonthly = buildMonthlyTrendSingleSeries(currentIncomeTxs, window, fyMonth)

        val expenseDaily = buildDailyTrend(currentExpenseTxs, window)
        val expenseWeekly = buildWeeklyTrend(currentExpenseTxs, window)
        val expenseMonthly = buildMonthlyTrendSingleSeries(currentExpenseTxs, window, fyMonth)

        val cashflowTrend = buildCashflowMonthlyTrend(
            transactions = scopedWithPocketMoney,
            window = window,
            financialYearStartMonth = fyMonth
        )

        val incomeReport = IncomeReportData(
            totalIncomeRupees = totalIncome,
            comparison = incomeComparison,
            transactionCount = currentIncomeTxs.size,
            byCategory = incomeCategories,
            highestSources = incomeCategories.take(5),
            dailyTrends = incomeDaily,
            weeklyTrends = incomeWeekly,
            monthlyTrends = incomeMonthly,
            transactions = incomeWithWallets,
            byIncomeSource = incomeBySource
        )

        val expenseReport = ExpenseReportData(
            totalExpenseRupees = totalExpense,
            comparison = expenseComparison,
            transactionCount = currentExpenseTxs.size,
            byCategory = expenseCategories,
            highestCategories = expenseCategories.take(5),
            dailyTrends = expenseDaily,
            weeklyTrends = expenseWeekly,
            monthlyTrends = expenseMonthly,
            transactions = expenseWithWallets
        )

        // Savings Analytics (reuses SavingsCalculator; transfers & withdrawals are NOT income/expense)
        val savingsOverview = SavingsCalculator.computeOverviewSummary(wallets, savingsGoals, savingsSettings)
        val savingsReport = buildSavingsReportData(
            overview = savingsOverview,
            goals = savingsGoals,
            activities = savingsActivities,
            window = window,
            comparisonWindow = comparisonWindow,
            financialYearStartMonth = fyMonth
        )

        // Wallet & Net Balance Analytics (Available + Savings + Pocket Money without double-counting)
        val walletReport = buildWalletReportData(
            wallets = if (walletFilter.isEmpty()) wallets else wallets.filter { it.id in walletFilter },
            allWalletsForNetBalance = wallets,
            periodTransactions = currentPeriodTxs,
            allActiveTransactions = activeUniqueTransactions,
            savingsActivities = savingsActivities,
            pocketMoneySnapshot = pocketMoneySnapshot,
            window = window,
            language = filter.reportLanguage
        )

        // Pocket Money Analytics (compatible provider; zero invented records)
        val pocketMoneyReport = buildPocketMoneyReportData(
            snapshot = pocketMoneySnapshot,
            window = window,
            financialYearStartMonth = fyMonth,
            categoryById = categoryById,
            categoryByName = categoryByName
        )

        // Budget Analytics (strictly reuses BudgetProgressSnapshot & BudgetCalculator!)
        val budgetReport = buildBudgetReportData(
            allSnapshots = budgetSnapshots,
            budgetPeriods = budgetPeriods,
            allTransactions = activeUniqueTransactions,
            categoryById = categoryById,
            categoryByName = categoryByName
        )

        // Annual Financial Summary (FY-aligned)
        val annualSummary = buildAnnualFinancialSummary(
            referenceMillis = filter.referenceMillis,
            financialYearStartMonth = fyMonth,
            transactions = scopedWithPocketMoney,
            savingsActivities = savingsActivities,
            budgetSummary = budgetReport.combinedSummary
        )

        // Financial Health Summary & 0-100 Score (based purely on genuine local records)
        val financialHealth = buildFinancialHealthData(
            totalIncomeRupees = totalIncome,
            totalExpenseRupees = totalExpense,
            savingsOverview = savingsOverview,
            pocketMoneyBalanceRupees = walletReport.pocketMoneyBalanceRupees,
            netBalanceRupees = walletReport.totalNetBalanceRupees,
            allActiveTransactions = allActiveWithPocketMoney,
            periodTransactions = currentPeriodTxsWithPm,
            budgetSnapshots = budgetReport.activeSnapshots,
            allBudgets = budgetSnapshots.map { it.budget },
            savingsGoals = savingsGoals,
            savingsActivities = savingsActivities,
            monthlyTrends = cashflowTrend,
            language = filter.reportLanguage,
            currency = currency
        )

        val overview = MainAnalyticsOverview(
            incomeComparison = incomeComparison,
            expenseComparison = expenseComparison,
            netCashflowComparison = netCashflowComparison,
            savingsSummary = savingsOverview,
            periodSavingsGrowthRupees = savingsReport.periodNetGrowthRupees,
            budgetSummary = budgetReport.combinedSummary,
            totalNetBalanceRupees = walletReport.totalNetBalanceRupees,
            availableBalanceRupees = walletReport.availableBalanceRupees,
            savingsBalanceRupees = walletReport.savingsBalanceRupees,
            pocketMoneyBalanceRupees = walletReport.pocketMoneyBalanceRupees,
            activeWalletCount = wallets.count { it.isActive },
            cashflowTrend = cashflowTrend,
            topExpenseCategories = expenseCategories.take(5)
        )

        return CompleteReportBundle(
            filter = filter,
            window = window,
            comparisonWindow = comparisonWindow,
            financialYearStartMonth = fyMonth,
            overview = overview,
            incomeReport = incomeReport,
            expenseReport = expenseReport,
            savingsReport = savingsReport,
            walletReport = walletReport,
            pocketMoneyReport = pocketMoneyReport,
            budgetReport = budgetReport,
            financialHealth = financialHealth,
            annualSummary = annualSummary,
            filteredTransactions = allPeriodWithWallets,
            generatedAtMillis = filter.referenceMillis
        )
    }

    private fun buildCategoryComparisons(
        currentTxs: List<TransactionEntity>,
        previousTxs: List<TransactionEntity>?,
        expectedType: TransactionType,
        categoryById: Map<Long, CategoryEntity>,
        categoryByName: Map<String, CategoryEntity>
    ): List<CategoryReportItem> {
        val totalCurrent = currentTxs.sumOf { it.amountRupees }
        val prevMap = previousTxs
            ?.groupBy { it.categoryId to it.categoryName }
            ?.mapValues { (_, list) -> list.sumOf { it.amountRupees } }

        val currentGrouped = currentTxs.groupBy { it.categoryId to it.categoryName }
        val allKeys = buildSet {
            addAll(currentGrouped.keys)
            prevMap?.keys?.let { addAll(it) }
        }

        return allKeys
            .map { key ->
                val list = currentGrouped[key].orEmpty()
                val amount = list.sumOf { it.amountRupees }
                val prevAmount = prevMap?.get(key) ?: if (prevMap != null) 0L else null
                val cmp = computeMetricComparison(amount, prevAmount)
                val share = if (totalCurrent > 0L) {
                    ((amount * 100L) / totalCurrent).toInt().coerceIn(0, 100)
                } else {
                    0
                }
                val resolvedCategory = key.first?.let { categoryById[it] }
                    ?: categoryByName["${expectedType.name}:${key.second.trim().lowercase()}"]
                CategoryReportItem(
                    categoryId = key.first,
                    categoryName = key.second,
                    amountRupees = amount,
                    previousAmountRupees = cmp.previousRupees,
                    deltaRupees = cmp.deltaRupees,
                    deltaPercent = cmp.deltaPercent,
                    transactionCount = list.size,
                    sharePercentage = share,
                    iconKey = resolvedCategory?.iconKey,
                    color = resolvedCategory?.color
                )
            }
            .filter { it.amountRupees > 0L || (it.previousAmountRupees ?: 0L) > 0L }
            .sortedWith(compareByDescending<CategoryReportItem> { it.amountRupees }.thenBy { it.categoryName })
    }

    private fun buildIncomeSourceComparisons(
        currentTxs: List<TransactionEntity>,
        previousTxs: List<TransactionEntity>?,
        unspecifiedLabel: String,
        sourceById: Map<Long, IncomeSourceEntity>,
        sourceByName: Map<String, IncomeSourceEntity>
    ): List<IncomeSourceReportItem> {
        val totalCurrent = currentTxs.sumOf { it.amountRupees }
        val keyFor: (TransactionEntity) -> Pair<Long?, String> = { tx ->
            val label = tx.incomeSourceName?.takeIf { it.isNotBlank() } ?: unspecifiedLabel
            tx.incomeSourceId to label
        }
        val prevMap = previousTxs
            ?.groupBy(keyFor)
            ?.mapValues { (_, list) -> list.sumOf { it.amountRupees } }

        val currentGrouped = currentTxs.groupBy(keyFor)
        val allKeys = buildSet {
            addAll(currentGrouped.keys)
            prevMap?.keys?.let { addAll(it) }
        }

        return allKeys
            .map { key ->
                val list = currentGrouped[key].orEmpty()
                val amount = list.sumOf { it.amountRupees }
                val prevAmount = prevMap?.get(key) ?: if (prevMap != null) 0L else null
                val cmp = computeMetricComparison(amount, prevAmount)
                val share = if (totalCurrent > 0L) {
                    ((amount * 100L) / totalCurrent).toInt().coerceIn(0, 100)
                } else {
                    0
                }
                val resolvedSource = key.first?.let { sourceById[it] }
                    ?: sourceByName[key.second.trim().lowercase()]
                IncomeSourceReportItem(
                    sourceId = key.first,
                    sourceName = key.second,
                    amountRupees = amount,
                    previousAmountRupees = cmp.previousRupees,
                    deltaRupees = cmp.deltaRupees,
                    deltaPercent = cmp.deltaPercent,
                    transactionCount = list.size,
                    sharePercentage = share,
                    iconKey = resolvedSource?.iconKey,
                    color = resolvedSource?.color
                )
            }
            .filter { it.amountRupees > 0L || (it.previousAmountRupees ?: 0L) > 0L }
            .sortedWith(compareByDescending<IncomeSourceReportItem> { it.amountRupees }.thenBy { it.sourceName })
    }

    private fun buildSavingsReportData(
        overview: SavingsOverviewSummary,
        goals: List<SavingsGoalEntity>,
        activities: List<SavingsActivityEntity>,
        window: ReportDateWindow,
        comparisonWindow: ReportDateWindow?,
        financialYearStartMonth: Int
    ): SavingsReportData {
        val periodActivities = activities.filter {
            it.activityDateMillis in window.startMillis..window.endMillis
        }
        val contributions = periodActivities.filter {
            it.activityType == SavingsActivityType.MANUAL_CONTRIBUTION ||
                it.activityType == SavingsActivityType.AUTO_ALLOCATION
        }
        val withdrawals = periodActivities.filter {
            it.activityType == SavingsActivityType.WITHDRAWAL
        }
        val reversals = periodActivities.filter {
            it.activityType == SavingsActivityType.ALLOCATION_REVERSAL
        }

        val contributedSum = contributions.sumOf { it.amountRupees }
        val withdrawnSum = withdrawals.sumOf { it.amountRupees }
        val reversedSum = reversals.sumOf { it.amountRupees }
        val netGrowth = contributedSum - withdrawnSum - reversedSum

        val prevNetGrowth = comparisonWindow?.let { cmp ->
            val cmpActs = activities.filter { it.activityDateMillis in cmp.startMillis..cmp.endMillis }
            val cIn = cmpActs.filter {
                it.activityType == SavingsActivityType.MANUAL_CONTRIBUTION ||
                    it.activityType == SavingsActivityType.AUTO_ALLOCATION
            }.sumOf { it.amountRupees }
            val cOut = cmpActs.filter { it.activityType == SavingsActivityType.WITHDRAWAL }.sumOf { it.amountRupees }
            val cRev = cmpActs.filter { it.activityType == SavingsActivityType.ALLOCATION_REVERSAL }.sumOf { it.amountRupees }
            cIn - cOut - cRev
        }
        val growthCmp = computeMetricComparison(netGrowth, prevNetGrowth)

        val goalPerformance = goals.map { goal ->
            val gContrib = periodActivities
                .filter {
                    it.goalId == goal.id && (
                        it.activityType == SavingsActivityType.MANUAL_CONTRIBUTION ||
                            it.activityType == SavingsActivityType.AUTO_ALLOCATION ||
                            it.activityType == SavingsActivityType.GOAL_ALLOCATION
                        )
                }
                .sumOf { it.amountRupees }
            val gWithdrawn = periodActivities
                .filter {
                    it.goalId == goal.id && (
                        it.activityType == SavingsActivityType.WITHDRAWAL ||
                            it.activityType == SavingsActivityType.ALLOCATION_REVERSAL
                        )
                }
                .sumOf { it.amountRupees }
            SavingsGoalPerformanceItem(
                goal = goal,
                progressPercent = SavingsCalculator.computeGoalProgressPercent(goal),
                remainingRupees = max(0L, goal.targetAmountRupees - goal.savedAmountRupees),
                periodContributedRupees = gContrib,
                periodWithdrawnRupees = gWithdrawn
            )
        }.sortedByDescending { it.goal.savedAmountRupees }

        val monthlySeries = buildMonthlySavingsSeries(
            activities = activities,
            anchorEndMillis = window.endMillis,
            financialYearStartMonth = financialYearStartMonth
        )

        return SavingsReportData(
            overview = overview,
            periodContributionsRupees = contributedSum,
            periodWithdrawalsRupees = withdrawnSum,
            periodReversalsRupees = reversedSum,
            periodNetGrowthRupees = netGrowth,
            previousPeriodNetGrowthRupees = prevNetGrowth,
            growthDeltaPercent = growthCmp.deltaPercent,
            goalPerformance = goalPerformance,
            contributionsHistory = periodActivities
                .filter {
                    it.activityType == SavingsActivityType.MANUAL_CONTRIBUTION ||
                        it.activityType == SavingsActivityType.AUTO_ALLOCATION ||
                        it.activityType == SavingsActivityType.GOAL_ALLOCATION
                }
                .sortedByDescending { it.activityDateMillis },
            withdrawalsHistory = withdrawals.sortedByDescending { it.activityDateMillis },
            monthlyComparisons = monthlySeries
        )
    }

    private fun buildWalletReportData(
        wallets: List<WalletEntity>,
        allWalletsForNetBalance: List<WalletEntity>,
        periodTransactions: List<TransactionEntity>,
        allActiveTransactions: List<TransactionEntity>,
        savingsActivities: List<SavingsActivityEntity>,
        pocketMoneySnapshot: PocketMoneyLedgerSnapshot,
        window: ReportDateWindow,
        language: ReportLanguage = ReportLanguage.ENGLISH
    ): WalletReportData {
        val labels = ReportStrings.forLanguage(language)
        val availableBalance = SavingsCalculator.computeAvailableBalanceRupees(allWalletsForNetBalance)
        val savingsBalance = SavingsCalculator.computeTotalSavingsRupees(allWalletsForNetBalance)
        // Rule: Total Net Balance = Available Balance + Savings Balance + Pocket Money Balance without double-counting.
        // In current schema, TransactionType.POCKET_MONEY does not deduct from WalletEntity.balanceMinor unless
        // moved to an external pocket-money sub-wallet; keeping pocketMoneyBalance separate when present avoids double-counting.
        val pocketMoneyBalance = if (pocketMoneySnapshot.isModuleImplemented) {
            pocketMoneySnapshot.remainingBalanceRupees
        } else {
            0L
        }
        val totalNetBalance = availableBalance + savingsBalance + pocketMoneyBalance

        val periodSavingsTransfers = savingsActivities
            .filter {
                it.activityDateMillis in window.startMillis..window.endMillis &&
                    it.sourceWalletId != null &&
                    it.destinationWalletId != null &&
                    it.sourceWalletId != it.destinationWalletId
            }
            .map { act ->
                WalletTransferRecord(
                    id = act.id,
                    title = labels.savingsActivityLabel(act.activityType),
                    sourceWalletName = act.sourceWalletName ?: labels.walletHeader,
                    destinationWalletName = act.destinationWalletName ?: labels.totalSavings,
                    amountRupees = act.amountRupees,
                    dateMillis = act.activityDateMillis,
                    description = act.description
                )
            }

        val walletItems = wallets.map { wallet ->
            val currentBal = TransactionBalanceCalculator.minorToRupees(wallet.balanceMinor)
            val openingBal = TransactionBalanceCalculator.minorToRupees(wallet.openingBalanceMinor)
            val walletTxs = periodTransactions.filter { it.walletId == wallet.id }
            val allWalletTxs = allActiveTransactions.filter { it.walletId == wallet.id }
            val wIncome = walletTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountRupees }
            val wExpense = walletTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountRupees }
            val share = if (totalNetBalance > 0L && currentBal > 0L) {
                ((currentBal * 100L) / totalNetBalance).toInt().coerceIn(0, 100)
            } else {
                0
            }
            val trend = buildWalletBalanceTrend(
                wallet = wallet,
                allWalletTxs = allWalletTxs,
                savingsActivities = savingsActivities,
                pocketMoneyEvents = pocketMoneySnapshot.events,
                window = window
            )
            WalletReportItem(
                wallet = wallet,
                currentBalanceRupees = currentBal,
                openingBalanceRupees = openingBal,
                periodIncomeRupees = wIncome,
                periodExpenseRupees = wExpense,
                periodNetCashflowRupees = wIncome - wExpense,
                transactionCount = walletTxs.size,
                shareOfNetBalancePercent = share,
                balanceTrend = trend
            )
        }.sortedByDescending { it.currentBalanceRupees }

        val walletMap = allWalletsForNetBalance.associateBy { it.id }
        val recentTxs = periodTransactions
            .filter { it.type == TransactionType.INCOME || it.type == TransactionType.EXPENSE }
            .toWithWallet(walletMap)

        return WalletReportData(
            totalNetBalanceRupees = totalNetBalance,
            availableBalanceRupees = availableBalance,
            savingsBalanceRupees = savingsBalance,
            pocketMoneyBalanceRupees = pocketMoneyBalance,
            walletItems = walletItems,
            transferHistory = periodSavingsTransfers.sortedByDescending { it.dateMillis },
            recentWalletTransactions = recentTxs
        )
    }

    private fun buildWalletBalanceTrend(
        wallet: WalletEntity,
        allWalletTxs: List<TransactionEntity>,
        savingsActivities: List<SavingsActivityEntity>,
        pocketMoneyEvents: List<PocketMoneyEventRecord>,
        window: ReportDateWindow
    ): List<TrendBucketPoint> {
        val currentRupees = TransactionBalanceCalculator.minorToRupees(wallet.balanceMinor)
        val buckets = enumerateDailyOrMonthlyBuckets(window, maxPoints = 6)
        if (buckets.isEmpty()) return emptyList()

        // Reconstruct bucket end balances backward from current balance using active cashflow + savings/PM transfers after each bucket end.
        return buckets.map { (key, label, start, end) ->
            var deltaAfterBucket = 0L
            for (tx in allWalletTxs) {
                if (tx.transactionDateMillis > end) {
                    deltaAfterBucket += when (tx.type) {
                        TransactionType.INCOME -> tx.amountRupees
                        TransactionType.EXPENSE -> -tx.amountRupees
                        else -> 0L
                    }
                }
            }
            for (act in savingsActivities) {
                if (act.activityDateMillis > end &&
                    act.sourceWalletId != null &&
                    act.destinationWalletId != null &&
                    act.sourceWalletId != act.destinationWalletId
                ) {
                    if (act.sourceWalletId == wallet.id) {
                        deltaAfterBucket -= act.amountRupees
                    }
                    if (act.destinationWalletId == wallet.id) {
                        deltaAfterBucket += act.amountRupees
                    }
                }
            }
            for (ev in pocketMoneyEvents) {
                if (ev.dateMillis > end && ev.sourceWalletId == wallet.id) {
                    when (ev.kind) {
                        PocketMoneyEventKind.ALLOCATION -> deltaAfterBucket -= ev.amountRupees
                        PocketMoneyEventKind.RETURN_UNUSED -> deltaAfterBucket += ev.amountRupees
                        else -> Unit
                    }
                }
            }
            val balanceAtBucketEnd = currentRupees - deltaAfterBucket
            TrendBucketPoint(
                key = key,
                label = label,
                startMillis = start,
                endMillis = end,
                primaryValueRupees = balanceAtBucketEnd,
                secondaryValueRupees = 0L,
                netValueRupees = balanceAtBucketEnd
            )
        }
    }

    private fun buildPocketMoneyReportData(
        snapshot: PocketMoneyLedgerSnapshot,
        window: ReportDateWindow,
        financialYearStartMonth: Int,
        categoryById: Map<Long, CategoryEntity>,
        categoryByName: Map<String, CategoryEntity>
    ): PocketMoneyReportData {
        val periodEvents = snapshot.events.filter {
            it.dateMillis in window.startMillis..window.endMillis
        }
        val allocations = periodEvents.filter { it.kind == PocketMoneyEventKind.ALLOCATION }
        val reversals = periodEvents.filter { it.isReversal }
        val spendings = periodEvents.filter { it.kind == PocketMoneyEventKind.SPENDING }
        val transfers = periodEvents.filter { it.kind == PocketMoneyEventKind.INTERNAL_TRANSFER }
        val returned = periodEvents.filter { it.kind == PocketMoneyEventKind.RETURN_UNUSED && !it.isReversal }

        val periodAlloc = (allocations.sumOf { it.amountRupees } - reversals.sumOf { it.amountRupees })
            .coerceAtLeast(0L)
        val periodSpent = spendings.sumOf { it.amountRupees }
        val periodRet = returned.sumOf { it.amountRupees }

        val spendingCats = spendings
            .groupBy { it.categoryId to it.categoryName }
            .map { (key, list) ->
                val sum = list.sumOf { it.amountRupees }
                val share = if (periodSpent > 0L) ((sum * 100L) / periodSpent).toInt().coerceIn(0, 100) else 0
                val resolvedCategory = key.first?.let { categoryById[it] }
                    ?: categoryByName["${TransactionType.EXPENSE.name}:${key.second.trim().lowercase()}"]
                CategoryReportItem(
                    categoryId = key.first,
                    categoryName = key.second,
                    amountRupees = sum,
                    previousAmountRupees = null,
                    deltaRupees = 0L,
                    deltaPercent = null,
                    transactionCount = list.size,
                    sharePercentage = share,
                    iconKey = resolvedCategory?.iconKey,
                    color = resolvedCategory?.color
                )
            }
            .sortedByDescending { it.amountRupees }

        val monthBuckets = buildLastSixMonthBuckets(window.endMillis, financialYearStartMonth)
        val monthlyComparisons = monthBuckets.map { (key, label, start, end) ->
            val mEvents = snapshot.events.filter { it.dateMillis in start..end }
            val mAlloc = mEvents.filter { it.kind == PocketMoneyEventKind.ALLOCATION }.sumOf { it.amountRupees }
            val mRev = mEvents.filter { it.isReversal }.sumOf { it.amountRupees }
            PocketMoneyMonthlyComparison(
                monthKey = key,
                monthLabel = label,
                allocatedRupees = (mAlloc - mRev).coerceAtLeast(0L),
                spentRupees = mEvents.filter { it.kind == PocketMoneyEventKind.SPENDING }.sumOf { it.amountRupees },
                returnedRupees = mEvents.filter { it.kind == PocketMoneyEventKind.RETURN_UNUSED && !it.isReversal }.sumOf { it.amountRupees }
            )
        }

        return PocketMoneyReportData(
            snapshot = snapshot,
            periodAllocatedRupees = periodAlloc,
            periodSpentRupees = periodSpent,
            periodReturnedRupees = periodRet,
            remainingBalanceRupees = snapshot.remainingBalanceRupees,
            spendingByCategory = spendingCats,
            monthlyComparisons = monthlyComparisons,
            allocationHistory = allocations,
            internalTransfers = transfers,
            returnedHistory = returned,
            spendingHistory = spendings
        )
    }

    private fun buildBudgetReportData(
        allSnapshots: List<BudgetProgressSnapshot>,
        budgetPeriods: List<BudgetPeriodEntity>,
        allTransactions: List<TransactionEntity>,
        categoryById: Map<Long, CategoryEntity>,
        categoryByName: Map<String, CategoryEntity>
    ): BudgetReportData {
        val activeSnapshots = allSnapshots.filter { it.budget.status == BudgetStatus.ACTIVE }
        val combinedSummary = BudgetCalculator.computeCombinedDashboardSummary(
            activeSnapshots = activeSnapshots,
            allTransactions = allTransactions
        )

        val distinctBudgetTxs = activeSnapshots
            .flatMap { it.matchingTransactions }
            .distinctBy { it.id }
        val categoryPerf = BudgetCalculator.computeCategoryBreakdown(distinctBudgetTxs)
            .map { br ->
                val resolvedCategory = br.categoryId?.let { categoryById[it] }
                    ?: categoryByName["${TransactionType.EXPENSE.name}:${br.categoryName.trim().lowercase()}"]
                CategoryReportItem(
                    categoryId = br.categoryId,
                    categoryName = br.categoryName,
                    amountRupees = br.spentRupees,
                    previousAmountRupees = null,
                    deltaRupees = 0L,
                    deltaPercent = null,
                    transactionCount = br.transactionCount,
                    sharePercentage = br.sharePercentage,
                    iconKey = resolvedCategory?.iconKey,
                    color = resolvedCategory?.color
                )
            }

        val periodsByBudget = budgetPeriods.groupBy { it.budgetId }
        val rolloverAnalyses = allSnapshots.map { snapshot ->
            val history = periodsByBudget[snapshot.budget.id]
                .orEmpty()
                .sortedByDescending { it.periodStartMillis }
            val previousClosed = history.firstOrNull {
                it.isClosed && it.periodKey != snapshot.periodWindow.periodKey
            }
            val prevSpent = previousClosed?.closedSpentRupees
            val pctChange = if (prevSpent != null && prevSpent > 0L) {
                (((snapshot.spentRupees - prevSpent).toDouble() / prevSpent.toDouble()) * 100.0).roundToInt()
            } else {
                null
            }
            BudgetRolloverAnalysisItem(
                snapshot = snapshot,
                periodHistory = history,
                previousPeriodSpentRupees = prevSpent,
                spentChangePercent = pctChange,
                netRolloverImpactRupees = snapshot.carriedForwardRupees
            )
        }

        return BudgetReportData(
            combinedSummary = combinedSummary,
            activeSnapshots = activeSnapshots,
            allSnapshots = allSnapshots,
            approachingBudgets = activeSnapshots.filter { it.isApproachingLimit },
            exceededBudgets = activeSnapshots.filter { it.isExceeded },
            categoryPerformance = categoryPerf,
            rolloverAnalyses = rolloverAnalyses,
            historicalPeriods = budgetPeriods.sortedByDescending { it.periodStartMillis }
        )
    }

    private fun buildAnnualFinancialSummary(
        referenceMillis: Long,
        financialYearStartMonth: Int,
        transactions: List<TransactionEntity>,
        savingsActivities: List<SavingsActivityEntity>,
        budgetSummary: CombinedBudgetDashboardSummary
    ): AnnualFinancialSummaryData {
        val currentFy = buildFinancialYearWindow(referenceMillis, financialYearStartMonth)
        val prevDayCal = Calendar.getInstance().apply {
            timeInMillis = currentFy.startMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val prevFy = buildFinancialYearWindow(prevDayCal.timeInMillis, financialYearStartMonth)

        val monthWindows = enumerate12MonthsOfYear(currentFy.startMillis)
        val monthlyBreakdown = monthWindows.map { (key, label, start, end) ->
            val mTxs = transactions.filter { it.transactionDateMillis in start..end }
            val mIncome = mTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountRupees }
            val mExpense = mTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountRupees }
            val mSavingsNet = computeSavingsNetInRange(savingsActivities, start, end)
            AnnualMonthPerformance(
                monthKey = key,
                monthLabel = label,
                incomeRupees = mIncome,
                expenseRupees = mExpense,
                netSurplusRupees = mIncome - mExpense,
                savingsNetRupees = mSavingsNet
            )
        }

        val annualIncome = monthlyBreakdown.sumOf { it.incomeRupees }
        val annualExpense = monthlyBreakdown.sumOf { it.expenseRupees }
        val annualSavingsGrowth = monthlyBreakdown.sumOf { it.savingsNetRupees }

        val prevTxs = transactions.filter { it.transactionDateMillis in prevFy.startMillis..prevFy.endMillis }
        val prevIncome = prevTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountRupees }
        val prevExpense = prevTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountRupees }
        val prevSavingsGrowth = computeSavingsNetInRange(savingsActivities, prevFy.startMillis, prevFy.endMillis)

        val activeMonths = monthlyBreakdown.filter {
            it.incomeRupees > 0L || it.expenseRupees > 0L || it.savingsNetRupees != 0L
        }
        val bestMonth = activeMonths.maxByOrNull { it.netSurplusRupees }
        val worstMonth = activeMonths.minByOrNull { it.netSurplusRupees }

        return AnnualFinancialSummaryData(
            currentYearWindow = currentFy,
            previousYearWindow = prevFy,
            financialYearStartMonth = financialYearStartMonth,
            annualIncomeRupees = annualIncome,
            annualExpenseRupees = annualExpense,
            annualNetSurplusRupees = annualIncome - annualExpense,
            annualSavingsGrowthRupees = annualSavingsGrowth,
            incomeYoY = computeMetricComparison(annualIncome, prevIncome),
            expenseYoY = computeMetricComparison(annualExpense, prevExpense),
            savingsYoY = computeMetricComparison(annualSavingsGrowth, prevSavingsGrowth),
            bestMonth = bestMonth,
            worstMonth = worstMonth,
            monthlyBreakdown = monthlyBreakdown,
            budgetSummary = budgetSummary
        )
    }

    private fun buildFinancialHealthData(
        totalIncomeRupees: Long,
        totalExpenseRupees: Long,
        savingsOverview: SavingsOverviewSummary,
        pocketMoneyBalanceRupees: Long,
        netBalanceRupees: Long,
        allActiveTransactions: List<TransactionEntity>,
        periodTransactions: List<TransactionEntity>,
        budgetSnapshots: List<BudgetProgressSnapshot>,
        allBudgets: List<BudgetEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        savingsActivities: List<SavingsActivityEntity>,
        monthlyTrends: List<TrendBucketPoint>,
        language: ReportLanguage,
        currency: CurrencyOption
    ): FinancialHealthReportData {
        val netCashflow = totalIncomeRupees - totalExpenseRupees
        val savingsRate = if (totalIncomeRupees > 0L) {
            (((totalIncomeRupees - totalExpenseRupees).toDouble() / totalIncomeRupees.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(-999, 100)
        } else {
            0
        }
        val expenseRatio = if (totalIncomeRupees > 0L) {
            ((totalExpenseRupees.toDouble() / totalIncomeRupees.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(0, 999)
        } else {
            0
        }

        val scoreResult = computeFinancialHealthScore(
            periodIncomeRupees = totalIncomeRupees,
            periodExpenseRupees = totalExpenseRupees,
            allActiveTransactions = allActiveTransactions,
            savingsOverview = savingsOverview,
            budgetSnapshots = budgetSnapshots,
            allBudgets = allBudgets,
            savingsGoals = savingsGoals,
            savingsActivities = savingsActivities,
            periodTransactions = periodTransactions,
            language = language,
            currency = currency
        )

        return FinancialHealthReportData(
            totalIncomeRupees = totalIncomeRupees,
            totalExpenseRupees = totalExpenseRupees,
            totalSavingsRupees = savingsOverview.totalSavingsRupees,
            availableBalanceRupees = savingsOverview.availableSpendingBalanceRupees,
            pocketMoneyBalanceRupees = pocketMoneyBalanceRupees,
            totalNetBalanceRupees = netBalanceRupees,
            netCashflowRupees = netCashflow,
            savingsRatePercent = savingsRate,
            expenseToIncomeRatioPercent = expenseRatio,
            monthlyTrends = monthlyTrends,
            scoreResult = scoreResult
        )
    }

    fun computeFinancialHealthScore(
        periodIncomeRupees: Long,
        periodExpenseRupees: Long,
        allActiveTransactions: List<TransactionEntity>,
        savingsOverview: SavingsOverviewSummary,
        budgetSnapshots: List<BudgetProgressSnapshot>,
        allBudgets: List<BudgetEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        savingsActivities: List<SavingsActivityEntity>,
        periodTransactions: List<TransactionEntity> = allActiveTransactions,
        language: ReportLanguage = ReportLanguage.ENGLISH,
        currency: CurrencyOption = CurrencyOption.PKR
    ): FinancialHealthScoreResult {
        val labels = ReportStrings.forLanguage(language)
        val allCashflowTxs = allActiveTransactions.filter {
            it.type == TransactionType.INCOME || it.type == TransactionType.EXPENSE
        }
        val periodCashflowTxs = periodTransactions.filter {
            it.type == TransactionType.INCOME || it.type == TransactionType.EXPENSE
        }
        val hasIncome = periodCashflowTxs.any { it.type == TransactionType.INCOME } || periodIncomeRupees > 0L
        val hasExpenses = periodCashflowTxs.any { it.type == TransactionType.EXPENSE } || periodExpenseRupees > 0L
        val hasBudgets = allBudgets.isNotEmpty() || budgetSnapshots.isNotEmpty()
        val hasSavings = savingsOverview.totalSavingsRupees > 0L ||
            savingsGoals.isNotEmpty() ||
            savingsActivities.isNotEmpty()

        val missing = mutableListOf<String>()
        if (!hasIncome) missing.add(labels.missingDimensionIncome())
        if (!hasExpenses) missing.add(labels.missingDimensionExpenses())
        if (!hasBudgets) missing.add(labels.missingDimensionBudgets())
        if (!hasSavings) missing.add(labels.missingDimensionSavings())
        if (allCashflowTxs.size in 1..2) missing.add(labels.missingDimensionTrendCount())

        val availableDimensionCount = listOf(hasIncome, hasExpenses, hasBudgets, hasSavings).count { it }
        val availabilityPct = (availableDimensionCount * 25).coerceIn(0, 100)

        val disclaimer = labels.notCreditScoreDisclaimer
        val methodology = labels.healthMethodologySteps()

        if (!hasIncome && !hasExpenses && !hasBudgets && !hasSavings) {
            return FinancialHealthScoreResult(
                score = null,
                availability = HealthScoreAvailability.INSUFFICIENT_DATA,
                dataAvailabilityPercent = 0,
                missingDimensions = missing,
                pillarScores = emptyList(),
                methodologySteps = methodology,
                strengths = emptyList(),
                attentionAreas = listOf(labels.healthAttentionNoRecords()),
                suggestions = labels.healthSuggestionStartRecording(),
                disclaimer = disclaimer
            )
        }

        if (!hasIncome && !hasExpenses) {
            return FinancialHealthScoreResult(
                score = null,
                availability = HealthScoreAvailability.INSUFFICIENT_DATA,
                dataAvailabilityPercent = availabilityPct,
                missingDimensions = missing,
                pillarScores = emptyList(),
                methodologySteps = methodology,
                strengths = emptyList(),
                attentionAreas = listOf(labels.healthAttentionNoCashflow()),
                suggestions = listOf(labels.healthSuggestionAddPrimary()),
                disclaimer = disclaimer
            )
        }

        // Pillar 1: Savings Performance (0..25)
        val savingsPillar = evaluateSavingsPillar(
            periodIncomeRupees = periodIncomeRupees,
            periodExpenseRupees = periodExpenseRupees,
            savingsOverview = savingsOverview,
            hasIncome = hasIncome,
            hasSavings = hasSavings,
            labels = labels,
            currency = currency
        )

        // Pillar 2: Spending Control (0..25)
        val periodExpenseTxs = periodCashflowTxs.filter { it.type == TransactionType.EXPENSE }
        val spendingPillar = evaluateSpendingControlPillar(
            periodIncomeRupees = periodIncomeRupees,
            periodExpenseRupees = periodExpenseRupees,
            hasIncome = hasIncome,
            hasExpenses = hasExpenses,
            expenseTxs = periodExpenseTxs,
            labels = labels
        )

        // Pillar 3: Budget Management (0..25)
        val budgetPillar = evaluateBudgetManagementPillar(
            budgetSnapshots = budgetSnapshots,
            hasBudgets = hasBudgets,
            labels = labels
        )

        // Pillar 4: Income & Expense Balance (0..25)
        val balancePillar = evaluateIncomeExpenseBalancePillar(
            periodIncomeRupees = periodIncomeRupees,
            periodExpenseRupees = periodExpenseRupees,
            hasIncome = hasIncome,
            hasExpenses = hasExpenses,
            labels = labels,
            currency = currency
        )

        val pillars = listOf(savingsPillar, spendingPillar, budgetPillar, balancePillar)
        val evidencedPillars = pillars.filter { it.hasSufficientEvidence }

        val availability = when {
            evidencedPillars.isEmpty() -> HealthScoreAvailability.INSUFFICIENT_DATA
            hasIncome && hasExpenses && (hasBudgets || hasSavings) && allCashflowTxs.size >= 3 ->
                HealthScoreAvailability.FULL
            else -> HealthScoreAvailability.PROVISIONAL
        }

        val finalScore = if (availability == HealthScoreAvailability.INSUFFICIENT_DATA) {
            null
        } else {
            // Normalize strictly across evidenced pillars when provisional so missing modules don't artificially inflate or tank the score.
            val rawEarned = evidencedPillars.sumOf { it.score }
            val rawMax = evidencedPillars.sumOf { it.maxScore }.coerceAtLeast(1)
            ((rawEarned.toDouble() / rawMax.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        }

        val strengths = mutableListOf<String>()
        val attention = mutableListOf<String>()
        val suggestions = mutableListOf<String>()

        if (hasIncome && hasExpenses) {
            val surplus = periodIncomeRupees - periodExpenseRupees
            if (surplus > 0L && periodIncomeRupees > 0L) {
                val rate = ((surplus.toDouble() / periodIncomeRupees.toDouble()) * 100.0).roundToInt()
                strengths.add(
                    labels.healthStrengthSurplus(
                        ReportStrings.formatRupees(surplus, currency, language),
                        rate
                    )
                )
            } else if (periodIncomeRupees > 0L) {
                attention.add(
                    labels.healthAttentionOverspend(
                        ReportStrings.formatRupees(abs(surplus), currency, language)
                    )
                )
                suggestions.add(labels.healthSuggestionTrimSpending())
            }
        }

        if (hasSavings && savingsOverview.totalSavingsRupees > 0L) {
            strengths.add(
                labels.healthStrengthSavingsReserve(
                    ReportStrings.formatRupees(savingsOverview.totalSavingsRupees, currency, language)
                )
            )
            if (savingsOverview.overallTargetRupees > 0L && savingsOverview.overallProgressPercent < 50) {
                suggestions.add(labels.healthSuggestionAutoSavings())
            }
        } else {
            attention.add(labels.healthAttentionNoSavings())
            suggestions.add(labels.healthSuggestionCreateGoal())
        }

        val activeBudgets = budgetSnapshots.filter { it.budget.status == BudgetStatus.ACTIVE }
        if (activeBudgets.isNotEmpty()) {
            val exceeded = activeBudgets.count { it.isExceeded }
            val approaching = activeBudgets.count { it.isApproachingLimit }
            if (exceeded == 0 && approaching == 0) {
                strengths.add(labels.healthStrengthBudgetsHealthy(activeBudgets.size))
            } else {
                if (exceeded > 0) {
                    attention.add(labels.healthAttentionExceededBudgets(exceeded))
                    suggestions.add(labels.healthSuggestionAdjustBudgets())
                }
                if (approaching > 0) {
                    attention.add(labels.healthAttentionApproachingBudgets(approaching))
                }
            }
        } else {
            attention.add(labels.healthAttentionNoBudgets())
            suggestions.add(labels.healthSuggestionCreateBudget())
        }

        if (missing.isNotEmpty()) {
            suggestions.add(labels.healthProvisionalMissingSuggestion(missing.joinToString(", ")))
        }

        return FinancialHealthScoreResult(
            score = finalScore,
            availability = availability,
            dataAvailabilityPercent = availabilityPct,
            missingDimensions = missing,
            pillarScores = pillars,
            methodologySteps = methodology,
            strengths = strengths.distinct(),
            attentionAreas = attention.distinct(),
            suggestions = suggestions.distinct(),
            disclaimer = disclaimer
        )
    }

    private fun evaluateSavingsPillar(
        periodIncomeRupees: Long,
        periodExpenseRupees: Long,
        savingsOverview: SavingsOverviewSummary,
        hasIncome: Boolean,
        hasSavings: Boolean,
        labels: ReportLocalizedLabels,
        currency: CurrencyOption
    ): HealthPillarScore {
        val title = labels.healthPillarTitle("savings")
        if (!hasSavings && !hasIncome) {
            return HealthPillarScore("savings", title, 0, 25, false, labels.pillarSavingsNoData())
        }
        var pts = 0
        if (hasIncome && periodIncomeRupees > 0L) {
            val retention = ((periodIncomeRupees - periodExpenseRupees).toDouble() / periodIncomeRupees.toDouble())
            pts += when {
                retention >= 0.25 -> 15
                retention >= 0.15 -> 12
                retention >= 0.05 -> 8
                retention >= 0.0 -> 4
                else -> 0
            }
        } else if (hasSavings) {
            pts += 8
        }
        if (savingsOverview.totalSavingsRupees > 0L) {
            pts += 6
            if (savingsOverview.overallTargetRupees > 0L && savingsOverview.overallProgressPercent >= 50) {
                pts += 4
            } else if (savingsOverview.totalSavingsRupees >= periodExpenseRupees && periodExpenseRupees > 0L) {
                pts += 4
            }
        }
        val clamped = pts.coerceIn(0, 25)
        return HealthPillarScore(
            key = "savings",
            title = title,
            score = clamped,
            maxScore = 25,
            hasSufficientEvidence = hasSavings || (hasIncome && periodIncomeRupees > 0L),
            summary = if (savingsOverview.totalSavingsRupees > 0L) {
                labels.pillarSavingsReserveSummary(
                    ReportStrings.formatRupees(savingsOverview.totalSavingsRupees, currency, labels.language)
                )
            } else {
                labels.pillarSavingsRetentionSummary()
            }
        )
    }

    private fun evaluateSpendingControlPillar(
        periodIncomeRupees: Long,
        periodExpenseRupees: Long,
        hasIncome: Boolean,
        hasExpenses: Boolean,
        expenseTxs: List<TransactionEntity>,
        labels: ReportLocalizedLabels
    ): HealthPillarScore {
        val title = labels.healthPillarTitle("spending")
        if (!hasExpenses || expenseTxs.isEmpty()) {
            return HealthPillarScore("spending", title, 0, 25, false, labels.pillarSpendingNoData())
        }
        val ratio = if (hasIncome && periodIncomeRupees > 0L) {
            periodExpenseRupees.toDouble() / periodIncomeRupees.toDouble()
        } else {
            null
        }
        var pts = when {
            ratio == null -> 14
            ratio <= 0.50 -> 20
            ratio <= 0.70 -> 17
            ratio <= 0.85 -> 13
            ratio <= 1.00 -> 8
            else -> 3
        }
        val distinctCategories = expenseTxs.map { it.categoryName }.distinct().size
        if (distinctCategories >= 2) pts += 3
        if (expenseTxs.size >= 3) pts += 2
        val clamped = pts.coerceIn(0, 25)
        return HealthPillarScore(
            key = "spending",
            title = title,
            score = clamped,
            maxScore = 25,
            hasSufficientEvidence = true,
            summary = if (ratio != null) {
                labels.pillarSpendingRatioSummary((ratio * 100).roundToInt())
            } else {
                labels.pillarSpendingCountSummary(expenseTxs.size)
            }
        )
    }

    private fun evaluateBudgetManagementPillar(
        budgetSnapshots: List<BudgetProgressSnapshot>,
        hasBudgets: Boolean,
        labels: ReportLocalizedLabels
    ): HealthPillarScore {
        val title = labels.healthPillarTitle("budgets")
        val active = budgetSnapshots.filter { it.budget.status == BudgetStatus.ACTIVE }
        if (!hasBudgets || active.isEmpty()) {
            return HealthPillarScore("budgets", title, 0, 25, false, labels.pillarBudgetsNoData())
        }
        val exceeded = active.count { it.isExceeded }
        val approaching = active.count { it.isApproachingLimit }
        val healthy = (active.size - exceeded - approaching).coerceAtLeast(0)
        val complianceRatio = (healthy.toDouble() + approaching * 0.5) / active.size.toDouble()
        val pts = (complianceRatio * 25.0).roundToInt().coerceIn(0, 25)
        return HealthPillarScore(
            key = "budgets",
            title = title,
            score = pts,
            maxScore = 25,
            hasSufficientEvidence = true,
            summary = labels.pillarBudgetsSummary(healthy, active.size)
        )
    }

    private fun evaluateIncomeExpenseBalancePillar(
        periodIncomeRupees: Long,
        periodExpenseRupees: Long,
        hasIncome: Boolean,
        hasExpenses: Boolean,
        labels: ReportLocalizedLabels,
        currency: CurrencyOption
    ): HealthPillarScore {
        val title = labels.healthPillarTitle("balance")
        if (!hasIncome || !hasExpenses) {
            return HealthPillarScore(
                key = "balance",
                title = title,
                score = 0,
                maxScore = 25,
                hasSufficientEvidence = false,
                summary = if (!hasIncome) labels.pillarBalanceMissingIncome() else labels.pillarBalanceMissingExpenses()
            )
        }
        val surplus = periodIncomeRupees - periodExpenseRupees
        val pts = if (periodIncomeRupees <= 0L) {
            0
        } else {
            val margin = surplus.toDouble() / periodIncomeRupees.toDouble()
            when {
                margin >= 0.30 -> 25
                margin >= 0.20 -> 21
                margin >= 0.10 -> 17
                margin >= 0.0 -> 12
                margin >= -0.15 -> 6
                else -> 2
            }
        }
        return HealthPillarScore(
            key = "balance",
            title = title,
            score = pts,
            maxScore = 25,
            hasSufficientEvidence = true,
            summary = labels.pillarBalanceSummary(
                ReportStrings.formatRupees(surplus, currency, labels.language)
            )
        )
    }

    private fun computeSavingsNetInRange(
        activities: List<SavingsActivityEntity>,
        startMillis: Long,
        endMillis: Long
    ): Long {
        val list = activities.filter { it.activityDateMillis in startMillis..endMillis }
        val added = list.filter {
            it.activityType == SavingsActivityType.MANUAL_CONTRIBUTION ||
                it.activityType == SavingsActivityType.AUTO_ALLOCATION
        }.sumOf { it.amountRupees }
        val withdrawn = list.filter { it.activityType == SavingsActivityType.WITHDRAWAL }.sumOf { it.amountRupees }
        val reversed = list.filter { it.activityType == SavingsActivityType.ALLOCATION_REVERSAL }.sumOf { it.amountRupees }
        return added - withdrawn - reversed
    }

    private fun buildDailyTrend(
        txs: List<TransactionEntity>,
        window: ReportDateWindow
    ): List<TrendBucketPoint> {
        val spanDays = countCalendarDaysInclusive(window.startMillis, window.endMillis).coerceIn(1, 31)
        val endCal = Calendar.getInstance().apply {
            timeInMillis = DateTimeFormatter.startOfDayLocal(window.endMillis)
        }
        val points = mutableListOf<TrendBucketPoint>()
        for (offset in (spanDays - 1) downTo 0) {
            val cal = (endCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val start = DateTimeFormatter.startOfDayLocal(cal.timeInMillis)
            val end = DateTimeFormatter.endOfDayLocal(cal.timeInMillis)
            if (start < window.startMillis) continue
            val sum = txs.filter { it.transactionDateMillis in start..end }.sumOf { it.amountRupees }
            points.add(
                TrendBucketPoint(
                    key = keyDateFormat().format(Date(start)),
                    label = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(start)),
                    startMillis = start,
                    endMillis = end,
                    primaryValueRupees = sum
                )
            )
        }
        return points
    }

    private fun buildWeeklyTrend(
        txs: List<TransactionEntity>,
        window: ReportDateWindow
    ): List<TrendBucketPoint> {
        val anchorEnd = DateTimeFormatter.startOfDayLocal(window.endMillis)
        val anchorCal = Calendar.getInstance().apply { timeInMillis = anchorEnd }
        val points = mutableListOf<TrendBucketPoint>()
        for (w in 3 downTo 0) {
            val endCal = (anchorCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -(w * 7)) }
            val startCal = (endCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -6) }
            val start = DateTimeFormatter.startOfDayLocal(startCal.timeInMillis)
            val end = DateTimeFormatter.endOfDayLocal(endCal.timeInMillis)
            val sum = txs.filter { it.transactionDateMillis in start..end }.sumOf { it.amountRupees }
            points.add(
                TrendBucketPoint(
                    key = "W-${keyDateFormat().format(Date(start))}",
                    label = shortDayFormat().format(Date(start)),
                    startMillis = start,
                    endMillis = end,
                    primaryValueRupees = sum
                )
            )
        }
        return points
    }

    private fun buildMonthlyTrendSingleSeries(
        txs: List<TransactionEntity>,
        window: ReportDateWindow,
        financialYearStartMonth: Int
    ): List<TrendBucketPoint> {
        val buckets = buildLastSixMonthBuckets(window.endMillis, financialYearStartMonth)
        return buckets.map { (key, label, start, end) ->
            val sum = txs.filter { it.transactionDateMillis in start..end }.sumOf { it.amountRupees }
            TrendBucketPoint(
                key = key,
                label = label,
                startMillis = start,
                endMillis = end,
                primaryValueRupees = sum
            )
        }
    }

    private fun buildCashflowMonthlyTrend(
        transactions: List<TransactionEntity>,
        window: ReportDateWindow,
        financialYearStartMonth: Int
    ): List<TrendBucketPoint> {
        val buckets = buildLastSixMonthBuckets(window.endMillis, financialYearStartMonth)
        return buckets.map { (key, label, start, end) ->
            val mTxs = transactions.filter { it.transactionDateMillis in start..end }
            val income = mTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountRupees }
            val expense = mTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountRupees }
            TrendBucketPoint(
                key = key,
                label = label,
                startMillis = start,
                endMillis = end,
                primaryValueRupees = income,
                secondaryValueRupees = expense,
                netValueRupees = income - expense
            )
        }
    }

    private fun buildMonthlySavingsSeries(
        activities: List<SavingsActivityEntity>,
        anchorEndMillis: Long,
        financialYearStartMonth: Int
    ): List<TrendBucketPoint> {
        val buckets = buildLastSixMonthBuckets(anchorEndMillis, financialYearStartMonth)
        return buckets.map { (key, label, start, end) ->
            val mActs = activities.filter { it.activityDateMillis in start..end }
            val added = mActs.filter {
                it.activityType == SavingsActivityType.MANUAL_CONTRIBUTION ||
                    it.activityType == SavingsActivityType.AUTO_ALLOCATION
            }.sumOf { it.amountRupees }
            val out = mActs.filter {
                it.activityType == SavingsActivityType.WITHDRAWAL ||
                    it.activityType == SavingsActivityType.ALLOCATION_REVERSAL
            }.sumOf { it.amountRupees }
            TrendBucketPoint(
                key = key,
                label = label,
                startMillis = start,
                endMillis = end,
                primaryValueRupees = added,
                secondaryValueRupees = out,
                netValueRupees = added - out
            )
        }
    }

    private data class BucketWindow(
        val key: String,
        val label: String,
        val startMillis: Long,
        val endMillis: Long
    )

    private fun buildLastSixMonthBuckets(
        anchorEndMillis: Long,
        @Suppress("UNUSED_PARAMETER") financialYearStartMonth: Int
    ): List<BucketWindow> {
        val anchorCal = Calendar.getInstance().apply {
            timeInMillis = DateTimeFormatter.startOfDayLocal(anchorEndMillis)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val shortMonthFmt = SimpleDateFormat("MMM", Locale.getDefault())
        return (5 downTo 0).map { offset ->
            val c = (anchorCal.clone() as Calendar).apply { add(Calendar.MONTH, -offset) }
            val start = DateTimeFormatter.startOfDayLocal(c.timeInMillis)
            val endCal = (c.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            }
            val end = DateTimeFormatter.endOfDayLocal(endCal.timeInMillis)
            BucketWindow(
                key = keyMonthFormat().format(Date(start)),
                label = shortMonthFmt.format(Date(start)),
                startMillis = start,
                endMillis = end
            )
        }
    }

    private fun enumerate12MonthsOfYear(yearStartMillis: Long): List<BucketWindow> {
        val startCal = Calendar.getInstance().apply {
            timeInMillis = DateTimeFormatter.startOfDayLocal(yearStartMillis)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val shortMonthFmt = SimpleDateFormat("MMM yy", Locale.getDefault())
        return (0..11).map { idx ->
            val c = (startCal.clone() as Calendar).apply { add(Calendar.MONTH, idx) }
            val start = DateTimeFormatter.startOfDayLocal(c.timeInMillis)
            val endCal = (c.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            }
            val end = DateTimeFormatter.endOfDayLocal(endCal.timeInMillis)
            BucketWindow(
                key = keyMonthFormat().format(Date(start)),
                label = shortMonthFmt.format(Date(start)),
                startMillis = start,
                endMillis = end
            )
        }
    }

    private fun enumerateDailyOrMonthlyBuckets(
        window: ReportDateWindow,
        maxPoints: Int
    ): List<BucketWindow> {
        val dayMs = 24L * 60L * 60L * 1000L
        val spanDays = countCalendarDaysInclusive(window.startMillis, window.endMillis)
        return if (spanDays <= 10) {
            val endCal = Calendar.getInstance().apply { timeInMillis = DateTimeFormatter.startOfDayLocal(window.endMillis) }
            val count = min(spanDays, maxPoints)
            (count - 1 downTo 0).map { offset ->
                val c = (endCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
                val start = DateTimeFormatter.startOfDayLocal(c.timeInMillis)
                val end = DateTimeFormatter.endOfDayLocal(c.timeInMillis)
                BucketWindow(
                    key = keyDateFormat().format(Date(start)),
                    label = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(start)),
                    startMillis = start,
                    endMillis = end
                )
            }
        } else {
            val stepMs = max(dayMs, (window.endMillis - window.startMillis + 1L) / maxPoints)
            (0 until maxPoints).map { idx ->
                val rawStart = window.startMillis + idx * stepMs
                val rawEnd = if (idx == maxPoints - 1) window.endMillis else min(window.endMillis, rawStart + stepMs - 1L)
                val start = DateTimeFormatter.startOfDayLocal(rawStart)
                val end = DateTimeFormatter.endOfDayLocal(rawEnd)
                BucketWindow(
                    key = "P$idx",
                    label = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(end)),
                    startMillis = start,
                    endMillis = end
                )
            }
        }
    }

    private fun List<TransactionEntity>.toWithWallet(
        walletMap: Map<Long, WalletEntity>
    ): List<TransactionWithWallet> =
        sortedWith(
            compareByDescending<TransactionEntity> { it.transactionDateMillis }
                .thenByDescending { it.createdAtMillis }
        ).mapNotNull { tx ->
            val wallet = walletMap[tx.walletId] ?: return@mapNotNull null
            TransactionWithWallet(
                transaction = tx,
                walletName = wallet.name,
                walletIcon = wallet.icon,
                walletColor = wallet.color
            )
        }
}
