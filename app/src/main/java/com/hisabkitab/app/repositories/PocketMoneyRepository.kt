package com.hisabkitab.app.repositories

import com.hisabkitab.app.database.DatabaseTransactionRunner
import com.hisabkitab.app.database.dao.CategoryDao
import com.hisabkitab.app.database.dao.PocketMoneyDao
import com.hisabkitab.app.database.dao.WalletDao
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.DefaultPocketMoneySubWallets
import com.hisabkitab.app.models.PocketMoneyAccountEntity
import com.hisabkitab.app.models.PocketMoneyActivityEntity
import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.models.PocketMoneyAllocationMode
import com.hisabkitab.app.models.PocketMoneyCalculationMethod
import com.hisabkitab.app.models.PocketMoneySettingsEntity
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.models.PocketMoneySubWalletIcon
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.PocketMoneyCalculator
import com.hisabkitab.app.utilities.PocketMoneyDashboardSummary
import com.hisabkitab.app.utilities.TransactionBalanceCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.min

sealed interface PocketMoneyActionResult {
    data class Success(val message: String, val activityId: Long? = null) : PocketMoneyActionResult
    data class ValidationError(val message: String) : PocketMoneyActionResult
    data object NotFound : PocketMoneyActionResult
}

sealed interface SubWalletActionResult {
    data class Success(val subWalletId: Long, val message: String) : SubWalletActionResult
    data class ValidationError(val message: String) : SubWalletActionResult
    data object NotFound : SubWalletActionResult
}

sealed interface SubWalletDeleteResult {
    data object Deleted : SubWalletDeleteResult
    data class BlockedHasBalance(val balanceRupees: Long) : SubWalletDeleteResult
    data class ValidationError(val message: String) : SubWalletDeleteResult
    data object NotFound : SubWalletDeleteResult
}

sealed interface SubWalletDeleteDisposition {
    data object BlockIfNonZero : SubWalletDeleteDisposition
    data object TransferToMain : SubWalletDeleteDisposition
    data class ReturnToAvailableWallet(val walletId: Long) : SubWalletDeleteDisposition
}

sealed interface PocketMoneyEndpoint {
    data object Main : PocketMoneyEndpoint
    data class SubWallet(val subWalletId: Long) : PocketMoneyEndpoint
}

sealed interface PocketMoneyReturnTarget {
    data object MainPocketMoney : PocketMoneyReturnTarget
    data class AvailableWallet(val walletId: Long) : PocketMoneyReturnTarget
}

data class PocketMoneyActionPreview(
    val amountRupees: Long,
    val fromLabel: String,
    val toLabel: String,
    val fromBeforeRupees: Long,
    val fromAfterRupees: Long,
    val toBeforeRupees: Long,
    val toAfterRupees: Long,
    val dateMillis: Long,
    val description: String?
)

data class PocketMoneyHistoryFilterCriteria(
    val searchQuery: String = "",
    val activityType: PocketMoneyActivityType? = null,
    val subWalletId: Long? = null,
    val mainOnly: Boolean = false,
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            activityType != null ||
            subWalletId != null ||
            mainOnly ||
            startDateMillis != null ||
            endDateMillis != null

    val activeFilterCount: Int
        get() = listOf(
            searchQuery.isNotBlank(),
            activityType != null,
            subWalletId != null || mainOnly,
            startDateMillis != null || endDateMillis != null
        ).count { it }
}

data class PocketMoneyIncomeSuggestion(
    val transactionId: Long,
    val incomeAmountRupees: Long,
    val sourceWalletId: Long,
    val sourceWalletName: String,
    val suggestedAmountRupees: Long,
    val targetScope: PocketMoneyTargetScope,
    val subWalletId: Long?,
    val subWalletName: String?,
    val calculationSummary: String,
    val transactionDateMillis: Long
)

sealed interface PocketMoneyIncomeOutcome {
    data object None : PocketMoneyIncomeOutcome
    data object AlreadyAllocated : PocketMoneyIncomeOutcome
    data class Allocated(
        val amountRupees: Long,
        val targetLabel: String,
        val activityId: Long
    ) : PocketMoneyIncomeOutcome
    data class NeedsConfirmation(val suggestion: PocketMoneyIncomeSuggestion) : PocketMoneyIncomeOutcome
    data class SkippedWithReason(val reason: String) : PocketMoneyIncomeOutcome
}

class PocketMoneyRepository(
    private val pocketMoneyDao: PocketMoneyDao,
    private val walletDao: WalletDao,
    private val categoryDao: CategoryDao,
    private val transactionRunner: DatabaseTransactionRunner,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : IncomeAllocationCoordinator {

    private val operationMutex = Mutex()
    private var transactionLookup: (suspend (Long) -> TransactionEntity?)? = null

    fun attachTransactionLookup(lookup: suspend (Long) -> TransactionEntity?) {
        transactionLookup = lookup
    }

    val account: Flow<PocketMoneyAccountEntity> = pocketMoneyDao.observeAccount()
        .map { it ?: PocketMoneyAccountEntity() }

    val subWallets: Flow<List<PocketMoneySubWalletEntity>> = pocketMoneyDao.observeAllSubWallets()

    val activeSubWallets: Flow<List<PocketMoneySubWalletEntity>> = subWallets
        .map { list -> list.filter { it.isActive } }

    val settings: Flow<PocketMoneySettingsEntity> = pocketMoneyDao.observeSettings()
        .map { it ?: PocketMoneySettingsEntity() }

    val allActivities: Flow<List<PocketMoneyActivityEntity>> = pocketMoneyDao.observeAllActivities()

    val availableWallets: Flow<List<WalletEntity>> = walletDao.observeAllWallets()
        .map { wallets -> wallets.filter { it.isActive && it.walletType != WalletType.SAVINGS_WALLET } }

    val expenseCategories: Flow<List<CategoryEntity>> =
        categoryDao.observeCategoriesByType(TransactionType.EXPENSE)

    val activeExpenseCategories: Flow<List<CategoryEntity>> =
        categoryDao.observeActiveCategoriesByType(TransactionType.EXPENSE)

    val dashboardSummary: Flow<PocketMoneyDashboardSummary> = combine(
        account,
        subWallets,
        allActivities
    ) { acc, subs, acts ->
        PocketMoneyCalculator.computeDashboardSummary(
            account = acc,
            subWallets = subs,
            activities = acts,
            referenceMillis = clock()
        )
    }

    fun observeRecentActivities(limit: Int = 8): Flow<List<PocketMoneyActivityEntity>> =
        pocketMoneyDao.observeRecentActivities(limit)

    fun observeFilteredActivities(
        criteria: PocketMoneyHistoryFilterCriteria
    ): Flow<List<PocketMoneyActivityEntity>> = allActivities.map { list ->
        PocketMoneyCalculator.filterActivities(
            activities = list,
            searchQuery = criteria.searchQuery,
            activityType = criteria.activityType,
            subWalletId = criteria.subWalletId,
            mainOnly = criteria.mainOnly,
            startDateMillis = criteria.startDateMillis,
            endDateMillis = criteria.endDateMillis
        )
    }

    suspend fun ensureInitialized() {
        transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
        }
    }

    private suspend fun ensureInitializedInTransaction(): PocketMoneyAccountEntity {
        val now = clock()
        val existingAccount = pocketMoneyDao.getAccount()
        val account = if (existingAccount == null) {
            val fresh = PocketMoneyAccountEntity(
                id = PocketMoneyAccountEntity.SINGLETON_ID,
                mainBalanceRupees = 0L,
                updatedAtMillis = now
            )
            pocketMoneyDao.upsertAccount(fresh)
            fresh
        } else {
            existingAccount
        }

        if (pocketMoneyDao.getSettings() == null) {
            pocketMoneyDao.upsertSettings(
                PocketMoneySettingsEntity(
                    id = PocketMoneySettingsEntity.SINGLETON_ID,
                    updatedAtMillis = now
                )
            )
        }

        if (pocketMoneyDao.getAllSubWalletsOnce().isEmpty()) {
            pocketMoneyDao.insertSubWalletsIgnore(
                DefaultPocketMoneySubWallets.predefined.map {
                    it.copy(createdAtMillis = now, updatedAtMillis = now)
                }
            )
        }
        return account
    }

    suspend fun setPreferredLanguage(language: ReportLanguage) {
        transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
            val current = pocketMoneyDao.getSettings() ?: PocketMoneySettingsEntity()
            pocketMoneyDao.upsertSettings(
                current.copy(
                    id = PocketMoneySettingsEntity.SINGLETON_ID,
                    preferredLanguage = language,
                    updatedAtMillis = clock()
                )
            )
        }
    }

    suspend fun updateAutoAllocationSettings(
        autoAllocationEnabled: Boolean,
        allocationMode: PocketMoneyAllocationMode,
        calculationMethod: PocketMoneyCalculationMethod,
        fixedAmountRupees: Long,
        percentage: Int,
        defaultTargetScope: PocketMoneyTargetScope,
        defaultSubWalletId: Long?
    ): PocketMoneyActionResult {
        if (calculationMethod == PocketMoneyCalculationMethod.FIXED_AMOUNT && fixedAmountRupees <= 0L) {
            return PocketMoneyActionResult.ValidationError("Fixed pocket money amount must be greater than zero.")
        }
        if (calculationMethod == PocketMoneyCalculationMethod.PERCENTAGE && percentage !in 1..100) {
            return PocketMoneyActionResult.ValidationError("Percentage must be between 1% and 100%.")
        }

        return transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
            var resolvedSubId: Long? = null
            if (defaultTargetScope == PocketMoneyTargetScope.SUB_WALLET) {
                val sub = defaultSubWalletId?.let { pocketMoneyDao.getSubWalletById(it) }
                    ?: return@runInTransaction PocketMoneyActionResult.ValidationError(
                        "Please select a default Pocket Money sub-wallet."
                    )
                if (!sub.isActive) {
                    return@runInTransaction PocketMoneyActionResult.ValidationError(
                        "Default sub-wallet must be active."
                    )
                }
                resolvedSubId = sub.id
            }

            val current = pocketMoneyDao.getSettings() ?: PocketMoneySettingsEntity()
            pocketMoneyDao.upsertSettings(
                current.copy(
                    id = PocketMoneySettingsEntity.SINGLETON_ID,
                    autoAllocationEnabled = autoAllocationEnabled,
                    allocationMode = allocationMode,
                    calculationMethod = calculationMethod,
                    fixedAmountRupees = fixedAmountRupees.coerceAtLeast(1L),
                    percentage = percentage.coerceIn(1, 100),
                    defaultTargetScope = defaultTargetScope,
                    defaultSubWalletId = resolvedSubId,
                    updatedAtMillis = clock()
                )
            )
            PocketMoneyActionResult.Success("Pocket Money auto-allocation rules saved.")
        }
    }

    suspend fun buildAllocationPreview(
        sourceWalletId: Long?,
        amountRupees: Long,
        targetScope: PocketMoneyTargetScope,
        targetSubWalletId: Long?,
        dateMillis: Long,
        description: String?
    ): Result<PocketMoneyActionPreview> {
        if (amountRupees <= 0L) {
            return Result.failure(IllegalArgumentException("Allocation amount must be greater than zero."))
        }
        if (sourceWalletId == null || sourceWalletId <= 0L) {
            return Result.failure(IllegalArgumentException("Select a source wallet."))
        }
        val sourceWallet = walletDao.getWalletById(sourceWalletId)
            ?: return Result.failure(IllegalArgumentException("Source wallet was not found."))
        if (!sourceWallet.isActive || sourceWallet.walletType == WalletType.SAVINGS_WALLET) {
            return Result.failure(IllegalArgumentException("Select an active spending wallet as source."))
        }
        val sourceBalance = TransactionBalanceCalculator.minorToRupees(sourceWallet.balanceMinor)
        if (amountRupees > sourceBalance) {
            return Result.failure(
                IllegalArgumentException("Insufficient balance in ${sourceWallet.name}. Available: Rs. $sourceBalance.")
            )
        }

        val account = pocketMoneyDao.getAccount() ?: PocketMoneyAccountEntity()
        val targetSub = if (targetScope == PocketMoneyTargetScope.SUB_WALLET) {
            val found = targetSubWalletId?.let { pocketMoneyDao.getSubWalletById(it) }
                ?: return Result.failure(IllegalArgumentException("Select an active sub-wallet."))
            if (!found.isActive) {
                return Result.failure(IllegalArgumentException("${found.name} is inactive."))
            }
            found
        } else {
            null
        }

        val toBefore = targetSub?.balanceRupees ?: account.mainBalanceRupees
        val toLabel = targetSub?.name ?: "Main Pocket Money"
        return Result.success(
            PocketMoneyActionPreview(
                amountRupees = amountRupees,
                fromLabel = sourceWallet.name,
                toLabel = toLabel,
                fromBeforeRupees = sourceBalance,
                fromAfterRupees = sourceBalance - amountRupees,
                toBeforeRupees = toBefore,
                toAfterRupees = toBefore + amountRupees,
                dateMillis = DateTimeFormatter.startOfDayLocal(dateMillis),
                description = description?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
    }

    suspend fun allocateFromAvailableWallet(
        sourceWalletId: Long?,
        amountRupees: Long,
        targetScope: PocketMoneyTargetScope = PocketMoneyTargetScope.MAIN,
        targetSubWalletId: Long? = null,
        dateMillis: Long = clock(),
        description: String? = null
    ): PocketMoneyActionResult = operationMutex.withLock {
        if (amountRupees <= 0L) {
            return@withLock PocketMoneyActionResult.ValidationError("Allocation amount must be greater than zero.")
        }
        if (sourceWalletId == null || sourceWalletId <= 0L) {
            return@withLock PocketMoneyActionResult.ValidationError("Please select a source wallet.")
        }

        transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
            val now = clock()
            val sourceWallet = walletDao.getWalletById(sourceWalletId)
                ?: return@runInTransaction PocketMoneyActionResult.ValidationError("Source wallet was not found.")
            if (!sourceWallet.isActive) {
                return@runInTransaction PocketMoneyActionResult.ValidationError("Selected source wallet is inactive.")
            }
            if (sourceWallet.walletType == WalletType.SAVINGS_WALLET) {
                return@runInTransaction PocketMoneyActionResult.ValidationError(
                    "Allocate Pocket Money from an Available spending wallet, not a Savings wallet."
                )
            }

            val availableRupees = TransactionBalanceCalculator.minorToRupees(sourceWallet.balanceMinor)
            if (amountRupees > availableRupees) {
                return@runInTransaction PocketMoneyActionResult.ValidationError(
                    "Insufficient balance in ${sourceWallet.name}. Available: Rs. $availableRupees."
                )
            }

            val targetSub = if (targetScope == PocketMoneyTargetScope.SUB_WALLET) {
                val sub = targetSubWalletId?.let { pocketMoneyDao.getSubWalletById(it) }
                    ?: return@runInTransaction PocketMoneyActionResult.ValidationError("Selected sub-wallet was not found.")
                if (!sub.isActive) {
                    return@runInTransaction PocketMoneyActionResult.ValidationError("Selected sub-wallet is inactive.")
                }
                sub
            } else {
                null
            }

            val deltaMinor = TransactionBalanceCalculator.rupeesToMinorDelta(amountRupees)
            walletDao.adjustBalanceMinor(sourceWallet.id, -deltaMinor)

            if (targetSub != null) {
                pocketMoneyDao.adjustSubWalletBalanceRupees(targetSub.id, amountRupees, now)
            } else {
                pocketMoneyDao.adjustMainBalanceRupees(amountRupees, now)
            }

            val targetLabel = targetSub?.name ?: "Main Pocket Money"
            val activityId = pocketMoneyDao.insertActivity(
                PocketMoneyActivityEntity(
                    activityType = PocketMoneyActivityType.ALLOCATION,
                    amountRupees = amountRupees,
                    sourceWalletId = sourceWallet.id,
                    sourceWalletName = sourceWallet.name,
                    subWalletId = null,
                    subWalletName = "Main Pocket Money",
                    targetSubWalletId = targetSub?.id,
                    targetSubWalletName = targetLabel,
                    categoryId = null,
                    categoryName = null,
                    sourceTransactionId = null,
                    activityDateMillis = DateTimeFormatter.startOfDayLocal(dateMillis),
                    description = description?.trim()?.takeIf { it.isNotEmpty() },
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            PocketMoneyActionResult.Success(
                message = "Allocated Rs. $amountRupees from ${sourceWallet.name} to $targetLabel.",
                activityId = activityId
            )
        }
    }

    suspend fun evaluateIncomeAllocation(transactionId: Long): PocketMoneyIncomeOutcome {
        return transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
            val settings = pocketMoneyDao.getSettings() ?: return@runInTransaction PocketMoneyIncomeOutcome.None
            if (!settings.autoAllocationEnabled) return@runInTransaction PocketMoneyIncomeOutcome.None

            val tx = transactionLookup?.invoke(transactionId) ?: return@runInTransaction PocketMoneyIncomeOutcome.None
            if (tx.isDeleted || tx.type != TransactionType.INCOME) {
                return@runInTransaction PocketMoneyIncomeOutcome.None
            }

            if (pocketMoneyDao.getIncomeAllocationForTransaction(transactionId) != null) {
                return@runInTransaction PocketMoneyIncomeOutcome.AlreadyAllocated
            }

            val sourceWallet = walletDao.getWalletById(tx.walletId)
                ?: return@runInTransaction PocketMoneyIncomeOutcome.None
            if (!sourceWallet.isActive || sourceWallet.walletType == WalletType.SAVINGS_WALLET) {
                return@runInTransaction PocketMoneyIncomeOutcome.None
            }

            val availableSourceRupees = TransactionBalanceCalculator.minorToRupees(sourceWallet.balanceMinor)
            val allocationRupees = PocketMoneyCalculator.computeAutoAllocationAmountRupees(
                incomeRupees = tx.amountRupees,
                availableSourceWalletRupees = availableSourceRupees,
                settings = settings
            )
            if (allocationRupees <= 0L) {
                return@runInTransaction PocketMoneyIncomeOutcome.SkippedWithReason(
                    "Calculated Pocket Money allocation was Rs. 0 or exceeded available wallet balance."
                )
            }

            val resolvedSub = if (settings.defaultTargetScope == PocketMoneyTargetScope.SUB_WALLET && settings.defaultSubWalletId != null) {
                pocketMoneyDao.getSubWalletById(settings.defaultSubWalletId)?.takeIf { it.isActive }
            } else {
                null
            }
            val resolvedScope = if (resolvedSub != null) PocketMoneyTargetScope.SUB_WALLET else PocketMoneyTargetScope.MAIN

            val calcLabel = when (settings.calculationMethod) {
                PocketMoneyCalculationMethod.FIXED_AMOUNT -> "Fixed amount (Rs. ${settings.fixedAmountRupees})"
                PocketMoneyCalculationMethod.PERCENTAGE -> "${settings.percentage}% of income"
            }

            if (settings.allocationMode == PocketMoneyAllocationMode.CONFIRMATION) {
                return@runInTransaction PocketMoneyIncomeOutcome.NeedsConfirmation(
                    PocketMoneyIncomeSuggestion(
                        transactionId = tx.id,
                        incomeAmountRupees = tx.amountRupees,
                        sourceWalletId = sourceWallet.id,
                        sourceWalletName = sourceWallet.name,
                        suggestedAmountRupees = allocationRupees,
                        targetScope = resolvedScope,
                        subWalletId = resolvedSub?.id,
                        subWalletName = resolvedSub?.name,
                        calculationSummary = calcLabel,
                        transactionDateMillis = tx.transactionDateMillis
                    )
                )
            }

            executeIncomeAllocationInTransaction(
                tx = tx,
                sourceWallet = sourceWallet,
                amountRupees = allocationRupees,
                targetSubWallet = resolvedSub,
                description = "Automatic Pocket Money allocation ($calcLabel)"
            )
        }
    }

    suspend fun confirmIncomeAllocation(
        suggestion: PocketMoneyIncomeSuggestion
    ): PocketMoneyIncomeOutcome = operationMutex.withLock {
        transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
            if (pocketMoneyDao.getIncomeAllocationForTransaction(suggestion.transactionId) != null) {
                return@runInTransaction PocketMoneyIncomeOutcome.AlreadyAllocated
            }
            val sourceWallet = walletDao.getWalletById(suggestion.sourceWalletId)
                ?: return@runInTransaction PocketMoneyIncomeOutcome.SkippedWithReason("Source wallet was not found.")
            if (!sourceWallet.isActive) {
                return@runInTransaction PocketMoneyIncomeOutcome.SkippedWithReason("Source wallet is inactive.")
            }

            val availableSourceRupees = TransactionBalanceCalculator.minorToRupees(sourceWallet.balanceMinor)
            val safeAmount = min(suggestion.suggestedAmountRupees, availableSourceRupees)
            if (safeAmount <= 0L) {
                return@runInTransaction PocketMoneyIncomeOutcome.SkippedWithReason("Insufficient balance in ${sourceWallet.name}.")
            }

            val targetSub = suggestion.subWalletId?.let { id ->
                pocketMoneyDao.getSubWalletById(id)?.takeIf { it.isActive }
            }

            val txStub = TransactionEntity(
                id = suggestion.transactionId,
                type = TransactionType.INCOME,
                amountRupees = suggestion.incomeAmountRupees,
                walletId = sourceWallet.id,
                categoryName = "Income",
                transactionDateMillis = suggestion.transactionDateMillis
            )
            executeIncomeAllocationInTransaction(
                tx = txStub,
                sourceWallet = sourceWallet,
                amountRupees = safeAmount,
                targetSubWallet = targetSub,
                description = "Confirmed Pocket Money allocation (${suggestion.calculationSummary})"
            )
        }
    }

    private suspend fun executeIncomeAllocationInTransaction(
        tx: TransactionEntity,
        sourceWallet: WalletEntity,
        amountRupees: Long,
        targetSubWallet: PocketMoneySubWalletEntity?,
        description: String
    ): PocketMoneyIncomeOutcome {
        val now = clock()
        val deltaMinor = TransactionBalanceCalculator.rupeesToMinorDelta(amountRupees)
        walletDao.adjustBalanceMinor(sourceWallet.id, -deltaMinor)

        if (targetSubWallet != null) {
            pocketMoneyDao.adjustSubWalletBalanceRupees(targetSubWallet.id, amountRupees, now)
        } else {
            pocketMoneyDao.adjustMainBalanceRupees(amountRupees, now)
        }

        val targetLabel = targetSubWallet?.name ?: "Main Pocket Money"
        val activityId = pocketMoneyDao.insertActivity(
            PocketMoneyActivityEntity(
                activityType = PocketMoneyActivityType.INCOME_ALLOCATION,
                amountRupees = amountRupees,
                sourceWalletId = sourceWallet.id,
                sourceWalletName = sourceWallet.name,
                subWalletId = null,
                subWalletName = "Main Pocket Money",
                targetSubWalletId = targetSubWallet?.id,
                targetSubWalletName = targetLabel,
                categoryId = null,
                categoryName = null,
                sourceTransactionId = tx.id,
                activityDateMillis = DateTimeFormatter.startOfDayLocal(tx.transactionDateMillis),
                description = description,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        return PocketMoneyIncomeOutcome.Allocated(
            amountRupees = amountRupees,
            targetLabel = targetLabel,
            activityId = activityId
        )
    }

    override suspend fun handleIncomeDeletedInTransaction(transaction: TransactionEntity) {
        if (transaction.type != TransactionType.INCOME) return
        val net = getNetActiveIncomeAllocation(transaction.id) ?: return
        if (net.remainingAllocatedRupees <= 0L) return
        reverseIncomeAllocationSafelyInTransaction(
            allocation = net.originalAllocation,
            requestedReversalRupees = net.remainingAllocatedRupees,
            reason = "Linked income deleted"
        )
    }

    override suspend fun handleIncomeEditedInTransaction(
        original: TransactionEntity,
        updated: TransactionEntity
    ) {
        if (original.type != TransactionType.INCOME) return
        val net = getNetActiveIncomeAllocation(original.id) ?: return
        if (net.remainingAllocatedRupees <= 0L) return

        val shouldReverseAll = updated.type != TransactionType.INCOME || updated.walletId != original.walletId
        if (shouldReverseAll) {
            reverseIncomeAllocationSafelyInTransaction(
                allocation = net.originalAllocation,
                requestedReversalRupees = net.remainingAllocatedRupees,
                reason = "Linked income modified"
            )
            return
        }

        if (updated.amountRupees < original.amountRupees) {
            val settings = pocketMoneyDao.getSettings() ?: PocketMoneySettingsEntity()
            val expectedForUpdated = when (settings.calculationMethod) {
                PocketMoneyCalculationMethod.FIXED_AMOUNT ->
                    min(net.originalAllocation.amountRupees, updated.amountRupees)
                PocketMoneyCalculationMethod.PERCENTAGE ->
                    (updated.amountRupees * settings.percentage.coerceIn(0, 100)) / 100L
            }.coerceAtLeast(0L)

            val excess = (net.remainingAllocatedRupees - expectedForUpdated).coerceAtLeast(0L)
            if (excess > 0L) {
                reverseIncomeAllocationSafelyInTransaction(
                    allocation = net.originalAllocation,
                    requestedReversalRupees = excess,
                    reason = "Linked income amount reduced"
                )
            }
        }
    }

    private data class NetIncomeAllocation(
        val originalAllocation: PocketMoneyActivityEntity,
        val remainingAllocatedRupees: Long
    )

    private suspend fun getNetActiveIncomeAllocation(transactionId: Long): NetIncomeAllocation? {
        val original = pocketMoneyDao.getIncomeAllocationForTransaction(transactionId) ?: return null
        val alreadyReversed = pocketMoneyDao.getAllocationReversalsForTransaction(transactionId)
            .sumOf { it.amountRupees }
        val remaining = (original.amountRupees - alreadyReversed).coerceAtLeast(0L)
        return NetIncomeAllocation(original, remaining)
    }

    private suspend fun reverseIncomeAllocationSafelyInTransaction(
        allocation: PocketMoneyActivityEntity,
        requestedReversalRupees: Long,
        reason: String
    ) {
        val sourceWalletId = allocation.sourceWalletId ?: return
        val now = clock()
        ensureInitializedInTransaction()

        val targetSub = allocation.targetSubWalletId?.let { pocketMoneyDao.getSubWalletById(it) }
        val account = pocketMoneyDao.getAccount() ?: PocketMoneyAccountEntity()

        // Reverse from original target sub-wallet first if present, else from Main Pocket Money
        var remainingToReverse = requestedReversalRupees
        var reversedFromSub = 0L
        if (targetSub != null && targetSub.balanceRupees > 0L) {
            reversedFromSub = min(remainingToReverse, targetSub.balanceRupees)
            if (reversedFromSub > 0L) {
                pocketMoneyDao.adjustSubWalletBalanceRupees(targetSub.id, -reversedFromSub, now)
                remainingToReverse -= reversedFromSub
            }
        }

        var reversedFromMain = 0L
        if (remainingToReverse > 0L && account.mainBalanceRupees > 0L) {
            reversedFromMain = min(remainingToReverse, account.mainBalanceRupees)
            if (reversedFromMain > 0L) {
                pocketMoneyDao.adjustMainBalanceRupees(-reversedFromMain, now)
            }
        }

        val totalReversed = reversedFromSub + reversedFromMain
        if (totalReversed <= 0L) return

        walletDao.adjustBalanceMinor(
            walletId = sourceWalletId,
            deltaMinor = TransactionBalanceCalculator.rupeesToMinorDelta(totalReversed)
        )

        pocketMoneyDao.insertActivity(
            PocketMoneyActivityEntity(
                activityType = PocketMoneyActivityType.ALLOCATION_REVERSAL,
                amountRupees = totalReversed,
                sourceWalletId = sourceWalletId,
                sourceWalletName = allocation.sourceWalletName,
                subWalletId = if (reversedFromSub > 0L) targetSub?.id else null,
                subWalletName = if (reversedFromSub > 0L) targetSub?.name else "Main Pocket Money",
                targetSubWalletId = null,
                targetSubWalletName = allocation.sourceWalletName,
                categoryId = null,
                categoryName = null,
                sourceTransactionId = allocation.sourceTransactionId,
                activityDateMillis = DateTimeFormatter.startOfDayLocal(now),
                description = reason,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun createSubWallet(
        name: String,
        icon: PocketMoneySubWalletIcon,
        color: WalletColor,
        isActive: Boolean = true
    ): SubWalletActionResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return SubWalletActionResult.ValidationError("Sub-wallet name cannot be empty.")
        }
        if (trimmed.length > 40) {
            return SubWalletActionResult.ValidationError("Sub-wallet name must be 40 characters or fewer.")
        }

        return transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
            if (trimmed.equals("Main Pocket Money", ignoreCase = true)) {
                return@runInTransaction SubWalletActionResult.ValidationError(
                    "\"Main Pocket Money\" is reserved."
                )
            }
            if (pocketMoneyDao.getSubWalletByName(trimmed) != null) {
                return@runInTransaction SubWalletActionResult.ValidationError(
                    "A sub-wallet named \"$trimmed\" already exists."
                )
            }

            val allExisting = pocketMoneyDao.getAllSubWalletsOnce()
            val nextSort = (allExisting.maxOfOrNull { it.sortOrder } ?: 5) + 1
            val now = clock()
            val newId = pocketMoneyDao.insertSubWallet(
                PocketMoneySubWalletEntity(
                    name = trimmed,
                    isDefault = false,
                    defaultKey = null,
                    balanceRupees = 0L,
                    icon = icon,
                    color = color,
                    isActive = isActive,
                    sortOrder = nextSort,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            SubWalletActionResult.Success(newId, "Created sub-wallet \"$trimmed\".")
        }
    }

    suspend fun updateSubWallet(
        subWalletId: Long,
        name: String,
        icon: PocketMoneySubWalletIcon,
        color: WalletColor,
        isActive: Boolean
    ): SubWalletActionResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return SubWalletActionResult.ValidationError("Sub-wallet name cannot be empty.")
        }
        if (trimmed.length > 40) {
            return SubWalletActionResult.ValidationError("Sub-wallet name must be 40 characters or fewer.")
        }

        return transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
            val existing = pocketMoneyDao.getSubWalletById(subWalletId)
                ?: return@runInTransaction SubWalletActionResult.NotFound
            val duplicate = pocketMoneyDao.getSubWalletByName(trimmed)
            if (duplicate != null && duplicate.id != subWalletId) {
                return@runInTransaction SubWalletActionResult.ValidationError(
                    "Another sub-wallet named \"$trimmed\" already exists."
                )
            }
            val now = clock()
            pocketMoneyDao.updateSubWallet(
                existing.copy(
                    name = trimmed,
                    icon = icon,
                    color = color,
                    isActive = isActive,
                    updatedAtMillis = now
                )
            )
            if (!isActive) {
                val cfg = pocketMoneyDao.getSettings()
                if (cfg != null && cfg.defaultSubWalletId == subWalletId) {
                    pocketMoneyDao.upsertSettings(
                        cfg.copy(
                            defaultTargetScope = PocketMoneyTargetScope.MAIN,
                            defaultSubWalletId = null,
                            updatedAtMillis = now
                        )
                    )
                }
            }
            SubWalletActionResult.Success(subWalletId, "Updated \"$trimmed\".")
        }
    }

    suspend fun setSubWalletActive(subWalletId: Long, isActive: Boolean): SubWalletActionResult {
        return transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
            val existing = pocketMoneyDao.getSubWalletById(subWalletId)
                ?: return@runInTransaction SubWalletActionResult.NotFound
            val now = clock()
            pocketMoneyDao.setSubWalletActive(subWalletId, isActive, now)
            if (!isActive) {
                val cfg = pocketMoneyDao.getSettings()
                if (cfg != null && cfg.defaultSubWalletId == subWalletId) {
                    pocketMoneyDao.upsertSettings(
                        cfg.copy(
                            defaultTargetScope = PocketMoneyTargetScope.MAIN,
                            defaultSubWalletId = null,
                            updatedAtMillis = now
                        )
                    )
                }
            }
            SubWalletActionResult.Success(
                subWalletId,
                if (isActive) "${existing.name} activated." else "${existing.name} deactivated."
            )
        }
    }

    suspend fun deleteSubWalletSafely(
        subWalletId: Long,
        disposition: SubWalletDeleteDisposition = SubWalletDeleteDisposition.BlockIfNonZero
    ): SubWalletDeleteResult = operationMutex.withLock {
        transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
            val existing = pocketMoneyDao.getSubWalletById(subWalletId)
                ?: return@runInTransaction SubWalletDeleteResult.NotFound
            val now = clock()
            val remaining = existing.balanceRupees.coerceAtLeast(0L)

            if (remaining > 0L) {
                when (disposition) {
                    SubWalletDeleteDisposition.BlockIfNonZero -> {
                        return@runInTransaction SubWalletDeleteResult.BlockedHasBalance(remaining)
                    }
                    SubWalletDeleteDisposition.TransferToMain -> {
                        pocketMoneyDao.adjustSubWalletBalanceRupees(subWalletId, -remaining, now)
                        pocketMoneyDao.adjustMainBalanceRupees(remaining, now)
                        pocketMoneyDao.insertActivity(
                            PocketMoneyActivityEntity(
                                activityType = PocketMoneyActivityType.RETURN_SUB_TO_MAIN,
                                amountRupees = remaining,
                                sourceWalletId = null,
                                sourceWalletName = null,
                                subWalletId = subWalletId,
                                subWalletName = existing.name,
                                targetSubWalletId = null,
                                targetSubWalletName = "Main Pocket Money",
                                activityDateMillis = DateTimeFormatter.startOfDayLocal(now),
                                description = "Returned balance before deleting ${existing.name}",
                                createdAtMillis = now,
                                updatedAtMillis = now
                            )
                        )
                    }
                    is SubWalletDeleteDisposition.ReturnToAvailableWallet -> {
                        val destWallet = walletDao.getWalletById(disposition.walletId)
                            ?: return@runInTransaction SubWalletDeleteResult.ValidationError(
                                "Selected destination wallet was not found."
                            )
                        if (!destWallet.isActive || destWallet.walletType == WalletType.SAVINGS_WALLET) {
                            return@runInTransaction SubWalletDeleteResult.ValidationError(
                                "Select an active spending wallet to receive the remaining balance."
                            )
                        }
                        pocketMoneyDao.adjustSubWalletBalanceRupees(subWalletId, -remaining, now)
                        walletDao.adjustBalanceMinor(
                            destWallet.id,
                            TransactionBalanceCalculator.rupeesToMinorDelta(remaining)
                        )
                        pocketMoneyDao.insertActivity(
                            PocketMoneyActivityEntity(
                                activityType = PocketMoneyActivityType.RETURN_SUB_TO_AVAILABLE,
                                amountRupees = remaining,
                                sourceWalletId = destWallet.id,
                                sourceWalletName = destWallet.name,
                                subWalletId = subWalletId,
                                subWalletName = existing.name,
                                targetSubWalletId = null,
                                targetSubWalletName = destWallet.name,
                                activityDateMillis = DateTimeFormatter.startOfDayLocal(now),
                                description = "Returned balance before deleting ${existing.name}",
                                createdAtMillis = now,
                                updatedAtMillis = now
                            )
                        )
                    }
                }
            }

            // Preserve historical activity entries with names intact while detaching FK column
            pocketMoneyDao.detachSubWalletSourceReferences(subWalletId)
            pocketMoneyDao.detachSubWalletTargetReferences(subWalletId)

            val cfg = pocketMoneyDao.getSettings()
            if (cfg != null && cfg.defaultSubWalletId == subWalletId) {
                pocketMoneyDao.upsertSettings(
                    cfg.copy(
                        defaultTargetScope = PocketMoneyTargetScope.MAIN,
                        defaultSubWalletId = null,
                        updatedAtMillis = now
                    )
                )
            }

            val deleted = pocketMoneyDao.deleteSubWalletById(subWalletId)
            if (deleted > 0) SubWalletDeleteResult.Deleted else SubWalletDeleteResult.NotFound
        }
    }

    suspend fun buildTransferPreview(
        fromEndpoint: PocketMoneyEndpoint,
        toEndpoint: PocketMoneyEndpoint,
        amountRupees: Long,
        dateMillis: Long,
        description: String?
    ): Result<PocketMoneyActionPreview> {
        if (amountRupees <= 0L) {
            return Result.failure(IllegalArgumentException("Transfer amount must be greater than zero."))
        }
        if (fromEndpoint == toEndpoint) {
            return Result.failure(IllegalArgumentException("Source and destination cannot be the same wallet."))
        }

        val account = pocketMoneyDao.getAccount() ?: PocketMoneyAccountEntity()
        val fromLabel: String
        val fromBalance: Long
        when (fromEndpoint) {
            PocketMoneyEndpoint.Main -> {
                fromLabel = "Main Pocket Money"
                fromBalance = account.mainBalanceRupees
            }
            is PocketMoneyEndpoint.SubWallet -> {
                val sub = pocketMoneyDao.getSubWalletById(fromEndpoint.subWalletId)
                    ?: return Result.failure(IllegalArgumentException("Source sub-wallet was not found."))
                if (!sub.isActive) {
                    return Result.failure(IllegalArgumentException("${sub.name} is inactive."))
                }
                fromLabel = sub.name
                fromBalance = sub.balanceRupees
            }
        }

        if (amountRupees > fromBalance) {
            return Result.failure(
                IllegalArgumentException("Insufficient balance in $fromLabel. Available: Rs. $fromBalance.")
            )
        }

        val toLabel: String
        val toBalance: Long
        when (toEndpoint) {
            PocketMoneyEndpoint.Main -> {
                toLabel = "Main Pocket Money"
                toBalance = account.mainBalanceRupees
            }
            is PocketMoneyEndpoint.SubWallet -> {
                val sub = pocketMoneyDao.getSubWalletById(toEndpoint.subWalletId)
                    ?: return Result.failure(IllegalArgumentException("Destination sub-wallet was not found."))
                if (!sub.isActive) {
                    return Result.failure(IllegalArgumentException("${sub.name} is inactive."))
                }
                toLabel = sub.name
                toBalance = sub.balanceRupees
            }
        }

        return Result.success(
            PocketMoneyActionPreview(
                amountRupees = amountRupees,
                fromLabel = fromLabel,
                toLabel = toLabel,
                fromBeforeRupees = fromBalance,
                fromAfterRupees = fromBalance - amountRupees,
                toBeforeRupees = toBalance,
                toAfterRupees = toBalance + amountRupees,
                dateMillis = DateTimeFormatter.startOfDayLocal(dateMillis),
                description = description?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
    }

    suspend fun transferBetweenPocketMoneyWallets(
        fromEndpoint: PocketMoneyEndpoint,
        toEndpoint: PocketMoneyEndpoint,
        amountRupees: Long,
        dateMillis: Long = clock(),
        description: String? = null
    ): PocketMoneyActionResult = operationMutex.withLock {
        if (amountRupees <= 0L) {
            return@withLock PocketMoneyActionResult.ValidationError("Transfer amount must be greater than zero.")
        }
        if (fromEndpoint == toEndpoint) {
            return@withLock PocketMoneyActionResult.ValidationError("Cannot transfer to the same Pocket Money wallet.")
        }

        transactionRunner.runInTransaction {
            val account = ensureInitializedInTransaction()
            val now = clock()

            val fromSub = (fromEndpoint as? PocketMoneyEndpoint.SubWallet)?.let {
                pocketMoneyDao.getSubWalletById(it.subWalletId)
                    ?: return@runInTransaction PocketMoneyActionResult.ValidationError("Source sub-wallet was not found.")
            }
            if (fromSub != null && !fromSub.isActive) {
                return@runInTransaction PocketMoneyActionResult.ValidationError("${fromSub.name} is inactive.")
            }

            val toSub = (toEndpoint as? PocketMoneyEndpoint.SubWallet)?.let {
                pocketMoneyDao.getSubWalletById(it.subWalletId)
                    ?: return@runInTransaction PocketMoneyActionResult.ValidationError("Destination sub-wallet was not found.")
            }
            if (toSub != null && !toSub.isActive) {
                return@runInTransaction PocketMoneyActionResult.ValidationError("${toSub.name} is inactive.")
            }

            val sourceBalance = fromSub?.balanceRupees ?: account.mainBalanceRupees
            val fromLabel = fromSub?.name ?: "Main Pocket Money"
            if (amountRupees > sourceBalance) {
                return@runInTransaction PocketMoneyActionResult.ValidationError(
                    "Insufficient balance in $fromLabel. Available: Rs. $sourceBalance."
                )
            }

            when {
                fromSub == null && toSub != null -> {
                    pocketMoneyDao.adjustMainBalanceRupees(-amountRupees, now)
                    pocketMoneyDao.adjustSubWalletBalanceRupees(toSub.id, amountRupees, now)
                }
                fromSub != null && toSub != null -> {
                    pocketMoneyDao.adjustSubWalletBalanceRupees(fromSub.id, -amountRupees, now)
                    pocketMoneyDao.adjustSubWalletBalanceRupees(toSub.id, amountRupees, now)
                }
                fromSub != null && toSub == null -> {
                    pocketMoneyDao.adjustSubWalletBalanceRupees(fromSub.id, -amountRupees, now)
                    pocketMoneyDao.adjustMainBalanceRupees(amountRupees, now)
                }
                else -> return@runInTransaction PocketMoneyActionResult.ValidationError("Invalid transfer endpoints.")
            }

            val activityType = when {
                fromSub == null && toSub != null -> PocketMoneyActivityType.TRANSFER_MAIN_TO_SUB
                fromSub != null && toSub != null -> PocketMoneyActivityType.TRANSFER_SUB_TO_SUB
                else -> PocketMoneyActivityType.TRANSFER_SUB_TO_MAIN
            }
            val toLabel = toSub?.name ?: "Main Pocket Money"
            val activityId = pocketMoneyDao.insertActivity(
                PocketMoneyActivityEntity(
                    activityType = activityType,
                    amountRupees = amountRupees,
                    sourceWalletId = null,
                    sourceWalletName = null,
                    subWalletId = fromSub?.id,
                    subWalletName = fromLabel,
                    targetSubWalletId = toSub?.id,
                    targetSubWalletName = toLabel,
                    categoryId = null,
                    categoryName = null,
                    sourceTransactionId = null,
                    activityDateMillis = DateTimeFormatter.startOfDayLocal(dateMillis),
                    description = description?.trim()?.takeIf { it.isNotEmpty() },
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            PocketMoneyActionResult.Success(
                message = "Transferred Rs. $amountRupees from $fromLabel to $toLabel.",
                activityId = activityId
            )
        }
    }

    suspend fun recordSpending(
        sourceEndpoint: PocketMoneyEndpoint,
        amountRupees: Long,
        categoryId: Long?,
        dateMillis: Long = clock(),
        description: String? = null
    ): PocketMoneyActionResult = operationMutex.withLock {
        if (amountRupees <= 0L) {
            return@withLock PocketMoneyActionResult.ValidationError("Spending amount must be greater than zero.")
        }
        if (categoryId == null || categoryId <= 0L) {
            return@withLock PocketMoneyActionResult.ValidationError("Please select an expense category.")
        }

        transactionRunner.runInTransaction {
            val account = ensureInitializedInTransaction()
            val now = clock()
            val category = categoryDao.getCategoryById(categoryId)
                ?: return@runInTransaction PocketMoneyActionResult.ValidationError("Selected category was not found.")
            if (category.type != TransactionType.EXPENSE) {
                return@runInTransaction PocketMoneyActionResult.ValidationError("Select an Expense category.")
            }

            val fromSub = (sourceEndpoint as? PocketMoneyEndpoint.SubWallet)?.let {
                pocketMoneyDao.getSubWalletById(it.subWalletId)
                    ?: return@runInTransaction PocketMoneyActionResult.ValidationError("Selected sub-wallet was not found.")
            }
            if (fromSub != null && !fromSub.isActive) {
                return@runInTransaction PocketMoneyActionResult.ValidationError("${fromSub.name} is inactive.")
            }

            val available = fromSub?.balanceRupees ?: account.mainBalanceRupees
            val sourceLabel = fromSub?.name ?: "Main Pocket Money"
            if (amountRupees > available) {
                return@runInTransaction PocketMoneyActionResult.ValidationError(
                    "Overdraft prevented: $sourceLabel only has Rs. $available."
                )
            }

            if (fromSub != null) {
                pocketMoneyDao.adjustSubWalletBalanceRupees(fromSub.id, -amountRupees, now)
            } else {
                pocketMoneyDao.adjustMainBalanceRupees(-amountRupees, now)
            }

            val activityId = pocketMoneyDao.insertActivity(
                PocketMoneyActivityEntity(
                    activityType = PocketMoneyActivityType.SPENDING,
                    amountRupees = amountRupees,
                    sourceWalletId = null,
                    sourceWalletName = null,
                    subWalletId = fromSub?.id,
                    subWalletName = sourceLabel,
                    targetSubWalletId = null,
                    targetSubWalletName = null,
                    categoryId = category.id,
                    categoryName = category.name,
                    sourceTransactionId = null,
                    activityDateMillis = DateTimeFormatter.startOfDayLocal(dateMillis),
                    description = description?.trim()?.takeIf { it.isNotEmpty() },
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            PocketMoneyActionResult.Success(
                message = "Recorded Rs. $amountRupees spending from $sourceLabel.",
                activityId = activityId
            )
        }
    }

    suspend fun buildReturnPreview(
        fromEndpoint: PocketMoneyEndpoint,
        target: PocketMoneyReturnTarget,
        amountRupees: Long,
        dateMillis: Long,
        description: String?
    ): Result<PocketMoneyActionPreview> {
        if (amountRupees <= 0L) {
            return Result.failure(IllegalArgumentException("Return amount must be greater than zero."))
        }
        if (fromEndpoint == PocketMoneyEndpoint.Main && target == PocketMoneyReturnTarget.MainPocketMoney) {
            return Result.failure(IllegalArgumentException("Main Pocket Money cannot be returned to itself."))
        }

        val account = pocketMoneyDao.getAccount() ?: PocketMoneyAccountEntity()
        val fromLabel: String
        val fromBalance: Long
        when (fromEndpoint) {
            PocketMoneyEndpoint.Main -> {
                fromLabel = "Main Pocket Money"
                fromBalance = account.mainBalanceRupees
            }
            is PocketMoneyEndpoint.SubWallet -> {
                val sub = pocketMoneyDao.getSubWalletById(fromEndpoint.subWalletId)
                    ?: return Result.failure(IllegalArgumentException("Source sub-wallet was not found."))
                fromLabel = sub.name
                fromBalance = sub.balanceRupees
            }
        }
        if (amountRupees > fromBalance) {
            return Result.failure(
                IllegalArgumentException("Insufficient balance in $fromLabel. Available: Rs. $fromBalance.")
            )
        }

        val toLabel: String
        val toBalance: Long
        when (target) {
            PocketMoneyReturnTarget.MainPocketMoney -> {
                toLabel = "Main Pocket Money"
                toBalance = account.mainBalanceRupees
            }
            is PocketMoneyReturnTarget.AvailableWallet -> {
                val wallet = walletDao.getWalletById(target.walletId)
                    ?: return Result.failure(IllegalArgumentException("Destination wallet was not found."))
                if (!wallet.isActive || wallet.walletType == WalletType.SAVINGS_WALLET) {
                    return Result.failure(IllegalArgumentException("Select an active spending wallet as destination."))
                }
                toLabel = wallet.name
                toBalance = TransactionBalanceCalculator.minorToRupees(wallet.balanceMinor)
            }
        }

        return Result.success(
            PocketMoneyActionPreview(
                amountRupees = amountRupees,
                fromLabel = fromLabel,
                toLabel = toLabel,
                fromBeforeRupees = fromBalance,
                fromAfterRupees = fromBalance - amountRupees,
                toBeforeRupees = toBalance,
                toAfterRupees = toBalance + amountRupees,
                dateMillis = DateTimeFormatter.startOfDayLocal(dateMillis),
                description = description?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
    }

    suspend fun returnUnusedPocketMoney(
        fromEndpoint: PocketMoneyEndpoint,
        target: PocketMoneyReturnTarget,
        amountRupees: Long,
        dateMillis: Long = clock(),
        description: String? = null
    ): PocketMoneyActionResult = operationMutex.withLock {
        if (amountRupees <= 0L) {
            return@withLock PocketMoneyActionResult.ValidationError("Return amount must be greater than zero.")
        }
        if (fromEndpoint == PocketMoneyEndpoint.Main && target == PocketMoneyReturnTarget.MainPocketMoney) {
            return@withLock PocketMoneyActionResult.ValidationError("Cannot return Main Pocket Money to itself.")
        }

        transactionRunner.runInTransaction {
            val account = ensureInitializedInTransaction()
            val now = clock()

            val fromSub = (fromEndpoint as? PocketMoneyEndpoint.SubWallet)?.let {
                pocketMoneyDao.getSubWalletById(it.subWalletId)
                    ?: return@runInTransaction PocketMoneyActionResult.ValidationError("Source sub-wallet was not found.")
            }
            val fromBalance = fromSub?.balanceRupees ?: account.mainBalanceRupees
            val fromLabel = fromSub?.name ?: "Main Pocket Money"
            if (amountRupees > fromBalance) {
                return@runInTransaction PocketMoneyActionResult.ValidationError(
                    "Insufficient balance in $fromLabel. Available: Rs. $fromBalance."
                )
            }

            val destWallet = (target as? PocketMoneyReturnTarget.AvailableWallet)?.let {
                walletDao.getWalletById(it.walletId)
                    ?: return@runInTransaction PocketMoneyActionResult.ValidationError("Destination wallet was not found.")
            }
            if (destWallet != null && (!destWallet.isActive || destWallet.walletType == WalletType.SAVINGS_WALLET)) {
                return@runInTransaction PocketMoneyActionResult.ValidationError(
                    "Destination must be an active spending wallet."
                )
            }

            if (fromSub != null) {
                pocketMoneyDao.adjustSubWalletBalanceRupees(fromSub.id, -amountRupees, now)
            } else {
                pocketMoneyDao.adjustMainBalanceRupees(-amountRupees, now)
            }

            if (destWallet != null) {
                walletDao.adjustBalanceMinor(
                    destWallet.id,
                    TransactionBalanceCalculator.rupeesToMinorDelta(amountRupees)
                )
            } else {
                pocketMoneyDao.adjustMainBalanceRupees(amountRupees, now)
            }

            val activityType = when {
                fromSub == null && destWallet != null -> PocketMoneyActivityType.RETURN_MAIN_TO_AVAILABLE
                fromSub != null && destWallet == null -> PocketMoneyActivityType.RETURN_SUB_TO_MAIN
                else -> PocketMoneyActivityType.RETURN_SUB_TO_AVAILABLE
            }
            val toLabel = destWallet?.name ?: "Main Pocket Money"
            val activityId = pocketMoneyDao.insertActivity(
                PocketMoneyActivityEntity(
                    activityType = activityType,
                    amountRupees = amountRupees,
                    sourceWalletId = destWallet?.id,
                    sourceWalletName = destWallet?.name,
                    subWalletId = fromSub?.id,
                    subWalletName = fromLabel,
                    targetSubWalletId = null,
                    targetSubWalletName = toLabel,
                    categoryId = null,
                    categoryName = null,
                    sourceTransactionId = null,
                    activityDateMillis = DateTimeFormatter.startOfDayLocal(dateMillis),
                    description = description?.trim()?.takeIf { it.isNotEmpty() },
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            PocketMoneyActionResult.Success(
                message = "Returned Rs. $amountRupees from $fromLabel to $toLabel.",
                activityId = activityId
            )
        }
    }

    suspend fun editActivity(
        activityId: Long,
        updatedAmountRupees: Long,
        updatedCategoryId: Long? = null,
        updatedDateMillis: Long,
        updatedDescription: String?
    ): PocketMoneyActionResult = operationMutex.withLock {
        if (updatedAmountRupees <= 0L) {
            return@withLock PocketMoneyActionResult.ValidationError("Amount must be greater than zero.")
        }

        transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
            val existing = pocketMoneyDao.getActivityById(activityId)
                ?: return@runInTransaction PocketMoneyActionResult.NotFound

            if (existing.activityType == PocketMoneyActivityType.ALLOCATION_REVERSAL ||
                existing.activityType == PocketMoneyActivityType.INCOME_ALLOCATION
            ) {
                return@runInTransaction PocketMoneyActionResult.ValidationError(
                    "Income-linked allocation entries are managed by the linked income transaction."
                )
            }

            var resolvedCatId = existing.categoryId
            var resolvedCatName = existing.categoryName
            if (existing.activityType == PocketMoneyActivityType.SPENDING) {
                val catId = updatedCategoryId ?: existing.categoryId
                if (catId != null) {
                    val cat = categoryDao.getCategoryById(catId)
                    if (cat != null && cat.type == TransactionType.EXPENSE) {
                        resolvedCatId = cat.id
                        resolvedCatName = cat.name
                    }
                }
            }

            val oldImpact = computeSignedImpact(existing)
            val updated = existing.copy(
                amountRupees = updatedAmountRupees,
                categoryId = resolvedCatId,
                categoryName = resolvedCatName,
                activityDateMillis = DateTimeFormatter.startOfDayLocal(updatedDateMillis),
                description = updatedDescription?.trim()?.takeIf { it.isNotEmpty() },
                updatedAtMillis = clock()
            )
            val newImpact = computeSignedImpact(updated)
            val netDelta = subtractImpacts(newImpact, oldImpact)

            val validationError = validateAndApplyDeltaInTransaction(netDelta)
            if (validationError != null) {
                return@runInTransaction PocketMoneyActionResult.ValidationError(validationError)
            }

            pocketMoneyDao.updateActivity(updated)
            PocketMoneyActionResult.Success("Pocket Money activity updated.", activityId = activityId)
        }
    }

    suspend fun deleteActivitySafely(activityId: Long): PocketMoneyActionResult = operationMutex.withLock {
        transactionRunner.runInTransaction {
            ensureInitializedInTransaction()
            val existing = pocketMoneyDao.getActivityById(activityId)
                ?: return@runInTransaction PocketMoneyActionResult.NotFound

            if (existing.activityType == PocketMoneyActivityType.ALLOCATION_REVERSAL) {
                return@runInTransaction PocketMoneyActionResult.ValidationError(
                    "Reversal records cannot be deleted directly."
                )
            }
            if (existing.activityType == PocketMoneyActivityType.INCOME_ALLOCATION &&
                existing.sourceTransactionId != null
            ) {
                val reversals = pocketMoneyDao.getAllocationReversalsForTransaction(existing.sourceTransactionId)
                if (reversals.isNotEmpty()) {
                    return@runInTransaction PocketMoneyActionResult.ValidationError(
                        "Cannot delete an income allocation that already has reversal entries."
                    )
                }
            }

            val existingImpact = computeSignedImpact(existing)
            val reversalDelta = SignedBalanceImpact(
                walletDeltasRupees = existingImpact.walletDeltasRupees.mapValues { -it.value },
                mainDeltaRupees = -existingImpact.mainDeltaRupees,
                subWalletDeltasRupees = existingImpact.subWalletDeltasRupees.mapValues { -it.value }
            )

            val validationError = validateAndApplyDeltaInTransaction(reversalDelta)
            if (validationError != null) {
                return@runInTransaction PocketMoneyActionResult.ValidationError(validationError)
            }

            val deleted = pocketMoneyDao.deleteActivityById(activityId)
            if (deleted > 0) {
                PocketMoneyActionResult.Success("Activity deleted and affected balances restored.")
            } else {
                PocketMoneyActionResult.NotFound
            }
        }
    }

    private data class SignedBalanceImpact(
        val walletDeltasRupees: Map<Long, Long> = emptyMap(),
        val mainDeltaRupees: Long = 0L,
        val subWalletDeltasRupees: Map<Long, Long> = emptyMap()
    )

    private fun computeSignedImpact(activity: PocketMoneyActivityEntity): SignedBalanceImpact {
        val amt = activity.amountRupees
        val walletDeltas = mutableMapOf<Long, Long>()
        val subDeltas = mutableMapOf<Long, Long>()
        var mainDelta = 0L

        fun addWallet(id: Long?, delta: Long) {
            if (id != null && delta != 0L) walletDeltas[id] = (walletDeltas[id] ?: 0L) + delta
        }

        fun addSub(id: Long?, delta: Long) {
            if (id != null && delta != 0L) subDeltas[id] = (subDeltas[id] ?: 0L) + delta
        }

        when (activity.activityType) {
            PocketMoneyActivityType.ALLOCATION,
            PocketMoneyActivityType.INCOME_ALLOCATION -> {
                addWallet(activity.sourceWalletId, -amt)
                if (activity.targetSubWalletId != null) {
                    addSub(activity.targetSubWalletId, amt)
                } else {
                    mainDelta += amt
                }
            }
            PocketMoneyActivityType.ALLOCATION_REVERSAL -> {
                addWallet(activity.sourceWalletId, amt)
                if (activity.subWalletId != null) {
                    addSub(activity.subWalletId, -amt)
                } else {
                    mainDelta -= amt
                }
            }
            PocketMoneyActivityType.TRANSFER_MAIN_TO_SUB -> {
                mainDelta -= amt
                addSub(activity.targetSubWalletId, amt)
            }
            PocketMoneyActivityType.TRANSFER_SUB_TO_SUB -> {
                addSub(activity.subWalletId, -amt)
                addSub(activity.targetSubWalletId, amt)
            }
            PocketMoneyActivityType.TRANSFER_SUB_TO_MAIN -> {
                addSub(activity.subWalletId, -amt)
                mainDelta += amt
            }
            PocketMoneyActivityType.SPENDING -> {
                if (activity.subWalletId != null) {
                    addSub(activity.subWalletId, -amt)
                } else {
                    mainDelta -= amt
                }
            }
            PocketMoneyActivityType.RETURN_MAIN_TO_AVAILABLE -> {
                mainDelta -= amt
                addWallet(activity.sourceWalletId, amt)
            }
            PocketMoneyActivityType.RETURN_SUB_TO_MAIN -> {
                addSub(activity.subWalletId, -amt)
                mainDelta += amt
            }
            PocketMoneyActivityType.RETURN_SUB_TO_AVAILABLE -> {
                addSub(activity.subWalletId, -amt)
                addWallet(activity.sourceWalletId, amt)
            }
        }
        return SignedBalanceImpact(walletDeltas, mainDelta, subDeltas)
    }

    private fun subtractImpacts(
        newImpact: SignedBalanceImpact,
        oldImpact: SignedBalanceImpact
    ): SignedBalanceImpact {
        val walletKeys = newImpact.walletDeltasRupees.keys + oldImpact.walletDeltasRupees.keys
        val subKeys = newImpact.subWalletDeltasRupees.keys + oldImpact.subWalletDeltasRupees.keys
        return SignedBalanceImpact(
            walletDeltasRupees = walletKeys.associateWith { id ->
                (newImpact.walletDeltasRupees[id] ?: 0L) - (oldImpact.walletDeltasRupees[id] ?: 0L)
            }.filterValues { it != 0L },
            mainDeltaRupees = newImpact.mainDeltaRupees - oldImpact.mainDeltaRupees,
            subWalletDeltasRupees = subKeys.associateWith { id ->
                (newImpact.subWalletDeltasRupees[id] ?: 0L) - (oldImpact.subWalletDeltasRupees[id] ?: 0L)
            }.filterValues { it != 0L }
        )
    }

    private suspend fun validateAndApplyDeltaInTransaction(delta: SignedBalanceImpact): String? {
        val account = pocketMoneyDao.getAccount() ?: PocketMoneyAccountEntity()
        val projectedMain = account.mainBalanceRupees + delta.mainDeltaRupees
        if (projectedMain < 0L) {
            return "Main Pocket Money does not have enough balance (needed Rs. ${-delta.mainDeltaRupees}, available Rs. ${account.mainBalanceRupees})."
        }

        for ((walletId, wDelta) in delta.walletDeltasRupees) {
            val wallet = walletDao.getWalletById(walletId)
                ?: return "The linked Available Wallet no longer exists."
            val currentRupees = TransactionBalanceCalculator.minorToRupees(wallet.balanceMinor)
            if (currentRupees + wDelta < 0L) {
                return "${wallet.name} balance cannot become negative (available Rs. $currentRupees)."
            }
        }

        for ((subId, sDelta) in delta.subWalletDeltasRupees) {
            val sub = pocketMoneyDao.getSubWalletById(subId)
                ?: return "Cannot adjust balance because the linked sub-wallet was deleted."
            if (sub.balanceRupees + sDelta < 0L) {
                return "${sub.name} balance cannot become negative (available Rs. ${sub.balanceRupees})."
            }
        }

        val now = clock()
        if (delta.mainDeltaRupees != 0L) {
            pocketMoneyDao.adjustMainBalanceRupees(delta.mainDeltaRupees, now)
        }
        for ((walletId, wDelta) in delta.walletDeltasRupees) {
            walletDao.adjustBalanceMinor(
                walletId = walletId,
                deltaMinor = TransactionBalanceCalculator.rupeesToMinorDelta(wDelta)
            )
        }
        for ((subId, sDelta) in delta.subWalletDeltasRupees) {
            pocketMoneyDao.adjustSubWalletBalanceRupees(subId, sDelta, now)
        }
        return null
    }
}
