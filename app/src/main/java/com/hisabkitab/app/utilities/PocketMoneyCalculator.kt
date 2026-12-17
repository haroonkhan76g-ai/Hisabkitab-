package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.PocketMoneyAccountEntity
import com.hisabkitab.app.models.PocketMoneyActivityEntity
import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.models.PocketMoneyCalculationMethod
import com.hisabkitab.app.models.PocketMoneySettingsEntity
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import kotlin.math.min

data class PocketMoneyDashboardSummary(
    val totalPocketMoneyRupees: Long = 0L,
    val mainBalanceRupees: Long = 0L,
    val totalAllocatedToSubWalletsRupees: Long = 0L,
    val totalSpentRupees: Long = 0L,
    val totalReturnedToAvailableRupees: Long = 0L,
    val monthlyAllocatedRupees: Long = 0L,
    val monthlySpentRupees: Long = 0L,
    val monthlyReturnedRupees: Long = 0L,
    val monthlyTransferredToSubWalletsRupees: Long = 0L
)

data class PocketMoneySubWalletSpendingSummary(
    val id: Long,
    val name: String,
    val isMain: Boolean,
    val isActive: Boolean,
    val defaultKey: String?,
    val allocatedRupees: Long,
    val spentRupees: Long,
    val remainingRupees: Long,
    val spendingSharePercent: Int
)

object PocketMoneyCalculator {

    fun computeMainBalanceRupees(account: PocketMoneyAccountEntity?): Long =
        (account?.mainBalanceRupees ?: 0L).coerceAtLeast(0L)

    fun computeSubWalletsTotalRupees(subWallets: List<PocketMoneySubWalletEntity>): Long =
        subWallets.sumOf { it.balanceRupees.coerceAtLeast(0L) }

    fun computeTotalPocketMoneyBalanceRupees(
        account: PocketMoneyAccountEntity?,
        subWallets: List<PocketMoneySubWalletEntity>
    ): Long = computeMainBalanceRupees(account) + computeSubWalletsTotalRupees(subWallets)

    fun computeDashboardSummary(
        account: PocketMoneyAccountEntity?,
        subWallets: List<PocketMoneySubWalletEntity>,
        activities: List<PocketMoneyActivityEntity>,
        referenceMillis: Long = System.currentTimeMillis()
    ): PocketMoneyDashboardSummary {
        val mainBalance = computeMainBalanceRupees(account)
        val subTotal = computeSubWalletsTotalRupees(subWallets)
        val totalPm = mainBalance + subTotal

        val totalSpent = activities
            .filter { it.activityType == PocketMoneyActivityType.SPENDING }
            .sumOf { it.amountRupees }

        val totalReturnedToAvailable = activities
            .filter {
                it.activityType == PocketMoneyActivityType.RETURN_MAIN_TO_AVAILABLE ||
                    it.activityType == PocketMoneyActivityType.RETURN_SUB_TO_AVAILABLE
            }
            .sumOf { it.amountRupees }

        val monthStart = DateTimeFormatter.startOfThisMonthLocal(referenceMillis)
        val monthEnd = DateTimeFormatter.endOfDayLocal(
            java.util.Calendar.getInstance().apply {
                timeInMillis = monthStart
                set(java.util.Calendar.DAY_OF_MONTH, getActualMaximum(java.util.Calendar.DAY_OF_MONTH))
            }.timeInMillis
        )
        val monthActivities = activities.filter { it.activityDateMillis in monthStart..monthEnd }

        val monthlyGrossAllocated = monthActivities
            .filter {
                it.activityType == PocketMoneyActivityType.ALLOCATION ||
                    it.activityType == PocketMoneyActivityType.INCOME_ALLOCATION
            }
            .sumOf { it.amountRupees }
        val monthlyReversed = monthActivities
            .filter { it.activityType == PocketMoneyActivityType.ALLOCATION_REVERSAL }
            .sumOf { it.amountRupees }
        val monthlyAllocated = (monthlyGrossAllocated - monthlyReversed).coerceAtLeast(0L)

        val monthlySpent = monthActivities
            .filter { it.activityType == PocketMoneyActivityType.SPENDING }
            .sumOf { it.amountRupees }

        val monthlyReturned = monthActivities
            .filter {
                it.activityType == PocketMoneyActivityType.RETURN_MAIN_TO_AVAILABLE ||
                    it.activityType == PocketMoneyActivityType.RETURN_SUB_TO_AVAILABLE
            }
            .sumOf { it.amountRupees }

        val monthlyTransferredToSub = monthActivities
            .filter { it.activityType == PocketMoneyActivityType.TRANSFER_MAIN_TO_SUB }
            .sumOf { it.amountRupees }

        return PocketMoneyDashboardSummary(
            totalPocketMoneyRupees = totalPm,
            mainBalanceRupees = mainBalance,
            totalAllocatedToSubWalletsRupees = subTotal,
            totalSpentRupees = totalSpent,
            totalReturnedToAvailableRupees = totalReturnedToAvailable,
            monthlyAllocatedRupees = monthlyAllocated,
            monthlySpentRupees = monthlySpent,
            monthlyReturnedRupees = monthlyReturned,
            monthlyTransferredToSubWalletsRupees = monthlyTransferredToSub
        )
    }

    fun computeSubWalletSummaries(
        account: PocketMoneyAccountEntity?,
        subWallets: List<PocketMoneySubWalletEntity>,
        activities: List<PocketMoneyActivityEntity>
    ): List<PocketMoneySubWalletSpendingSummary> {
        val totalSpending = activities
            .filter { it.activityType == PocketMoneyActivityType.SPENDING }
            .sumOf { it.amountRupees }

        val mainAllocated = activities.sumOf { act ->
            when (act.activityType) {
                PocketMoneyActivityType.ALLOCATION,
                PocketMoneyActivityType.INCOME_ALLOCATION ->
                    if (act.targetSubWalletId == null) act.amountRupees else 0L
                PocketMoneyActivityType.ALLOCATION_REVERSAL ->
                    if (act.subWalletId == null) -act.amountRupees else 0L
                else -> 0L
            }
        }.coerceAtLeast(0L)
        val mainSpent = activities
            .filter { it.activityType == PocketMoneyActivityType.SPENDING && it.subWalletId == null }
            .sumOf { it.amountRupees }
        val mainRemaining = computeMainBalanceRupees(account)

        val subSummaries = subWallets.map { sub ->
            val inflow = activities.sumOf { act ->
                when (act.activityType) {
                    PocketMoneyActivityType.ALLOCATION,
                    PocketMoneyActivityType.INCOME_ALLOCATION,
                    PocketMoneyActivityType.TRANSFER_MAIN_TO_SUB,
                    PocketMoneyActivityType.TRANSFER_SUB_TO_SUB ->
                        if (act.targetSubWalletId == sub.id) act.amountRupees else 0L
                    PocketMoneyActivityType.ALLOCATION_REVERSAL ->
                        if (act.subWalletId == sub.id) -act.amountRupees else 0L
                    else -> 0L
                }
            }.coerceAtLeast(0L)
            val spent = activities
                .filter { it.activityType == PocketMoneyActivityType.SPENDING && it.subWalletId == sub.id }
                .sumOf { it.amountRupees }
            val share = if (totalSpending > 0L && spent > 0L) {
                ((spent * 100L) / totalSpending).toInt().coerceIn(0, 100)
            } else {
                0
            }
            PocketMoneySubWalletSpendingSummary(
                id = sub.id,
                name = sub.name,
                isMain = false,
                isActive = sub.isActive,
                defaultKey = sub.defaultKey,
                allocatedRupees = inflow,
                spentRupees = spent,
                remainingRupees = sub.balanceRupees.coerceAtLeast(0L),
                spendingSharePercent = share
            )
        }

        val mainShare = if (totalSpending > 0L && mainSpent > 0L) {
            ((mainSpent * 100L) / totalSpending).toInt().coerceIn(0, 100)
        } else {
            0
        }
        val mainSummary = PocketMoneySubWalletSpendingSummary(
            id = 0L,
            name = "Main Pocket Money",
            isMain = true,
            isActive = true,
            defaultKey = "MAIN_POCKET_MONEY",
            allocatedRupees = mainAllocated,
            spentRupees = mainSpent,
            remainingRupees = mainRemaining,
            spendingSharePercent = mainShare
        )

        return listOf(mainSummary) + subSummaries
    }

    fun computeAutoAllocationAmountRupees(
        incomeRupees: Long,
        availableSourceWalletRupees: Long,
        settings: PocketMoneySettingsEntity
    ): Long {
        if (!settings.autoAllocationEnabled || incomeRupees <= 0L || availableSourceWalletRupees <= 0L) {
            return 0L
        }
        val rawDesired = when (settings.calculationMethod) {
            PocketMoneyCalculationMethod.FIXED_AMOUNT -> settings.fixedAmountRupees.coerceAtLeast(0L)
            PocketMoneyCalculationMethod.PERCENTAGE -> {
                val pct = settings.percentage.coerceIn(0, 100).toLong()
                (incomeRupees * pct) / 100L
            }
        }
        return min(rawDesired, min(incomeRupees, availableSourceWalletRupees)).coerceAtLeast(0L)
    }

    fun filterActivities(
        activities: List<PocketMoneyActivityEntity>,
        searchQuery: String = "",
        activityType: PocketMoneyActivityType? = null,
        subWalletId: Long? = null,
        mainOnly: Boolean = false,
        startDateMillis: Long? = null,
        endDateMillis: Long? = null
    ): List<PocketMoneyActivityEntity> {
        val q = searchQuery.trim().lowercase()
        val normalizedStart = startDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) }
        val normalizedEnd = endDateMillis?.let { DateTimeFormatter.endOfDayLocal(it) }

        return activities.filter { act ->
            (activityType == null || act.activityType == activityType) &&
                (!mainOnly || (act.subWalletId == null && act.targetSubWalletId == null)) &&
                (subWalletId == null || act.subWalletId == subWalletId || act.targetSubWalletId == subWalletId) &&
                (normalizedStart == null || act.activityDateMillis >= normalizedStart) &&
                (normalizedEnd == null || act.activityDateMillis <= normalizedEnd) &&
                (
                    q.isEmpty() ||
                        (act.description?.lowercase()?.contains(q) == true) ||
                        (act.categoryName?.lowercase()?.contains(q) == true) ||
                        (act.sourceWalletName?.lowercase()?.contains(q) == true) ||
                        (act.subWalletName?.lowercase()?.contains(q) == true) ||
                        (act.targetSubWalletName?.lowercase()?.contains(q) == true) ||
                        act.activityType.label.lowercase().contains(q)
                    )
        }
    }
}
