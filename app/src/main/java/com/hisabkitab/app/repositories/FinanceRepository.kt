package com.hisabkitab.app.repositories

import com.hisabkitab.app.database.dao.BudgetDao
import com.hisabkitab.app.database.dao.PocketMoneyDao
import com.hisabkitab.app.database.dao.SavingsDao
import com.hisabkitab.app.database.dao.SavingsGoalDao
import com.hisabkitab.app.database.dao.TransactionDao
import com.hisabkitab.app.database.dao.WalletDao
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.FoundationOverview
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.SavingsCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

sealed interface WalletSaveResult {
    data class Success(val walletId: Long) : WalletSaveResult
    data class ValidationError(val message: String) : WalletSaveResult
    data class DuplicateIdError(val walletId: Long) : WalletSaveResult
    data object NotFound : WalletSaveResult
}

sealed interface WalletDeleteResult {
    data object Success : WalletDeleteResult
    data class BlockedHasRecords(val transactionCount: Int) : WalletDeleteResult
    data object NotFound : WalletDeleteResult
}

class FinanceRepository(
    private val transactionDao: TransactionDao,
    private val walletDao: WalletDao,
    private val budgetDao: BudgetDao,
    private val savingsGoalDao: SavingsGoalDao,
    private val savingsDao: SavingsDao? = null,
    private val pocketMoneyDao: PocketMoneyDao? = null
) {
    val transactions: Flow<List<TransactionEntity>> = transactionDao.observeAllTransactions()
    val wallets: Flow<List<WalletEntity>> = walletDao.observeAllWallets()
    val budgets: Flow<List<BudgetEntity>> = budgetDao.observeAllBudgets()
    val savingsGoals: Flow<List<SavingsGoalEntity>> = savingsGoalDao.observeAllSavingsGoals()

    val totalWalletBalanceMinor: Flow<Long> = wallets.map { list ->
        list.sumOf { it.balanceMinor }
    }

    val foundationOverview: Flow<FoundationOverview> = combine(
        combine(
            transactionDao.observeTransactionCount(),
            transactionDao.observeTotalIncomeRupees(),
            transactionDao.observeTotalExpenseRupees()
        ) { txCount, incomeRupees, expenseRupees ->
            Triple(txCount, incomeRupees, expenseRupees)
        },
        wallets,
        budgetDao.observeBudgetCount(),
        savingsGoalDao.observeSavingsGoalCount(),
        combine(
            pocketMoneyDao?.observeTotalPocketMoneyBalanceRupees() ?: kotlinx.coroutines.flow.flowOf(0L),
            pocketMoneyDao?.observeTotalSpentRupees() ?: kotlinx.coroutines.flow.flowOf(0L)
        ) { pmBalanceRupees, pmSpentRupees ->
            pmBalanceRupees to pmSpentRupees
        }
    ) { txTriple, walletList, budgetCount, goalCount, pmPair ->
        FoundationOverview(
            transactionCount = txTriple.first,
            walletCount = walletList.size,
            activeWalletCount = walletList.count { it.isActive },
            totalWalletBalanceMinor = walletList.sumOf { it.balanceMinor },
            availableBalanceRupees = SavingsCalculator.computeAvailableBalanceRupees(walletList),
            savingsBalanceRupees = SavingsCalculator.computeTotalSavingsRupees(walletList),
            pocketMoneyBalanceRupees = pmPair.first.coerceAtLeast(0L),
            totalIncomeRupees = txTriple.second,
            totalExpenseRupees = txTriple.third + pmPair.second.coerceAtLeast(0L),
            budgetCount = budgetCount,
            savingsGoalCount = goalCount
        )
    }

    fun observeWalletById(walletId: Long): Flow<WalletEntity?> =
        walletDao.observeWalletById(walletId)

    fun observeTransactionCountForWallet(walletId: Long): Flow<Int> =
        combine(
            transactionDao.observeTransactionCountForWallet(walletId),
            savingsDao?.observeActivityCountForWallet(walletId) ?: kotlinx.coroutines.flow.flowOf(0),
            pocketMoneyDao?.observeActivityCountForWallet(walletId) ?: kotlinx.coroutines.flow.flowOf(0)
        ) { txCount, savingsActivityCount, pocketMoneyActivityCount ->
            txCount + savingsActivityCount + pocketMoneyActivityCount
        }

    suspend fun createWallet(
        name: String,
        walletType: WalletType,
        openingBalanceMinor: Long,
        icon: WalletIcon,
        color: WalletColor,
        isActive: Boolean = true,
        explicitId: Long = 0L
    ): WalletSaveResult {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return WalletSaveResult.ValidationError("Wallet name cannot be empty.")
        }
        if (trimmedName.length > 40) {
            return WalletSaveResult.ValidationError("Wallet name must be 40 characters or fewer.")
        }
        if (openingBalanceMinor < 0L) {
            return WalletSaveResult.ValidationError("Opening balance cannot be negative.")
        }
        if (openingBalanceMinor > CurrencyFormatter.MAX_RUPEES * 100L) {
            return WalletSaveResult.ValidationError("Opening balance exceeds supported ledger limit.")
        }
        if (explicitId < 0L) {
            return WalletSaveResult.ValidationError("Invalid wallet identifier.")
        }
        if (explicitId != 0L && walletDao.getWalletById(explicitId) != null) {
            return WalletSaveResult.DuplicateIdError(explicitId)
        }

        val entity = WalletEntity(
            id = explicitId,
            name = trimmedName,
            walletType = walletType,
            openingBalanceMinor = openingBalanceMinor,
            balanceMinor = openingBalanceMinor,
            icon = icon,
            color = color,
            createdAtMillis = System.currentTimeMillis(),
            isActive = isActive
        )

        return try {
            val insertedId = walletDao.insertWallet(entity)
            WalletSaveResult.Success(insertedId)
        } catch (_: Exception) {
            if (explicitId != 0L) {
                WalletSaveResult.DuplicateIdError(explicitId)
            } else {
                WalletSaveResult.ValidationError("Unable to save wallet. Please try again.")
            }
        }
    }

    suspend fun updateWallet(
        walletId: Long,
        name: String,
        walletType: WalletType,
        openingBalanceMinor: Long,
        icon: WalletIcon,
        color: WalletColor,
        isActive: Boolean
    ): WalletSaveResult {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return WalletSaveResult.ValidationError("Wallet name cannot be empty.")
        }
        if (trimmedName.length > 40) {
            return WalletSaveResult.ValidationError("Wallet name must be 40 characters or fewer.")
        }
        if (openingBalanceMinor < 0L) {
            return WalletSaveResult.ValidationError("Opening balance cannot be negative.")
        }
        if (openingBalanceMinor > CurrencyFormatter.MAX_RUPEES * 100L) {
            return WalletSaveResult.ValidationError("Opening balance exceeds supported ledger limit.")
        }

        val existing = walletDao.getWalletById(walletId) ?: return WalletSaveResult.NotFound
        val openingDelta = openingBalanceMinor - existing.openingBalanceMinor
        val updatedCurrentBalance = existing.balanceMinor + openingDelta

        val updatedEntity = existing.copy(
            name = trimmedName,
            walletType = walletType,
            openingBalanceMinor = openingBalanceMinor,
            balanceMinor = updatedCurrentBalance,
            icon = icon,
            color = color,
            isActive = isActive
        )
        walletDao.updateWallet(updatedEntity)
        return WalletSaveResult.Success(walletId)
    }

    suspend fun setWalletActive(walletId: Long, isActive: Boolean): Boolean {
        return walletDao.setWalletActive(walletId, isActive) > 0
    }

    suspend fun deleteWalletSafely(walletId: Long): WalletDeleteResult {
        walletDao.getWalletById(walletId) ?: return WalletDeleteResult.NotFound
        val linkedTransactions = transactionDao.countTransactionsForWallet(walletId)
        val linkedSavingsActivities = savingsDao?.countActivitiesForWallet(walletId) ?: 0
        val linkedPocketMoneyActivities = pocketMoneyDao?.countActivitiesForWallet(walletId) ?: 0
        val totalLinked = linkedTransactions + linkedSavingsActivities + linkedPocketMoneyActivities
        if (totalLinked > 0) {
            return WalletDeleteResult.BlockedHasRecords(totalLinked)
        }
        val deletedRows = walletDao.deleteWalletById(walletId)
        return if (deletedRows > 0) WalletDeleteResult.Success else WalletDeleteResult.NotFound
    }

    suspend fun saveBudget(budget: BudgetEntity): Long =
        budgetDao.insertBudget(budget)

    suspend fun saveSavingsGoal(goal: SavingsGoalEntity): Long =
        savingsGoalDao.insertSavingsGoal(goal)
}
