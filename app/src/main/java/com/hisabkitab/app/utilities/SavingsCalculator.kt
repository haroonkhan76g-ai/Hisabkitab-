package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletType
import kotlin.math.max
import kotlin.math.min

data class SavingsOverviewSummary(
    val totalSavingsRupees: Long = 0L,
    val allocatedToGoalsRupees: Long = 0L,
    val generalSavingsRupees: Long = 0L,
    val availableSpendingBalanceRupees: Long = 0L,
    val overallTargetRupees: Long = 0L,
    val remainingTargetRupees: Long = 0L,
    val overallProgressFraction: Float = 0f,
    val overallProgressPercent: Int = 0,
    val isOverallTargetReached: Boolean = false
)

object SavingsCalculator {

    fun computeTotalSavingsRupees(wallets: List<WalletEntity>): Long =
        wallets
            .filter { it.walletType == WalletType.SAVINGS_WALLET }
            .sumOf { it.balanceMinor / 100L }

    fun computeAvailableBalanceRupees(wallets: List<WalletEntity>): Long =
        wallets
            .filter { it.walletType != WalletType.SAVINGS_WALLET }
            .sumOf { it.balanceMinor / 100L }

    fun computeOverviewSummary(
        wallets: List<WalletEntity>,
        goals: List<SavingsGoalEntity>,
        settings: SavingsSettingsEntity
    ): SavingsOverviewSummary {
        val totalSavings = computeTotalSavingsRupees(wallets)
        val allocated = goals.sumOf { max(0L, it.savedAmountRupees) }
        val generalSavings = max(0L, totalSavings - allocated)
        val availableBalance = computeAvailableBalanceRupees(wallets)
        val overallTarget = max(0L, settings.overallTargetRupees)
        val remaining = if (overallTarget > 0L) max(0L, overallTarget - totalSavings) else 0L
        val fraction = if (overallTarget > 0L) {
            (totalSavings.toDouble() / overallTarget.toDouble()).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
        val percent = if (overallTarget > 0L) {
            ((totalSavings.coerceAtLeast(0L) * 100L) / overallTarget).toInt().coerceIn(0, 100)
        } else {
            0
        }

        return SavingsOverviewSummary(
            totalSavingsRupees = totalSavings,
            allocatedToGoalsRupees = allocated,
            generalSavingsRupees = generalSavings,
            availableSpendingBalanceRupees = availableBalance,
            overallTargetRupees = overallTarget,
            remainingTargetRupees = remaining,
            overallProgressFraction = fraction,
            overallProgressPercent = percent,
            isOverallTargetReached = overallTarget > 0L && totalSavings >= overallTarget
        )
    }

    fun computeGoalProgressFraction(goal: SavingsGoalEntity): Float {
        if (goal.targetAmountRupees <= 0L) return 0f
        return (goal.savedAmountRupees.toDouble() / goal.targetAmountRupees.toDouble())
            .toFloat()
            .coerceIn(0f, 1f)
    }

    fun computeGoalProgressPercent(goal: SavingsGoalEntity): Int {
        if (goal.targetAmountRupees <= 0L) return 0
        return ((goal.savedAmountRupees.coerceAtLeast(0L) * 100L) / goal.targetAmountRupees)
            .toInt()
            .coerceIn(0, 100)
    }

    fun computeAutoAllocationAmountRupees(
        incomeRupees: Long,
        availableSourceWalletRupees: Long,
        settings: SavingsSettingsEntity
    ): Long {
        if (!settings.autoAllocationEnabled || incomeRupees <= 0L || availableSourceWalletRupees <= 0L) {
            return 0L
        }
        val rawDesired = when (settings.calculationMethod) {
            SavingsCalculationMethod.FIXED_AMOUNT -> settings.fixedAmountRupees.coerceAtLeast(0L)
            SavingsCalculationMethod.PERCENTAGE -> {
                val pct = settings.percentage.coerceIn(0, 100).toLong()
                (incomeRupees * pct) / 100L
            }
        }
        return min(rawDesired, min(incomeRupees, availableSourceWalletRupees)).coerceAtLeast(0L)
    }

    fun computeSafeReversalRupees(
        originalAllocatedRupees: Long,
        savingsWalletRupees: Long,
        goalSavedRupees: Long?,
        generalSavingsRupees: Long
    ): Long {
        if (originalAllocatedRupees <= 0L || savingsWalletRupees <= 0L) return 0L
        val poolRemaining = if (goalSavedRupees != null) {
            min(goalSavedRupees.coerceAtLeast(0L), savingsWalletRupees)
        } else {
            min(generalSavingsRupees.coerceAtLeast(0L), savingsWalletRupees)
        }
        return min(originalAllocatedRupees, poolRemaining).coerceAtLeast(0L)
    }
}
