package com.hisabkitab.app.utilities

import com.hisabkitab.app.database.dao.PocketMoneyDao
import com.hisabkitab.app.database.dao.TransactionDao
import com.hisabkitab.app.database.dao.WalletDao
import com.hisabkitab.app.models.PocketMoneyAccountEntity
import com.hisabkitab.app.models.PocketMoneyActivityEntity
import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

enum class PocketMoneyEventKind(val label: String) {
    ALLOCATION("Allocation"),
    SPENDING("Spending"),
    INTERNAL_TRANSFER("Internal Transfer"),
    RETURN_UNUSED("Returned Unused")
}

data class PocketMoneyEventRecord(
    val id: Long,
    val kind: PocketMoneyEventKind,
    val amountRupees: Long,
    val subWalletName: String,
    val categoryName: String,
    val dateMillis: Long,
    val description: String?,
    val categoryId: Long? = null,
    val sourceWalletId: Long? = null,
    val isReversal: Boolean = false
)

data class PocketMoneySubWalletBreakdown(
    val id: Long,
    val name: String,
    val allocatedRupees: Long,
    val spentRupees: Long,
    val remainingRupees: Long,
    val isMain: Boolean = false,
    val isActive: Boolean = true,
    val defaultKey: String? = null
)

data class PocketMoneyMonthlyComparison(
    val monthKey: String,
    val monthLabel: String,
    val allocatedRupees: Long,
    val spentRupees: Long,
    val returnedRupees: Long
)

data class PocketMoneyLedgerSnapshot(
    val isModuleImplemented: Boolean = false,
    val totalAllocatedRupees: Long = 0L,
    val totalSpentRupees: Long = 0L,
    val totalReturnedRupees: Long = 0L,
    val remainingBalanceRupees: Long = 0L,
    val subWallets: List<PocketMoneySubWalletBreakdown> = emptyList(),
    val events: List<PocketMoneyEventRecord> = emptyList(),
    val mainBalanceRupees: Long = 0L,
    val includeSpendingInGlobalExpenses: Boolean = false
) {
    val hasAnyRecords: Boolean
        get() = totalAllocatedRupees > 0L ||
            totalSpentRupees > 0L ||
            totalReturnedRupees > 0L ||
            remainingBalanceRupees != 0L ||
            subWallets.isNotEmpty() ||
            events.isNotEmpty()
}

interface PocketMoneyLedgerProvider {
    fun observePocketMoneySnapshot(): Flow<PocketMoneyLedgerSnapshot>
    suspend fun getPocketMoneySnapshotOnce(): PocketMoneyLedgerSnapshot
}

class RoomPocketMoneyLedgerProvider(
    private val transactionDao: TransactionDao,
    private val walletDao: WalletDao,
    private val pocketMoneyDao: PocketMoneyDao? = null
) : PocketMoneyLedgerProvider {

    override fun observePocketMoneySnapshot(): Flow<PocketMoneyLedgerSnapshot> {
        val pmAccountFlow = pocketMoneyDao?.observeAccount() ?: flowOf(null)
        val pmSubsFlow = pocketMoneyDao?.observeAllSubWallets() ?: flowOf(emptyList())
        val pmActivitiesFlow = pocketMoneyDao?.observeAllActivities() ?: flowOf(emptyList())

        return combine(
            transactionDao.observeAllTransactions(),
            walletDao.observeAllWallets(),
            pmAccountFlow,
            pmSubsFlow,
            pmActivitiesFlow
        ) { transactions, wallets, account, subWallets, activities ->
            buildCombinedSnapshot(
                transactions = transactions,
                wallets = wallets,
                account = account,
                subWallets = subWallets,
                activities = activities
            )
        }
    }

    override suspend fun getPocketMoneySnapshotOnce(): PocketMoneyLedgerSnapshot {
        val transactions = transactionDao.getAllActiveTransactionsOnce()
        val wallets = walletDao.getAllWalletsOnce()
        val account = pocketMoneyDao?.getAccount()
        val subWallets = pocketMoneyDao?.getAllSubWalletsOnce().orEmpty()
        val activities = pocketMoneyDao?.getAllActivitiesOnce().orEmpty()
        return buildCombinedSnapshot(
            transactions = transactions,
            wallets = wallets,
            account = account,
            subWallets = subWallets,
            activities = activities
        )
    }

    private fun buildCombinedSnapshot(
        transactions: List<TransactionEntity>,
        wallets: List<WalletEntity>,
        account: PocketMoneyAccountEntity?,
        subWallets: List<PocketMoneySubWalletEntity>,
        activities: List<PocketMoneyActivityEntity>
    ): PocketMoneyLedgerSnapshot {
        val mainBalance = PocketMoneyCalculator.computeMainBalanceRupees(account)
        val subTotal = PocketMoneyCalculator.computeSubWalletsTotalRupees(subWallets)
        val totalRemaining = mainBalance + subTotal
        val hasModuleData = pocketMoneyDao != null && (activities.isNotEmpty() || totalRemaining > 0L)

        if (hasModuleData) {
            return buildFromModuleTables(
                account = account,
                subWallets = subWallets,
                activities = activities
            )
        }

        val legacySnapshot = buildFromLegacyLedger(transactions, wallets)
        if (legacySnapshot.hasAnyRecords) {
            return legacySnapshot
        }

        return PocketMoneyLedgerSnapshot(
            isModuleImplemented = pocketMoneyDao != null,
            includeSpendingInGlobalExpenses = pocketMoneyDao != null
        )
    }

    private fun buildFromModuleTables(
        account: PocketMoneyAccountEntity?,
        subWallets: List<PocketMoneySubWalletEntity>,
        activities: List<PocketMoneyActivityEntity>
    ): PocketMoneyLedgerSnapshot {
        val mainBalance = PocketMoneyCalculator.computeMainBalanceRupees(account)
        val subTotal = PocketMoneyCalculator.computeSubWalletsTotalRupees(subWallets)
        val totalRemaining = mainBalance + subTotal

        val events = activities.map { act ->
            val kind = when (act.activityType) {
                PocketMoneyActivityType.ALLOCATION,
                PocketMoneyActivityType.INCOME_ALLOCATION -> PocketMoneyEventKind.ALLOCATION
                PocketMoneyActivityType.SPENDING -> PocketMoneyEventKind.SPENDING
                PocketMoneyActivityType.TRANSFER_MAIN_TO_SUB,
                PocketMoneyActivityType.TRANSFER_SUB_TO_SUB,
                PocketMoneyActivityType.TRANSFER_SUB_TO_MAIN,
                PocketMoneyActivityType.RETURN_SUB_TO_MAIN -> PocketMoneyEventKind.INTERNAL_TRANSFER
                PocketMoneyActivityType.RETURN_MAIN_TO_AVAILABLE,
                PocketMoneyActivityType.RETURN_SUB_TO_AVAILABLE,
                PocketMoneyActivityType.ALLOCATION_REVERSAL -> PocketMoneyEventKind.RETURN_UNUSED
            }
            val displaySubWallet = when (act.activityType) {
                PocketMoneyActivityType.ALLOCATION,
                PocketMoneyActivityType.INCOME_ALLOCATION -> act.targetSubWalletName ?: "Main Pocket Money"
                PocketMoneyActivityType.TRANSFER_MAIN_TO_SUB,
                PocketMoneyActivityType.TRANSFER_SUB_TO_SUB ->
                    "${act.subWalletName ?: "Main Pocket Money"} → ${act.targetSubWalletName ?: "Sub-Wallet"}"
                PocketMoneyActivityType.TRANSFER_SUB_TO_MAIN ->
                    "${act.subWalletName ?: "Sub-Wallet"} → Main Pocket Money"
                else -> act.subWalletName ?: "Main Pocket Money"
            }
            val displayCategory = when (act.activityType) {
                PocketMoneyActivityType.SPENDING -> act.categoryName ?: "Pocket Money Expense"
                else -> act.activityType.label
            }
            PocketMoneyEventRecord(
                id = act.id,
                kind = kind,
                amountRupees = act.amountRupees,
                subWalletName = displaySubWallet,
                categoryName = displayCategory,
                dateMillis = act.activityDateMillis,
                description = act.description,
                categoryId = act.categoryId,
                sourceWalletId = act.sourceWalletId,
                isReversal = act.activityType == PocketMoneyActivityType.ALLOCATION_REVERSAL
            )
        }.sortedByDescending { it.dateMillis }

        val grossAllocated = activities
            .filter {
                it.activityType == PocketMoneyActivityType.ALLOCATION ||
                    it.activityType == PocketMoneyActivityType.INCOME_ALLOCATION
            }
            .sumOf { it.amountRupees }
        val reversed = activities
            .filter { it.activityType == PocketMoneyActivityType.ALLOCATION_REVERSAL }
            .sumOf { it.amountRupees }
        val totalAllocated = (grossAllocated - reversed).coerceAtLeast(0L)
        val totalSpent = activities
            .filter { it.activityType == PocketMoneyActivityType.SPENDING }
            .sumOf { it.amountRupees }
        val totalReturned = activities
            .filter {
                it.activityType == PocketMoneyActivityType.RETURN_MAIN_TO_AVAILABLE ||
                    it.activityType == PocketMoneyActivityType.RETURN_SUB_TO_AVAILABLE
            }
            .sumOf { it.amountRupees }

        val summaries = PocketMoneyCalculator.computeSubWalletSummaries(
            account = account,
            subWallets = subWallets,
            activities = activities
        )
        val breakdowns = summaries
            .filter { it.allocatedRupees > 0L || it.spentRupees > 0L || it.remainingRupees > 0L }
            .map { s ->
                PocketMoneySubWalletBreakdown(
                    id = s.id,
                    name = s.name,
                    allocatedRupees = s.allocatedRupees,
                    spentRupees = s.spentRupees,
                    remainingRupees = s.remainingRupees,
                    isMain = s.isMain,
                    isActive = s.isActive,
                    defaultKey = s.defaultKey
                )
            }

        return PocketMoneyLedgerSnapshot(
            isModuleImplemented = true,
            totalAllocatedRupees = totalAllocated,
            totalSpentRupees = totalSpent,
            totalReturnedRupees = totalReturned,
            remainingBalanceRupees = totalRemaining,
            subWallets = breakdowns,
            events = events,
            mainBalanceRupees = mainBalance,
            includeSpendingInGlobalExpenses = true
        )
    }

    private fun buildFromLegacyLedger(
        transactions: List<TransactionEntity>,
        wallets: List<WalletEntity>
    ): PocketMoneyLedgerSnapshot {
        val walletNames = wallets.associate { it.id to it.name }
        val pocketMoneyTxs = transactions.filter {
            !it.isDeleted && it.type == TransactionType.POCKET_MONEY
        }
        if (pocketMoneyTxs.isEmpty()) {
            return PocketMoneyLedgerSnapshot(isModuleImplemented = false)
        }

        val events = pocketMoneyTxs.map { tx ->
            val walletName = walletNames[tx.walletId] ?: "Pocket Money"
            val desc = tx.description.orEmpty()
            val cat = tx.categoryName
            val kind = when {
                desc.contains("return", ignoreCase = true) || cat.contains("return", ignoreCase = true) ->
                    PocketMoneyEventKind.RETURN_UNUSED
                desc.contains("transfer", ignoreCase = true) || cat.contains("transfer", ignoreCase = true) ->
                    PocketMoneyEventKind.INTERNAL_TRANSFER
                desc.contains("allocat", ignoreCase = true) || cat.contains("allowance", ignoreCase = true) ->
                    PocketMoneyEventKind.ALLOCATION
                else -> PocketMoneyEventKind.SPENDING
            }
            PocketMoneyEventRecord(
                id = tx.id,
                kind = kind,
                amountRupees = tx.amountRupees,
                subWalletName = walletName,
                categoryName = tx.categoryName,
                dateMillis = tx.transactionDateMillis,
                description = tx.description,
                categoryId = tx.categoryId,
                sourceWalletId = tx.walletId
            )
        }

        val totalAllocated = events
            .filter { it.kind == PocketMoneyEventKind.ALLOCATION }
            .sumOf { it.amountRupees }
        val totalSpent = events
            .filter { it.kind == PocketMoneyEventKind.SPENDING }
            .sumOf { it.amountRupees }
        val totalReturned = events
            .filter { it.kind == PocketMoneyEventKind.RETURN_UNUSED }
            .sumOf { it.amountRupees }

        val subWallets = events
            .groupBy { it.subWalletName }
            .entries
            .mapIndexed { idx, (name, list) ->
                val alloc = list.filter { it.kind == PocketMoneyEventKind.ALLOCATION }.sumOf { it.amountRupees }
                val spent = list.filter { it.kind == PocketMoneyEventKind.SPENDING }.sumOf { it.amountRupees }
                val ret = list.filter { it.kind == PocketMoneyEventKind.RETURN_UNUSED }.sumOf { it.amountRupees }
                PocketMoneySubWalletBreakdown(
                    id = idx.toLong() + 1L,
                    name = name,
                    allocatedRupees = alloc,
                    spentRupees = spent,
                    remainingRupees = (alloc - spent - ret).coerceAtLeast(0L)
                )
            }

        val remaining = (totalAllocated - totalSpent - totalReturned).coerceAtLeast(0L)
        return PocketMoneyLedgerSnapshot(
            isModuleImplemented = true,
            totalAllocatedRupees = totalAllocated,
            totalSpentRupees = totalSpent,
            totalReturnedRupees = totalReturned,
            remainingBalanceRupees = remaining,
            subWallets = subWallets,
            events = events.sortedByDescending { it.dateMillis },
            includeSpendingInGlobalExpenses = false
        )
    }
}
