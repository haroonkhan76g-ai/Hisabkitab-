package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.BudgetAlertThreshold
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetOverlapMode
import com.hisabkitab.app.models.BudgetPeriodEntity
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetRolloverMode
import com.hisabkitab.app.models.BudgetSettingsEntity
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

data class BudgetPeriodWindow(
    val periodKey: String,
    val periodLabel: String,
    val startMillis: Long,
    val endMillis: Long
)

data class BudgetProgressSnapshot(
    val budget: BudgetEntity,
    val periodWindow: BudgetPeriodWindow,
    val baseBudgetRupees: Long,
    val carriedForwardRupees: Long,
    val effectiveLimitRupees: Long,
    val spentRupees: Long,
    val remainingRupees: Long,
    val overspentRupees: Long,
    val percentageUsed: Int,
    val isExceeded: Boolean,
    val isApproachingLimit: Boolean,
    val matchingTransactions: List<TransactionEntity>,
    val overlappingTransactions: Set<Long> = emptySet()
)

data class CategorySpendingBreakdown(
    val categoryId: Long?,
    val categoryName: String,
    val spentRupees: Long,
    val transactionCount: Int,
    val sharePercentage: Int
)

data class CombinedBudgetDashboardSummary(
    val totalBudgetRupees: Long,
    val totalSpentRupees: Long,
    val remainingBudgetRupees: Long,
    val overallOverspentRupees: Long,
    val overallPercentage: Int,
    val activeBudgetCount: Int,
    val exceededBudgetCount: Int,
    val approachingBudgetCount: Int
)

object BudgetCalculator {
    private const val ONE_DAY_MILLIS = 24L * 60L * 60L * 1000L
    private const val MAX_PERIOD_STEPS = 240
    const val EXCEEDED_THRESHOLD_PERCENT = 101

    private fun keyDateFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun keyMonthFormat() = SimpleDateFormat("yyyy-MM", Locale.US)
    private fun labelMonthYearFormat() = SimpleDateFormat("MMM yyyy", Locale.getDefault())
    private fun labelShortDayMonthFormat() = SimpleDateFormat("dd MMM", Locale.getDefault())

    fun parseIdCsv(csv: String): Set<Long> {
        if (csv.isBlank()) return emptySet()
        return csv.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .filter { it > 0L }
            .toSet()
    }

    fun toIdCsv(ids: Collection<Long>): String =
        ids.filter { it > 0L }
            .distinct()
            .sorted()
            .joinToString(",")

    fun computePeriodForReference(
        budget: BudgetEntity,
        referenceMillis: Long,
        financialYearStartMonth: Int = 1
    ): BudgetPeriodWindow {
        return when (budget.periodType) {
            BudgetPeriodType.DAILY -> buildDailyWindow(referenceMillis)
            BudgetPeriodType.WEEKLY -> buildWeeklyWindow(
                anchorMillis = budget.startDateMillis,
                referenceMillis = referenceMillis
            )
            BudgetPeriodType.MONTHLY -> buildMonthlyWindow(referenceMillis)
            BudgetPeriodType.YEARLY -> buildYearlyWindow(
                referenceMillis = referenceMillis,
                useFinancialYear = budget.useFinancialYearForYearly,
                financialYearStartMonth = financialYearStartMonth.coerceIn(1, 12)
            )
            BudgetPeriodType.CUSTOM_RANGE -> buildCustomRangeWindow(
                startDateMillis = budget.startDateMillis,
                endDateMillis = budget.endDateMillis ?: budget.startDateMillis
            )
        }
    }

    fun enumeratePeriodsUpTo(
        budget: BudgetEntity,
        targetReferenceMillis: Long,
        financialYearStartMonth: Int = 1
    ): List<BudgetPeriodWindow> {
        if (budget.periodType == BudgetPeriodType.CUSTOM_RANGE) {
            return listOf(computePeriodForReference(budget, budget.startDateMillis, financialYearStartMonth))
        }

        val startWindow = computePeriodForReference(
            budget = budget,
            referenceMillis = budget.startDateMillis,
            financialYearStartMonth = financialYearStartMonth
        )
        val targetWindow = computePeriodForReference(
            budget = budget,
            referenceMillis = targetReferenceMillis,
            financialYearStartMonth = financialYearStartMonth
        )
        if (targetWindow.startMillis <= startWindow.startMillis) {
            return listOf(startWindow)
        }

        val windows = mutableListOf(startWindow)
        var cursorWindow = startWindow
        var steps = 0
        while (cursorWindow.periodKey != targetWindow.periodKey &&
            cursorWindow.endMillis < targetWindow.startMillis &&
            steps < MAX_PERIOD_STEPS
        ) {
            val nextRef = DateTimeFormatter.startOfDayLocal(cursorWindow.endMillis + 2_000L)
            val nextWindow = computePeriodForReference(
                budget = budget,
                referenceMillis = nextRef,
                financialYearStartMonth = financialYearStartMonth
            )
            if (nextWindow.periodKey == cursorWindow.periodKey) break
            windows.add(nextWindow)
            cursorWindow = nextWindow
            steps++
        }
        return windows
    }

    fun computeRolloverDelta(
        rolloverMode: BudgetRolloverMode,
        effectiveBudgetRupees: Long,
        spentRupees: Long
    ): Long {
        return when (rolloverMode) {
            BudgetRolloverMode.RESET -> 0L
            BudgetRolloverMode.CARRY_FORWARD -> effectiveBudgetRupees - spentRupees
        }
    }

    fun isTransactionEligibleForBudget(
        transaction: TransactionEntity,
        budget: BudgetEntity,
        window: BudgetPeriodWindow
    ): Boolean {
        if (transaction.isDeleted) return false
        if (transaction.type != TransactionType.EXPENSE) return false
        if (transaction.transactionDateMillis < window.startMillis ||
            transaction.transactionDateMillis > window.endMillis
        ) {
            return false
        }

        val excludedWalletIds = parseIdCsv(budget.excludedWalletIdsCsv)
        if (transaction.walletId in excludedWalletIds) return false

        return when (budget.budgetType) {
            BudgetType.OVERALL -> true
            BudgetType.CATEGORY, BudgetType.CUSTOM -> {
                val categoryIds = parseIdCsv(budget.categoryIdsCsv)
                if (categoryIds.isEmpty()) {
                    budget.budgetType == BudgetType.CUSTOM
                } else {
                    transaction.categoryId != null && transaction.categoryId in categoryIds
                }
            }
        }
    }

    fun resolveCustomBudgetMatches(
        transactions: List<TransactionEntity>,
        customBudgets: List<BudgetEntity>,
        windowsByBudgetId: Map<Long, BudgetPeriodWindow>,
        assignments: Map<Long, Long>
    ): Map<Long, List<TransactionEntity>> {
        val result = customBudgets.associate { it.id to mutableListOf<TransactionEntity>() }
        if (customBudgets.isEmpty()) return emptyMap()

        val sortedCustomBudgets = customBudgets.sortedWith(
            compareBy<BudgetEntity> { it.priorityOrder }
                .thenBy { it.createdAtMillis }
                .thenBy { it.id }
        )

        for (tx in transactions) {
            if (tx.isDeleted || tx.type != TransactionType.EXPENSE) continue
            val matchingBudgets = sortedCustomBudgets.filter { budget ->
                val window = windowsByBudgetId[budget.id] ?: return@filter false
                isTransactionEligibleForBudget(tx, budget, window)
            }
            if (matchingBudgets.isEmpty()) continue

            if (matchingBudgets.size == 1) {
                val single = matchingBudgets.first()
                result[single.id]?.add(tx)
                continue
            }

            val explicitAssignedId = assignments[tx.id]
            val selectedWinnerId = matchingBudgets.firstOrNull { it.id == explicitAssignedId }?.id
                ?: matchingBudgets.first().id

            for (budget in matchingBudgets) {
                val include = when (budget.overlapMode) {
                    BudgetOverlapMode.COUNT_EVERY_MATCHING -> true
                    BudgetOverlapMode.COUNT_SINGLE_SELECTED -> budget.id == selectedWinnerId
                }
                if (include) {
                    result[budget.id]?.add(tx)
                }
            }
        }

        return result
    }

    fun resolveOverlappingTransactionIdsForCustomBudgets(
        transactions: List<TransactionEntity>,
        customBudgets: List<BudgetEntity>,
        windowsByBudgetId: Map<Long, BudgetPeriodWindow>
    ): Set<Long> {
        if (customBudgets.size < 2) return emptySet()
        val overlappingIds = mutableSetOf<Long>()
        for (tx in transactions) {
            if (tx.isDeleted || tx.type != TransactionType.EXPENSE) continue
            val matchCount = customBudgets.count { budget ->
                val window = windowsByBudgetId[budget.id] ?: return@count false
                isTransactionEligibleForBudget(tx, budget, window)
            }
            if (matchCount > 1) {
                overlappingIds.add(tx.id)
            }
        }
        return overlappingIds
    }

    fun computeBudgetProgress(
        budget: BudgetEntity,
        periodWindow: BudgetPeriodWindow,
        periodRecord: BudgetPeriodEntity?,
        carriedForwardRupees: Long,
        matchingTransactions: List<TransactionEntity>,
        settings: BudgetSettingsEntity,
        overlappingTransactionIds: Set<Long> = emptySet()
    ): BudgetProgressSnapshot {
        val baseBudget = periodRecord?.baseBudgetRupees ?: budget.amountRupees
        val carryForward = periodRecord?.carriedForwardRupees ?: carriedForwardRupees
        val rawEffectiveLimit = periodRecord?.effectiveBudgetRupees ?: (baseBudget + carryForward)
        val effectiveLimit = max(0L, rawEffectiveLimit)
        val spent = periodRecord?.closedSpentRupees ?: matchingTransactions.sumOf { it.amountRupees }
        val remaining = rawEffectiveLimit - spent
        val overspent = if (remaining < 0L) -remaining else 0L
        val percentageUsed = computeUsagePercentage(spentRupees = spent, effectiveLimitRupees = effectiveLimit)
        val isExceeded = if (effectiveLimit == 0L) spent > 0L else spent > effectiveLimit

        val approachingCutoff = BudgetAlertThreshold.parseCsv(settings.alertLevelsCsv)
            .filter { it.isEnabled && it.percentage in 1..99 }
            .maxOfOrNull { it.percentage }
            ?: 75
        val isApproaching = !isExceeded && effectiveLimit > 0L && percentageUsed >= approachingCutoff

        return BudgetProgressSnapshot(
            budget = budget,
            periodWindow = periodWindow,
            baseBudgetRupees = baseBudget,
            carriedForwardRupees = carryForward,
            effectiveLimitRupees = rawEffectiveLimit,
            spentRupees = spent,
            remainingRupees = remaining,
            overspentRupees = overspent,
            percentageUsed = percentageUsed,
            isExceeded = isExceeded,
            isApproachingLimit = isApproaching,
            matchingTransactions = matchingTransactions.sortedByDescending { it.transactionDateMillis },
            overlappingTransactions = matchingTransactionIdsIntersection(matchingTransactions, overlappingTransactionIds)
        )
    }

    private fun matchingTransactionIdsIntersection(
        matchingTransactions: List<TransactionEntity>,
        overlappingIds: Set<Long>
    ): Set<Long> {
        if (overlappingIds.isEmpty() || matchingTransactions.isEmpty()) return emptySet()
        return matchingTransactions.mapNotNullTo(mutableSetOf()) { tx ->
            if (tx.id in overlappingIds) tx.id else null
        }
    }

    fun computeUsagePercentage(spentRupees: Long, effectiveLimitRupees: Long): Int {
        if (spentRupees <= 0L) return 0
        if (effectiveLimitRupees <= 0L) return 100
        val pct = (spentRupees * 100L) / effectiveLimitRupees
        return pct.coerceIn(0L, 9_999L).toInt()
    }

    fun evaluateNewlyCrossedThresholds(
        spentRupees: Long,
        effectiveLimitRupees: Long,
        settings: BudgetSettingsEntity,
        alreadyTriggeredPercents: Set<Int>
    ): List<Int> {
        if (spentRupees <= 0L) return emptyList()
        val configuredLevels = BudgetAlertThreshold.parseCsv(settings.alertLevelsCsv)
            .filter { it.isEnabled }
            .map { it.percentage }
            .sorted()

        val crossed = mutableListOf<Int>()
        for (level in configuredLevels) {
            if (level in alreadyTriggeredPercents) continue
            val reached = if (effectiveLimitRupees <= 0L) {
                true
            } else {
                spentRupees * 100L >= effectiveLimitRupees * level.toLong()
            }
            if (reached) {
                crossed.add(level)
            }
        }

        if (settings.exceededAlertsEnabled && EXCEEDED_THRESHOLD_PERCENT !in alreadyTriggeredPercents) {
            val exceeded = if (effectiveLimitRupees <= 0L) {
                spentRupees > 0L
            } else {
                spentRupees > effectiveLimitRupees
            }
            if (exceeded) {
                crossed.add(EXCEEDED_THRESHOLD_PERCENT)
            }
        }

        return crossed
    }

    fun computeCombinedDashboardSummary(
        activeSnapshots: List<BudgetProgressSnapshot>,
        allTransactions: List<TransactionEntity>
    ): CombinedBudgetDashboardSummary {
        if (activeSnapshots.isEmpty()) {
            return CombinedBudgetDashboardSummary(
                totalBudgetRupees = 0L,
                totalSpentRupees = 0L,
                remainingBudgetRupees = 0L,
                overallOverspentRupees = 0L,
                overallPercentage = 0,
                activeBudgetCount = 0,
                exceededBudgetCount = 0,
                approachingBudgetCount = 0
            )
        }

        // If an active Overall Budget exists, it defines the combined spending cap;
        // otherwise combine Category + Custom budgets without double-counting shared transactions.
        val overallBudget = activeSnapshots.firstOrNull { it.budget.budgetType == BudgetType.OVERALL }
        val totalBudgetRupees: Long
        val distinctEligibleTxIds = mutableSetOf<Long>()

        if (overallBudget != null) {
            totalBudgetRupees = overallBudget.effectiveLimitRupees
            overallBudget.matchingTransactions.forEach { distinctEligibleTxIds.add(it.id) }
        } else {
            totalBudgetRupees = activeSnapshots.sumOf { it.effectiveLimitRupees }
            activeSnapshots.forEach { snapshot ->
                snapshot.matchingTransactions.forEach { tx ->
                    distinctEligibleTxIds.add(tx.id)
                }
            }
        }

        val txById = allTransactions.associateBy { it.id }
        val totalSpentRupees = distinctEligibleTxIds.sumOf { id -> txById[id]?.amountRupees ?: 0L }
        val remainingBudget = totalBudgetRupees - totalSpentRupees
        val overspent = if (remainingBudget < 0L) -remainingBudget else 0L
        val overallPct = computeUsagePercentage(totalSpentRupees, max(0L, totalBudgetRupees))

        return CombinedBudgetDashboardSummary(
            totalBudgetRupees = totalBudgetRupees,
            totalSpentRupees = totalSpentRupees,
            remainingBudgetRupees = remainingBudget,
            overallOverspentRupees = overspent,
            overallPercentage = overallPct,
            activeBudgetCount = activeSnapshots.size,
            exceededBudgetCount = activeSnapshots.count { it.isExceeded },
            approachingBudgetCount = activeSnapshots.count { it.isApproachingLimit }
        )
    }

    fun computeCategoryBreakdown(
        transactions: List<TransactionEntity>
    ): List<CategorySpendingBreakdown> {
        val activeExpenses = transactions.filter { !it.isDeleted && it.type == TransactionType.EXPENSE }
        if (activeExpenses.isEmpty()) return emptyList()

        // Deduplicate by tx.id to guard against duplicate references
        val uniqueExpenses = activeExpenses.distinctBy { it.id }
        val totalSpent = uniqueExpenses.sumOf { it.amountRupees }
        return uniqueExpenses
            .groupBy { it.categoryId to it.categoryName }
            .map { (key, list) ->
                val catSpent = list.sumOf { it.amountRupees }
                CategorySpendingBreakdown(
                    categoryId = key.first,
                    categoryName = key.second,
                    spentRupees = catSpent,
                    transactionCount = list.size,
                    sharePercentage = computeUsagePercentage(catSpent, totalSpent)
                )
            }
            .sortedByDescending { it.spentRupees }
    }

    private fun buildDailyWindow(referenceMillis: Long): BudgetPeriodWindow {
        val start = DateTimeFormatter.startOfDayLocal(referenceMillis)
        val end = DateTimeFormatter.endOfDayLocal(referenceMillis)
        val key = "DAILY:${keyDateFormat().format(Date(start))}"
        val label = DateTimeFormatter.formatDate(start)
        return BudgetPeriodWindow(
            periodKey = key,
            periodLabel = label,
            startMillis = start,
            endMillis = end
        )
    }

    private fun buildWeeklyWindow(anchorMillis: Long, referenceMillis: Long): BudgetPeriodWindow {
        val anchorStart = DateTimeFormatter.startOfDayLocal(anchorMillis)
        val refStart = DateTimeFormatter.startOfDayLocal(referenceMillis)

        // Step in calendar days (DST-safe via Calendar.add)
        val anchorCal = Calendar.getInstance().apply { timeInMillis = anchorStart }
        val refCal = Calendar.getInstance().apply { timeInMillis = refStart }

        val approxDaysDiff = ((refStart - anchorStart) / ONE_DAY_MILLIS).toInt()
        var weekIndex = if (approxDaysDiff >= 0) approxDaysDiff / 7 else ((approxDaysDiff - 6) / 7)

        fun weekStartForIndex(idx: Int): Long {
            val c = (anchorCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, idx * 7)
            }
            return DateTimeFormatter.startOfDayLocal(c.timeInMillis)
        }

        var candidateStart = weekStartForIndex(weekIndex)
        var candidateEnd = weekEndForStart(candidateStart)
        while (refCal.timeInMillis < candidateStart) {
            weekIndex--
            candidateStart = weekStartForIndex(weekIndex)
            candidateEnd = weekEndForStart(candidateStart)
        }
        while (refCal.timeInMillis > candidateEnd) {
            weekIndex++
            candidateStart = weekStartForIndex(weekIndex)
            candidateEnd = weekEndForStart(candidateStart)
        }

        val key = "WEEKLY:${keyDateFormat().format(Date(candidateStart))}"
        val label = "${labelShortDayMonthFormat().format(Date(candidateStart))} - ${labelShortDayMonthFormat().format(Date(candidateEnd))}"
        return BudgetPeriodWindow(
            periodKey = key,
            periodLabel = label,
            startMillis = candidateStart,
            endMillis = candidateEnd
        )
    }

    private fun weekEndForStart(weekStartMillis: Long): Long {
        val endCal = Calendar.getInstance().apply {
            timeInMillis = weekStartMillis
            add(Calendar.DAY_OF_YEAR, 6)
        }
        return DateTimeFormatter.endOfDayLocal(endCal.timeInMillis)
    }

    private fun buildMonthlyWindow(referenceMillis: Long): BudgetPeriodWindow {
        val startCal = Calendar.getInstance().apply {
            timeInMillis = DateTimeFormatter.startOfDayLocal(referenceMillis)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val start = DateTimeFormatter.startOfDayLocal(startCal.timeInMillis)
        val endCal = (startCal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        }
        val end = DateTimeFormatter.endOfDayLocal(endCal.timeInMillis)
        val key = "MONTHLY:${keyMonthFormat().format(Date(start))}"
        val label = labelMonthYearFormat().format(Date(start))
        return BudgetPeriodWindow(
            periodKey = key,
            periodLabel = label,
            startMillis = start,
            endMillis = end
        )
    }

    private fun buildYearlyWindow(
        referenceMillis: Long,
        useFinancialYear: Boolean,
        financialYearStartMonth: Int
    ): BudgetPeriodWindow {
        val refCal = Calendar.getInstance().apply {
            timeInMillis = DateTimeFormatter.startOfDayLocal(referenceMillis)
        }
        val effectiveStartMonthOneBased = if (useFinancialYear) financialYearStartMonth.coerceIn(1, 12) else 1
        val startMonthZeroBased = effectiveStartMonthOneBased - 1
        val refYear = refCal.get(Calendar.YEAR)
        val refMonthZeroBased = refCal.get(Calendar.MONTH)

        val fyStartYear = if (refMonthZeroBased >= startMonthZeroBased) refYear else refYear - 1
        val startCal = Calendar.getInstance().apply {
            clear()
            set(fyStartYear, startMonthZeroBased, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.YEAR, 1)
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val start = DateTimeFormatter.startOfDayLocal(startCal.timeInMillis)
        val end = DateTimeFormatter.endOfDayLocal(endCal.timeInMillis)

        return if (startMonthZeroBased == Calendar.JANUARY) {
            BudgetPeriodWindow(
                periodKey = "YEARLY:$fyStartYear",
                periodLabel = "Year $fyStartYear",
                startMillis = start,
                endMillis = end
            )
        } else {
            val endYear = endCal.get(Calendar.YEAR)
            BudgetPeriodWindow(
                periodKey = "FY:$fyStartYear-$endYear-M$effectiveStartMonthOneBased",
                periodLabel = "FY ${labelMonthYearFormat().format(Date(start))} - ${labelMonthYearFormat().format(Date(end))}",
                startMillis = start,
                endMillis = end
            )
        }
    }

    private fun buildCustomRangeWindow(
        startDateMillis: Long,
        endDateMillis: Long
    ): BudgetPeriodWindow {
        val normalizedStart = DateTimeFormatter.startOfDayLocal(minOf(startDateMillis, endDateMillis))
        val normalizedEnd = DateTimeFormatter.endOfDayLocal(maxOf(startDateMillis, endDateMillis))
        val key = "CUSTOM:${keyDateFormat().format(Date(normalizedStart))}_${keyDateFormat().format(Date(normalizedEnd))}"
        val label = "${DateTimeFormatter.formatDate(normalizedStart)} - ${DateTimeFormatter.formatDate(normalizedEnd)}"
        return BudgetPeriodWindow(
            periodKey = key,
            periodLabel = label,
            startMillis = normalizedStart,
            endMillis = normalizedEnd
        )
    }
}
