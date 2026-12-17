package com.hisabkitab.app.repositories

import com.hisabkitab.app.database.DatabaseTransactionRunner
import com.hisabkitab.app.database.dao.SavingsDao
import com.hisabkitab.app.database.dao.SavingsGoalDao
import com.hisabkitab.app.database.dao.WalletDao
import com.hisabkitab.app.models.SavingsActivityEntity
import com.hisabkitab.app.models.SavingsActivityType
import com.hisabkitab.app.models.SavingsAllocationMode
import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsGoalIcon
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.SavingsTargetScope
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.SavingsCalculator
import com.hisabkitab.app.utilities.SavingsOverviewSummary
import com.hisabkitab.app.utilities.TransactionBalanceCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.math.min

data class SavingsHistoryFilterCriteria(
    val searchQuery: String = "",
    val activityType: SavingsActivityType? = null,
    val goalId: Long? = null,
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            activityType != null ||
            goalId != null ||
            startDateMillis != null ||
            endDateMillis != null

    val activeFilterCount: Int
        get() = listOf(
            searchQuery.isNotBlank(),
            activityType != null,
            goalId != null,
            startDateMillis != null || endDateMillis != null
        ).count { it }
}

sealed interface SavingsActionResult {
    data class Success(val message: String, val activityId: Long? = null) : SavingsActionResult
    data class ValidationError(val message: String) : SavingsActionResult
    data object NotFound : SavingsActionResult
}

sealed interface GoalActionResult {
    data class Success(val goalId: Long) : GoalActionResult
    data class ValidationError(val message: String) : GoalActionResult
    data object NotFound : GoalActionResult
}

sealed interface GoalDeleteResult {
    data object Deleted : GoalDeleteResult
    data class BlockedHasAllocatedFunds(val allocatedRupees: Long) : GoalDeleteResult
    data object NotFound : GoalDeleteResult
}

data class IncomeAllocationSuggestion(
    val transactionId: Long,
    val incomeAmountRupees: Long,
    val sourceWalletId: Long,
    val sourceWalletName: String,
    val suggestedAmountRupees: Long,
    val targetScope: SavingsTargetScope,
    val goalId: Long?,
    val goalName: String?,
    val calculationSummary: String,
    val transactionDateMillis: Long
)

sealed interface IncomeAllocationOutcome {
    data object None : IncomeAllocationOutcome
    data object AlreadyAllocated : IncomeAllocationOutcome
    data class Allocated(
        val amountRupees: Long,
        val targetLabel: String,
        val activityId: Long
    ) : IncomeAllocationOutcome
    data class NeedsConfirmation(val suggestion: IncomeAllocationSuggestion) : IncomeAllocationOutcome
    data class SkippedWithReason(val reason: String) : IncomeAllocationOutcome
}

class SavingsRepository(
    private val savingsGoalDao: SavingsGoalDao,
    private val savingsDao: SavingsDao,
    private val walletDao: WalletDao,
    private val transactionRunner: DatabaseTransactionRunner
) : IncomeAllocationCoordinator {

    val goals: Flow<List<SavingsGoalEntity>> = savingsGoalDao.observeAllSavingsGoals()

    val savingsSettings: Flow<SavingsSettingsEntity> = savingsDao.observeSavingsSettings()
        .map { it ?: SavingsSettingsEntity() }

    val allWallets: Flow<List<WalletEntity>> = walletDao.observeAllWallets()

    val overviewSummary: Flow<SavingsOverviewSummary> = combine(
        walletDao.observeAllWallets(),
        goals,
        savingsSettings
    ) { wallets, goalList, settings ->
        SavingsCalculator.computeOverviewSummary(wallets, goalList, settings)
    }

    fun observeGoalById(goalId: Long): Flow<SavingsGoalEntity?> =
        savingsGoalDao.observeGoalById(goalId)

    fun observeActivitiesForGoal(goalId: Long): Flow<List<SavingsActivityEntity>> =
        savingsDao.observeActivitiesForGoal(goalId)

    fun observeRecentActivities(limit: Int = 5): Flow<List<SavingsActivityEntity>> =
        savingsDao.observeRecentSavingsActivities(limit)

    fun observeFilteredActivities(
        criteria: SavingsHistoryFilterCriteria
    ): Flow<List<SavingsActivityEntity>> =
        savingsDao.observeFilteredSavingsActivities(
            searchQuery = criteria.searchQuery.trim(),
            activityType = criteria.activityType,
            goalId = criteria.goalId,
            startDateMillis = criteria.startDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) },
            endDateMillis = criteria.endDateMillis?.let { DateTimeFormatter.endOfDayLocal(it) }
        )

    suspend fun ensureSavingsWalletExists(): WalletEntity {
        return transactionRunner.runInTransaction {
            resolveOrCreatePrimarySavingsWalletInTransaction()
        }
    }

    suspend fun updateOverallTarget(targetRupees: Long): SavingsActionResult {
        if (targetRupees < 0L) {
            return SavingsActionResult.ValidationError("Overall savings target cannot be negative.")
        }
        return transactionRunner.runInTransaction {
            val current = savingsDao.getSavingsSettings() ?: SavingsSettingsEntity()
            savingsDao.upsertSavingsSettings(
                current.copy(
                    id = SavingsSettingsEntity.SINGLETON_ID,
                    overallTargetRupees = targetRupees,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            SavingsActionResult.Success("Overall savings target updated.")
        }
    }

    suspend fun updateAllocationSettings(
        autoAllocationEnabled: Boolean,
        allocationMode: SavingsAllocationMode,
        calculationMethod: SavingsCalculationMethod,
        fixedAmountRupees: Long,
        percentage: Int,
        defaultTargetType: SavingsTargetScope,
        defaultGoalId: Long?
    ): SavingsActionResult {
        if (calculationMethod == SavingsCalculationMethod.FIXED_AMOUNT && fixedAmountRupees <= 0L) {
            return SavingsActionResult.ValidationError("Fixed savings amount must be greater than zero.")
        }
        if (calculationMethod == SavingsCalculationMethod.PERCENTAGE && percentage !in 1..100) {
            return SavingsActionResult.ValidationError("Percentage must be between 1% and 100%.")
        }

        return transactionRunner.runInTransaction {
            var resolvedGoalId: Long? = null
            if (defaultTargetType == SavingsTargetScope.GOAL) {
                val goal = defaultGoalId?.let { savingsGoalDao.getGoalById(it) }
                    ?: return@runInTransaction SavingsActionResult.ValidationError("Please select a default savings goal.")
                if (goal.status != SavingsGoalStatus.ACTIVE) {
                    return@runInTransaction SavingsActionResult.ValidationError("Default goal must be active.")
                }
                resolvedGoalId = goal.id
            }

            val current = savingsDao.getSavingsSettings() ?: SavingsSettingsEntity()
            savingsDao.upsertSavingsSettings(
                current.copy(
                    id = SavingsSettingsEntity.SINGLETON_ID,
                    autoAllocationEnabled = autoAllocationEnabled,
                    allocationMode = allocationMode,
                    calculationMethod = calculationMethod,
                    fixedAmountRupees = fixedAmountRupees.coerceAtLeast(1L),
                    percentage = percentage.coerceIn(1, 100),
                    defaultTargetType = defaultTargetType,
                    defaultGoalId = resolvedGoalId,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            SavingsActionResult.Success("Savings allocation settings saved.")
        }
    }

    suspend fun createGoal(
        name: String,
        targetAmountRupees: Long,
        deadlineMillis: Long?,
        icon: SavingsGoalIcon,
        color: WalletColor,
        description: String?
    ): GoalActionResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return GoalActionResult.ValidationError("Goal name cannot be empty.")
        }
        if (trimmed.length > 50) {
            return GoalActionResult.ValidationError("Goal name must be 50 characters or fewer.")
        }
        if (targetAmountRupees <= 0L) {
            return GoalActionResult.ValidationError("Target amount must be greater than zero.")
        }

        val now = System.currentTimeMillis()
        val id = savingsGoalDao.insertSavingsGoal(
            SavingsGoalEntity(
                name = trimmed,
                targetAmountRupees = targetAmountRupees,
                savedAmountRupees = 0L,
                deadlineMillis = deadlineMillis?.let { DateTimeFormatter.startOfDayLocal(it) },
                icon = icon,
                color = color,
                createdAtMillis = now,
                updatedAtMillis = now,
                status = SavingsGoalStatus.ACTIVE,
                description = description?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
        return GoalActionResult.Success(id)
    }

    suspend fun updateGoal(
        goalId: Long,
        name: String,
        targetAmountRupees: Long,
        deadlineMillis: Long?,
        icon: SavingsGoalIcon,
        color: WalletColor,
        description: String?
    ): GoalActionResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return GoalActionResult.ValidationError("Goal name cannot be empty.")
        }
        if (trimmed.length > 50) {
            return GoalActionResult.ValidationError("Goal name must be 50 characters or fewer.")
        }
        if (targetAmountRupees <= 0L) {
            return GoalActionResult.ValidationError("Target amount must be greater than zero.")
        }

        return transactionRunner.runInTransaction {
            val existing = savingsGoalDao.getGoalById(goalId)
                ?: return@runInTransaction GoalActionResult.NotFound

            val updatedStatus = when {
                existing.savedAmountRupees >= targetAmountRupees -> SavingsGoalStatus.COMPLETED
                existing.status == SavingsGoalStatus.COMPLETED -> SavingsGoalStatus.ACTIVE
                else -> existing.status
            }

            savingsGoalDao.updateSavingsGoal(
                existing.copy(
                    name = trimmed,
                    targetAmountRupees = targetAmountRupees,
                    deadlineMillis = deadlineMillis?.let { DateTimeFormatter.startOfDayLocal(it) },
                    icon = icon,
                    color = color,
                    status = updatedStatus,
                    description = description?.trim()?.takeIf { it.isNotEmpty() },
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            GoalActionResult.Success(goalId)
        }
    }

    suspend fun setGoalStatus(goalId: Long, status: SavingsGoalStatus): GoalActionResult {
        return transactionRunner.runInTransaction {
            val existing = savingsGoalDao.getGoalById(goalId)
                ?: return@runInTransaction GoalActionResult.NotFound
            savingsGoalDao.updateSavingsGoal(
                existing.copy(
                    status = status,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            GoalActionResult.Success(goalId)
        }
    }

    suspend fun deleteGoalSafely(
        goalId: Long,
        releaseAllocatedToGeneral: Boolean = false
    ): GoalDeleteResult {
        return transactionRunner.runInTransaction {
            val existing = savingsGoalDao.getGoalById(goalId)
                ?: return@runInTransaction GoalDeleteResult.NotFound
            if (existing.savedAmountRupees > 0L && !releaseAllocatedToGeneral) {
                return@runInTransaction GoalDeleteResult.BlockedHasAllocatedFunds(existing.savedAmountRupees)
            }

            val now = System.currentTimeMillis()
            if (existing.savedAmountRupees > 0L) {
                val primarySavings = walletDao.getAllWalletsOnce()
                    .firstOrNull { it.walletType == WalletType.SAVINGS_WALLET }
                savingsDao.insertSavingsActivity(
                    SavingsActivityEntity(
                        activityType = SavingsActivityType.GOAL_RELEASE,
                        amountRupees = existing.savedAmountRupees,
                        sourceWalletId = primarySavings?.id,
                        destinationWalletId = primarySavings?.id,
                        sourceWalletName = existing.name,
                        destinationWalletName = "General Savings",
                        goalId = null,
                        goalName = existing.name,
                        sourceTransactionId = null,
                        activityDateMillis = DateTimeFormatter.startOfDayLocal(now),
                        description = "Released goal allocation back to General Savings",
                        createdAtMillis = now
                    )
                )
            }

            val settings = savingsDao.getSavingsSettings()
            if (settings != null && settings.defaultGoalId == goalId) {
                savingsDao.upsertSavingsSettings(
                    settings.copy(
                        defaultTargetType = SavingsTargetScope.GENERAL,
                        defaultGoalId = null,
                        updatedAtMillis = now
                    )
                )
            }

            savingsGoalDao.deleteSavingsGoalById(goalId)
            GoalDeleteResult.Deleted
        }
    }

    suspend fun contributeToSavings(
        sourceWalletId: Long?, // null => allocate from existing General Savings
        amountRupees: Long,
        targetScope: SavingsTargetScope,
        goalId: Long?,
        dateMillis: Long,
        description: String?
    ): SavingsActionResult {
        if (amountRupees <= 0L) {
            return SavingsActionResult.ValidationError("Contribution amount must be greater than zero.")
        }
        if (sourceWalletId == null && targetScope != SavingsTargetScope.GOAL) {
            return SavingsActionResult.ValidationError("Select a source wallet to deposit into General Savings.")
        }
        if (targetScope == SavingsTargetScope.GOAL && (goalId == null || goalId <= 0L)) {
            return SavingsActionResult.ValidationError("Please select a savings goal.")
        }

        return transactionRunner.runInTransaction {
            val allWallets = walletDao.getAllWalletsOnce()
            val allGoals = savingsGoalDao.getAllGoalsOnce()
            val now = System.currentTimeMillis()
            val cleanDesc = description?.trim()?.takeIf { it.isNotEmpty() }
            val normalizedDate = DateTimeFormatter.startOfDayLocal(dateMillis)

            val targetGoal = if (targetScope == SavingsTargetScope.GOAL) {
                val found = allGoals.firstOrNull { it.id == goalId }
                    ?: return@runInTransaction SavingsActionResult.ValidationError("Selected savings goal was not found.")
                if (found.status == SavingsGoalStatus.PAUSED) {
                    return@runInTransaction SavingsActionResult.ValidationError("\"${found.name}\" is paused. Resume it first to contribute.")
                }
                if (found.status == SavingsGoalStatus.COMPLETED) {
                    return@runInTransaction SavingsActionResult.ValidationError("\"${found.name}\" is already completed.")
                }
                found
            } else {
                null
            }

            if (sourceWalletId == null) {
                // Allocate from unallocated General Savings inside Savings Wallet(s)
                val totalSavingsRupees = SavingsCalculator.computeTotalSavingsRupees(allWallets)
                val allocatedToGoals = allGoals.sumOf { it.savedAmountRupees.coerceAtLeast(0L) }
                val generalAvailable = (totalSavingsRupees - allocatedToGoals).coerceAtLeast(0L)
                if (amountRupees > generalAvailable) {
                    return@runInTransaction SavingsActionResult.ValidationError(
                        "Amount exceeds available General Savings (Rs. $generalAvailable)."
                    )
                }

                val primarySavings = allWallets.firstOrNull { it.walletType == WalletType.SAVINGS_WALLET }
                    ?: return@runInTransaction SavingsActionResult.ValidationError("No Savings Wallet found.")

                val updatedGoal = targetGoal!!
                val newSaved = updatedGoal.savedAmountRupees + amountRupees
                val newStatus = if (newSaved >= updatedGoal.targetAmountRupees) {
                    SavingsGoalStatus.COMPLETED
                } else {
                    updatedGoal.status
                }
                savingsGoalDao.updateSavingsGoal(
                    updatedGoal.copy(
                        savedAmountRupees = newSaved,
                        status = newStatus,
                        updatedAtMillis = now
                    )
                )

                val activityId = savingsDao.insertSavingsActivity(
                    SavingsActivityEntity(
                        activityType = SavingsActivityType.GOAL_ALLOCATION,
                        amountRupees = amountRupees,
                        sourceWalletId = primarySavings.id,
                        destinationWalletId = primarySavings.id,
                        sourceWalletName = "General Savings",
                        destinationWalletName = updatedGoal.name,
                        goalId = updatedGoal.id,
                        goalName = updatedGoal.name,
                        sourceTransactionId = null,
                        activityDateMillis = normalizedDate,
                        description = cleanDesc,
                        createdAtMillis = now
                    )
                )
                return@runInTransaction SavingsActionResult.Success(
                    message = "Allocated Rs. $amountRupees to ${updatedGoal.name}.",
                    activityId = activityId
                )
            }

            // Transfer from a non-savings wallet -> Savings Wallet
            val sourceWallet = allWallets.firstOrNull { it.id == sourceWalletId }
                ?: return@runInTransaction SavingsActionResult.ValidationError("Source wallet was not found.")
            if (!sourceWallet.isActive) {
                return@runInTransaction SavingsActionResult.ValidationError("Selected source wallet is inactive.")
            }
            if (sourceWallet.walletType == WalletType.SAVINGS_WALLET) {
                return@runInTransaction SavingsActionResult.ValidationError("Select a spending wallet or General Savings as source.")
            }

            val sourceBalanceRupees = TransactionBalanceCalculator.minorToRupees(sourceWallet.balanceMinor)
            if (amountRupees > sourceBalanceRupees) {
                return@runInTransaction SavingsActionResult.ValidationError(
                    "Insufficient balance in ${sourceWallet.name}. Available: Rs. $sourceBalanceRupees."
                )
            }

            val savingsWallet = resolveOrCreatePrimarySavingsWalletInTransaction()

            val deltaMinor = TransactionBalanceCalculator.rupeesToMinorDelta(amountRupees)
            walletDao.adjustBalanceMinor(sourceWallet.id, -deltaMinor)
            walletDao.adjustBalanceMinor(savingsWallet.id, deltaMinor)

            if (targetGoal != null) {
                val newSaved = targetGoal.savedAmountRupees + amountRupees
                val newStatus = if (newSaved >= targetGoal.targetAmountRupees) {
                    SavingsGoalStatus.COMPLETED
                } else {
                    targetGoal.status
                }
                savingsGoalDao.updateSavingsGoal(
                    targetGoal.copy(
                        savedAmountRupees = newSaved,
                        status = newStatus,
                        updatedAtMillis = now
                    )
                )
            }

            val activityId = savingsDao.insertSavingsActivity(
                SavingsActivityEntity(
                    activityType = SavingsActivityType.MANUAL_CONTRIBUTION,
                    amountRupees = amountRupees,
                    sourceWalletId = sourceWallet.id,
                    destinationWalletId = savingsWallet.id,
                    sourceWalletName = sourceWallet.name,
                    destinationWalletName = targetGoal?.name ?: "General Savings",
                    goalId = targetGoal?.id,
                    goalName = targetGoal?.name,
                    sourceTransactionId = null,
                    activityDateMillis = normalizedDate,
                    description = cleanDesc,
                    createdAtMillis = now
                )
            )
            SavingsActionResult.Success(
                message = if (targetGoal != null) {
                    "Added Rs. $amountRupees to ${targetGoal.name}."
                } else {
                    "Added Rs. $amountRupees to General Savings."
                },
                activityId = activityId
            )
        }
    }

    suspend fun withdrawFromSavings(
        destinationWalletId: Long?, // null => Quick Withdrawal to main active non-savings wallet
        amountRupees: Long,
        sourceScope: SavingsTargetScope,
        goalId: Long?,
        dateMillis: Long,
        description: String?
    ): SavingsActionResult {
        if (amountRupees <= 0L) {
            return SavingsActionResult.ValidationError("Withdrawal amount must be greater than zero.")
        }
        if (sourceScope == SavingsTargetScope.GOAL && (goalId == null || goalId <= 0L)) {
            return SavingsActionResult.ValidationError("Please select a savings goal to withdraw from.")
        }

        return transactionRunner.runInTransaction {
            val allWallets = walletDao.getAllWalletsOnce()
            val allGoals = savingsGoalDao.getAllGoalsOnce()
            val now = System.currentTimeMillis()
            val cleanDesc = description?.trim()?.takeIf { it.isNotEmpty() }
            val normalizedDate = DateTimeFormatter.startOfDayLocal(dateMillis)

            val nonSavingsActive = allWallets.filter {
                it.isActive && it.walletType != WalletType.SAVINGS_WALLET
            }

            val destinationWallet = if (destinationWalletId != null) {
                val found = allWallets.firstOrNull { it.id == destinationWalletId }
                    ?: return@runInTransaction SavingsActionResult.ValidationError("Destination wallet was not found.")
                if (!found.isActive) {
                    return@runInTransaction SavingsActionResult.ValidationError("Selected destination wallet is inactive.")
                }
                if (found.walletType == WalletType.SAVINGS_WALLET) {
                    return@runInTransaction SavingsActionResult.ValidationError("Destination must be an available spending wallet.")
                }
                found
            } else {
                nonSavingsActive.firstOrNull { it.walletType == WalletType.CASH_IN_HAND }
                    ?: nonSavingsActive.firstOrNull()
                    ?: return@runInTransaction SavingsActionResult.ValidationError(
                        "No active destination wallet available. Create or activate a spending wallet first."
                    )
            }

            val savingsWallets = allWallets.filter { it.walletType == WalletType.SAVINGS_WALLET }
            val totalSavingsRupees = SavingsCalculator.computeTotalSavingsRupees(allWallets)
            if (savingsWallets.isEmpty() || totalSavingsRupees <= 0L) {
                return@runInTransaction SavingsActionResult.ValidationError("No funds available in Savings Wallet.")
            }

            val sourceGoal = if (sourceScope == SavingsTargetScope.GOAL) {
                val found = allGoals.firstOrNull { it.id == goalId }
                    ?: return@runInTransaction SavingsActionResult.ValidationError("Selected goal was not found.")
                if (amountRupees > found.savedAmountRupees) {
                    return@runInTransaction SavingsActionResult.ValidationError(
                        "Withdrawal exceeds \"${found.name}\" balance (Rs. ${found.savedAmountRupees})."
                    )
                }
                if (amountRupees > totalSavingsRupees) {
                    return@runInTransaction SavingsActionResult.ValidationError(
                        "Withdrawal exceeds actual Savings Wallet balance (Rs. $totalSavingsRupees)."
                    )
                }
                found
            } else {
                val allocatedToGoals = allGoals.sumOf { it.savedAmountRupees.coerceAtLeast(0L) }
                val generalAvailable = (totalSavingsRupees - allocatedToGoals).coerceAtLeast(0L)
                if (amountRupees > generalAvailable) {
                    return@runInTransaction SavingsActionResult.ValidationError(
                        "Withdrawal exceeds available General Savings (Rs. $generalAvailable)."
                    )
                }
                null
            }

            deductAcrossSavingsWalletsInTransaction(savingsWallets, amountRupees)
            walletDao.adjustBalanceMinor(
                destinationWallet.id,
                TransactionBalanceCalculator.rupeesToMinorDelta(amountRupees)
            )

            if (sourceGoal != null) {
                val newSaved = (sourceGoal.savedAmountRupees - amountRupees).coerceAtLeast(0L)
                val newStatus = if (sourceGoal.status == SavingsGoalStatus.COMPLETED && newSaved < sourceGoal.targetAmountRupees) {
                    SavingsGoalStatus.ACTIVE
                } else {
                    sourceGoal.status
                }
                savingsGoalDao.updateSavingsGoal(
                    sourceGoal.copy(
                        savedAmountRupees = newSaved,
                        status = newStatus,
                        updatedAtMillis = now
                    )
                )
            }

            val primarySavings = savingsWallets.firstOrNull { it.isActive } ?: savingsWallets.first()
            val activityId = savingsDao.insertSavingsActivity(
                SavingsActivityEntity(
                    activityType = SavingsActivityType.WITHDRAWAL,
                    amountRupees = amountRupees,
                    sourceWalletId = primarySavings.id,
                    destinationWalletId = destinationWallet.id,
                    sourceWalletName = sourceGoal?.name ?: "General Savings",
                    destinationWalletName = destinationWallet.name,
                    goalId = sourceGoal?.id,
                    goalName = sourceGoal?.name,
                    sourceTransactionId = null,
                    activityDateMillis = normalizedDate,
                    description = cleanDesc,
                    createdAtMillis = now
                )
            )

            SavingsActionResult.Success(
                message = "Withdrew Rs. $amountRupees to ${destinationWallet.name}.",
                activityId = activityId
            )
        }
    }

    suspend fun evaluateIncomeAllocation(transactionId: Long): IncomeAllocationOutcome {
        return transactionRunner.runInTransaction {
            val settings = savingsDao.getSavingsSettings() ?: return@runInTransaction IncomeAllocationOutcome.None
            if (!settings.autoAllocationEnabled) return@runInTransaction IncomeAllocationOutcome.None

            val tx = transactionDaoGetHelper(transactionId) ?: return@runInTransaction IncomeAllocationOutcome.None
            if (tx.isDeleted || tx.type != TransactionType.INCOME) {
                return@runInTransaction IncomeAllocationOutcome.None
            }

            if (savingsDao.getAllocationForTransaction(transactionId) != null) {
                return@runInTransaction IncomeAllocationOutcome.AlreadyAllocated
            }

            val sourceWallet = walletDao.getWalletById(tx.walletId)
                ?: return@runInTransaction IncomeAllocationOutcome.None
            if (!sourceWallet.isActive || sourceWallet.walletType == WalletType.SAVINGS_WALLET) {
                return@runInTransaction IncomeAllocationOutcome.None
            }

            val availableSourceRupees = TransactionBalanceCalculator.minorToRupees(sourceWallet.balanceMinor)
            val allocationRupees = SavingsCalculator.computeAutoAllocationAmountRupees(
                incomeRupees = tx.amountRupees,
                availableSourceWalletRupees = availableSourceRupees,
                settings = settings
            )
            if (allocationRupees <= 0L) {
                return@runInTransaction IncomeAllocationOutcome.SkippedWithReason(
                    "Calculated savings allocation was Rs. 0 or exceeded available wallet balance."
                )
            }

            val resolvedGoal = if (settings.defaultTargetType == SavingsTargetScope.GOAL && settings.defaultGoalId != null) {
                savingsGoalDao.getGoalById(settings.defaultGoalId)
                    ?.takeIf { it.status == SavingsGoalStatus.ACTIVE }
            } else {
                null
            }
            val resolvedScope = if (resolvedGoal != null) SavingsTargetScope.GOAL else SavingsTargetScope.GENERAL

            val calcLabel = when (settings.calculationMethod) {
                SavingsCalculationMethod.FIXED_AMOUNT -> "Fixed amount (Rs. ${settings.fixedAmountRupees})"
                SavingsCalculationMethod.PERCENTAGE -> "${settings.percentage}% of income"
            }

            if (settings.allocationMode == SavingsAllocationMode.CONFIRMATION) {
                return@runInTransaction IncomeAllocationOutcome.NeedsConfirmation(
                    IncomeAllocationSuggestion(
                        transactionId = tx.id,
                        incomeAmountRupees = tx.amountRupees,
                        sourceWalletId = sourceWallet.id,
                        sourceWalletName = sourceWallet.name,
                        suggestedAmountRupees = allocationRupees,
                        targetScope = resolvedScope,
                        goalId = resolvedGoal?.id,
                        goalName = resolvedGoal?.name,
                        calculationSummary = calcLabel,
                        transactionDateMillis = tx.transactionDateMillis
                    )
                )
            }

            executeAllocationForIncomeInTransaction(
                tx = tx,
                sourceWallet = sourceWallet,
                amountRupees = allocationRupees,
                goal = resolvedGoal,
                description = "Automatic savings ($calcLabel)"
            )
        }
    }

    suspend fun confirmIncomeAllocation(
        suggestion: IncomeAllocationSuggestion,
        overrideGoalId: Long? = suggestion.goalId
    ): IncomeAllocationOutcome {
        return transactionRunner.runInTransaction {
            if (savingsDao.getAllocationForTransaction(suggestion.transactionId) != null) {
                return@runInTransaction IncomeAllocationOutcome.AlreadyAllocated
            }
            val sourceWallet = walletDao.getWalletById(suggestion.sourceWalletId)
                ?: return@runInTransaction IncomeAllocationOutcome.SkippedWithReason("Source wallet was not found.")
            if (!sourceWallet.isActive) {
                return@runInTransaction IncomeAllocationOutcome.SkippedWithReason("Source wallet is inactive.")
            }

            val availableSourceRupees = TransactionBalanceCalculator.minorToRupees(sourceWallet.balanceMinor)
            val safeAmount = min(suggestion.suggestedAmountRupees, availableSourceRupees)
            if (safeAmount <= 0L) {
                return@runInTransaction IncomeAllocationOutcome.SkippedWithReason("Insufficient balance in ${sourceWallet.name}.")
            }

            val resolvedGoal = overrideGoalId?.let { id ->
                savingsGoalDao.getGoalById(id)?.takeIf { it.status == SavingsGoalStatus.ACTIVE }
            }

            val txStub = TransactionEntity(
                id = suggestion.transactionId,
                type = TransactionType.INCOME,
                amountRupees = suggestion.incomeAmountRupees,
                walletId = sourceWallet.id,
                categoryName = "Income",
                transactionDateMillis = suggestion.transactionDateMillis
            )
            executeAllocationForIncomeInTransaction(
                tx = txStub,
                sourceWallet = sourceWallet,
                amountRupees = safeAmount,
                goal = resolvedGoal,
                description = "Confirmed savings (${suggestion.calculationSummary})"
            )
        }
    }

    // Hook invoked inside TransactionRepository's DB transaction
    override suspend fun handleIncomeDeletedInTransaction(transaction: TransactionEntity) {
        if (transaction.type != TransactionType.INCOME) return
        val netAllocated = getNetActiveAllocationForTransaction(transaction.id) ?: return
        if (netAllocated.remainingAllocatedRupees <= 0L) return

        reverseAllocationSafelyInTransaction(
            allocation = netAllocated.originalAllocation,
            requestedReversalRupees = netAllocated.remainingAllocatedRupees,
            reason = "Income entry deleted"
        )
    }

    override suspend fun handleIncomeEditedInTransaction(
        original: TransactionEntity,
        updated: TransactionEntity
    ) {
        if (original.type != TransactionType.INCOME) return
        val netAllocated = getNetActiveAllocationForTransaction(original.id) ?: return
        if (netAllocated.remainingAllocatedRupees <= 0L) return

        val shouldReverseAll = updated.type != TransactionType.INCOME || updated.walletId != original.walletId
        if (shouldReverseAll) {
            reverseAllocationSafelyInTransaction(
                allocation = netAllocated.originalAllocation,
                requestedReversalRupees = netAllocated.remainingAllocatedRupees,
                reason = "Linked income modified"
            )
            return
        }

        if (updated.amountRupees < original.amountRupees) {
            val settings = savingsDao.getSavingsSettings() ?: SavingsSettingsEntity()
            val expectedForUpdated = when (settings.calculationMethod) {
                SavingsCalculationMethod.FIXED_AMOUNT ->
                    min(netAllocated.originalAllocation.amountRupees, updated.amountRupees)
                SavingsCalculationMethod.PERCENTAGE ->
                    (updated.amountRupees * settings.percentage.coerceIn(0, 100)) / 100L
            }.coerceAtLeast(0L)

            val excess = (netAllocated.remainingAllocatedRupees - expectedForUpdated).coerceAtLeast(0L)
            if (excess > 0L) {
                reverseAllocationSafelyInTransaction(
                    allocation = netAllocated.originalAllocation,
                    requestedReversalRupees = excess,
                    reason = "Linked income amount reduced"
                )
            }
        }
        // Note: If amount increased, never allocate repeatedly when editing an existing income transaction.
    }

    private suspend fun executeAllocationForIncomeInTransaction(
        tx: TransactionEntity,
        sourceWallet: WalletEntity,
        amountRupees: Long,
        goal: SavingsGoalEntity?,
        description: String
    ): IncomeAllocationOutcome {
        val savingsWallet = resolveOrCreatePrimarySavingsWalletInTransaction()
        val now = System.currentTimeMillis()
        val deltaMinor = TransactionBalanceCalculator.rupeesToMinorDelta(amountRupees)

        walletDao.adjustBalanceMinor(sourceWallet.id, -deltaMinor)
        walletDao.adjustBalanceMinor(savingsWallet.id, deltaMinor)

        if (goal != null) {
            val newSaved = goal.savedAmountRupees + amountRupees
            val newStatus = if (newSaved >= goal.targetAmountRupees) {
                SavingsGoalStatus.COMPLETED
            } else {
                goal.status
            }
            savingsGoalDao.updateSavingsGoal(
                goal.copy(
                    savedAmountRupees = newSaved,
                    status = newStatus,
                    updatedAtMillis = now
                )
            )
        }

        val targetLabel = goal?.name ?: "General Savings"
        val activityId = savingsDao.insertSavingsActivity(
            SavingsActivityEntity(
                activityType = SavingsActivityType.AUTO_ALLOCATION,
                amountRupees = amountRupees,
                sourceWalletId = sourceWallet.id,
                destinationWalletId = savingsWallet.id,
                sourceWalletName = sourceWallet.name,
                destinationWalletName = targetLabel,
                goalId = goal?.id,
                goalName = goal?.name,
                sourceTransactionId = tx.id,
                activityDateMillis = DateTimeFormatter.startOfDayLocal(tx.transactionDateMillis),
                description = description,
                createdAtMillis = now
            )
        )
        return IncomeAllocationOutcome.Allocated(
            amountRupees = amountRupees,
            targetLabel = targetLabel,
            activityId = activityId
        )
    }

    private data class NetAllocationInfo(
        val originalAllocation: SavingsActivityEntity,
        val remainingAllocatedRupees: Long
    )

    private suspend fun getNetActiveAllocationForTransaction(transactionId: Long): NetAllocationInfo? {
        val original = savingsDao.getAllocationForTransaction(transactionId) ?: return null
        val alreadyReversed = savingsDao.getReversalsForTransaction(transactionId)
            .sumOf { it.amountRupees }
        val remaining = (original.amountRupees - alreadyReversed).coerceAtLeast(0L)
        return NetAllocationInfo(originalAllocation = original, remainingAllocatedRupees = remaining)
    }

    private suspend fun reverseAllocationSafelyInTransaction(
        allocation: SavingsActivityEntity,
        requestedReversalRupees: Long,
        reason: String
    ) {
        val sourceWalletId = allocation.sourceWalletId ?: return
        val allWallets = walletDao.getAllWalletsOnce()
        val allGoals = savingsGoalDao.getAllGoalsOnce()

        val savingsWallets = allWallets.filter { it.walletType == WalletType.SAVINGS_WALLET }
        val totalSavingsRupees = SavingsCalculator.computeTotalSavingsRupees(allWallets)
        val allocatedToGoals = allGoals.sumOf { it.savedAmountRupees.coerceAtLeast(0L) }
        val generalSavingsRupees = (totalSavingsRupees - allocatedToGoals).coerceAtLeast(0L)

        val goal = allocation.goalId?.let { id -> allGoals.firstOrNull { it.id == id } }
        val safeReversal = SavingsCalculator.computeSafeReversalRupees(
            originalAllocatedRupees = requestedReversalRupees,
            savingsWalletRupees = totalSavingsRupees,
            goalSavedRupees = goal?.savedAmountRupees,
            generalSavingsRupees = generalSavingsRupees
        )
        if (safeReversal <= 0L) return

        deductAcrossSavingsWalletsInTransaction(savingsWallets, safeReversal)
        walletDao.adjustBalanceMinor(
            sourceWalletId,
            TransactionBalanceCalculator.rupeesToMinorDelta(safeReversal)
        )

        val now = System.currentTimeMillis()
        if (goal != null) {
            val newSaved = (goal.savedAmountRupees - safeReversal).coerceAtLeast(0L)
            val newStatus = if (goal.status == SavingsGoalStatus.COMPLETED && newSaved < goal.targetAmountRupees) {
                SavingsGoalStatus.ACTIVE
            } else {
                goal.status
            }
            savingsGoalDao.updateSavingsGoal(
                goal.copy(
                    savedAmountRupees = newSaved,
                    status = newStatus,
                    updatedAtMillis = now
                )
            )
        }

        val primarySavings = savingsWallets.firstOrNull { it.isActive } ?: savingsWallets.firstOrNull()
        savingsDao.insertSavingsActivity(
            SavingsActivityEntity(
                activityType = SavingsActivityType.ALLOCATION_REVERSAL,
                amountRupees = safeReversal,
                sourceWalletId = primarySavings?.id,
                destinationWalletId = sourceWalletId,
                sourceWalletName = goal?.name ?: "General Savings",
                destinationWalletName = allocation.sourceWalletName,
                goalId = goal?.id,
                goalName = goal?.name,
                sourceTransactionId = allocation.sourceTransactionId,
                activityDateMillis = DateTimeFormatter.startOfDayLocal(now),
                description = reason,
                createdAtMillis = now
            )
        )
    }

    private suspend fun resolveOrCreatePrimarySavingsWalletInTransaction(): WalletEntity {
        val existingSavings = walletDao.getAllWalletsOnce()
            .filter { it.walletType == WalletType.SAVINGS_WALLET }
        val preferred = existingSavings.firstOrNull { it.isActive } ?: existingSavings.firstOrNull()
        if (preferred != null) return preferred

        val now = System.currentTimeMillis()
        val newWallet = WalletEntity(
            name = "Savings Wallet",
            walletType = WalletType.SAVINGS_WALLET,
            openingBalanceMinor = 0L,
            balanceMinor = 0L,
            icon = WalletIcon.SAVINGS,
            color = WalletColor.CHAMPAGNE_GOLD,
            createdAtMillis = now,
            isActive = true
        )
        val id = walletDao.insertWallet(newWallet)
        return newWallet.copy(id = id)
    }

    private suspend fun deductAcrossSavingsWalletsInTransaction(
        savingsWallets: List<WalletEntity>,
        amountRupees: Long
    ) {
        var remaining = amountRupees
        val ordered = savingsWallets.sortedWith(
            compareByDescending<WalletEntity> { it.isActive }.thenByDescending { it.balanceMinor }
        )
        for (wallet in ordered) {
            if (remaining <= 0L) break
            val walletRupees = TransactionBalanceCalculator.minorToRupees(wallet.balanceMinor)
            if (walletRupees <= 0L) continue
            val take = min(remaining, walletRupees)
            walletDao.adjustBalanceMinor(
                wallet.id,
                -TransactionBalanceCalculator.rupeesToMinorDelta(take)
            )
            remaining -= take
        }
    }

    // Helper lookup injected via optional setter or direct TransactionDao? Wait: let's inject TransactionDao cleanly?
    // Let's keep SavingsRepository independent of TransactionDao by passing transaction fields OR injecting TransactionDao cleanly!
    private var transactionLookup: (suspend (Long) -> TransactionEntity?)? = null

    fun attachTransactionLookup(lookup: suspend (Long) -> TransactionEntity?) {
        transactionLookup = lookup
    }

    private suspend fun transactionDaoGetHelper(transactionId: Long): TransactionEntity? =
        transactionLookup?.invoke(transactionId)
}
