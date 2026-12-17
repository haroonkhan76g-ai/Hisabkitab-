package com.hisabkitab.app.repositories

import com.hisabkitab.app.database.DatabaseTransactionRunner
import com.hisabkitab.app.database.dao.BudgetDao
import com.hisabkitab.app.database.dao.CategoryDao
import com.hisabkitab.app.database.dao.TransactionDao
import com.hisabkitab.app.database.dao.WalletDao
import com.hisabkitab.app.models.BudgetAlertLogEntity
import com.hisabkitab.app.models.BudgetAlertThreshold
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetExpenseAssignmentEntity
import com.hisabkitab.app.models.BudgetIcon
import com.hisabkitab.app.models.BudgetOverlapMode
import com.hisabkitab.app.models.BudgetPeriodEntity
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetRolloverMode
import com.hisabkitab.app.models.BudgetSettingsEntity
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.TransactionWithWallet
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.utilities.BudgetAlertDispatcher
import com.hisabkitab.app.utilities.BudgetCalculator
import com.hisabkitab.app.utilities.BudgetPeriodWindow
import com.hisabkitab.app.utilities.BudgetProgressSnapshot
import com.hisabkitab.app.utilities.CategorySpendingBreakdown
import com.hisabkitab.app.utilities.CombinedBudgetDashboardSummary
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.NoOpBudgetAlertDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

sealed interface BudgetSaveResult {
    data class Success(val budgetId: Long) : BudgetSaveResult
    data class ValidationError(val message: String) : BudgetSaveResult
    data object NotFound : BudgetSaveResult
}

sealed interface BudgetActionResult {
    data class Success(val message: String) : BudgetActionResult
    data class ValidationError(val message: String) : BudgetActionResult
    data object NotFound : BudgetActionResult
}

data class BudgetDashboardData(
    val summary: CombinedBudgetDashboardSummary = CombinedBudgetDashboardSummary(0L, 0L, 0L, 0L, 0, 0, 0, 0),
    val allSnapshots: List<BudgetProgressSnapshot> = emptyList(),
    val activeSnapshots: List<BudgetProgressSnapshot> = emptyList(),
    val exceededSnapshots: List<BudgetProgressSnapshot> = emptyList(),
    val approachingSnapshots: List<BudgetProgressSnapshot> = emptyList(),
    val overallBudget: BudgetProgressSnapshot? = null,
    val categoryBreakdown: List<CategorySpendingBreakdown> = emptyList(),
    val recentBudgetTransactions: List<TransactionWithWallet> = emptyList(),
    val recentAlerts: List<BudgetAlertLogEntity> = emptyList(),
    val unreadAlertCount: Int = 0,
    val categories: List<CategoryEntity> = emptyList(),
    val wallets: List<WalletEntity> = emptyList(),
    val settings: BudgetSettingsEntity = BudgetSettingsEntity()
)

data class OverlappingExpenseReassignmentOption(
    val transaction: TransactionEntity,
    val walletName: String,
    val matchingCustomBudgets: List<BudgetEntity>,
    val assignedBudgetId: Long,
    val isCountingInThisBudget: Boolean
)

data class BudgetDetailsData(
    val snapshot: BudgetProgressSnapshot,
    val categories: List<CategoryEntity>,
    val excludedWallets: List<WalletEntity>,
    val includedTransactions: List<TransactionWithWallet>,
    val categoryBreakdown: List<CategorySpendingBreakdown>,
    val periodHistory: List<BudgetPeriodEntity>,
    val alertsForBudget: List<BudgetAlertLogEntity>,
    val overlapOptions: List<OverlappingExpenseReassignmentOption>,
    val settings: BudgetSettingsEntity
)

interface BudgetAlertCoordinator {
    suspend fun onTransactionsChanged(referenceMillis: Long? = null): List<BudgetAlertLogEntity>

    companion object NoOp : BudgetAlertCoordinator {
        override suspend fun onTransactionsChanged(referenceMillis: Long?): List<BudgetAlertLogEntity> = emptyList()
    }
}

class BudgetRepository(
    private val budgetDao: BudgetDao,
    private val transactionDao: TransactionDao,
    private val walletDao: WalletDao,
    private val categoryDao: CategoryDao,
    private val settingsRepository: SettingsRepository,
    private val transactionRunner: DatabaseTransactionRunner,
    private val alertDispatcher: BudgetAlertDispatcher = NoOpBudgetAlertDispatcher,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : BudgetAlertCoordinator {

    fun currentTimeMillis(): Long = clock()

    val budgets: Flow<List<BudgetEntity>> = budgetDao.observeAllBudgets()

    val budgetSettings: Flow<BudgetSettingsEntity> = budgetDao.observeBudgetSettings()
        .map { it ?: BudgetSettingsEntity() }

    val recentAlerts: Flow<List<BudgetAlertLogEntity>> = budgetDao.observeRecentAlerts(25)

    val unreadAlertCount: Flow<Int> = budgetDao.observeUnreadAlertCount()

    val allPeriods: Flow<List<BudgetPeriodEntity>> = budgetDao.observeAllPeriods()

    val allExpenseAssignments: Flow<List<BudgetExpenseAssignmentEntity>> = budgetDao.observeAllExpenseAssignments()

    val dashboardData: Flow<BudgetDashboardData> = combine(
        combine(
            budgetDao.observeAllBudgets(),
            budgetDao.observeAllPeriods(),
            budgetSettings,
            budgetDao.observeAllExpenseAssignments()
        ) { budgets, periods, settings, assignments ->
            BudgetStateInputs(budgets, periods, settings, assignments)
        },
        combine(
            transactionDao.observeAllTransactions(),
            walletDao.observeAllWallets(),
            categoryDao.observeAllCategories()
        ) { transactions, wallets, categories ->
            Triple(transactions, wallets, categories)
        },
        recentAlerts,
        unreadAlertCount,
        settingsRepository.userPreferences
    ) { budgetInputs, ledgerTriple, alerts, unreadCount, prefs ->
        val referenceMillis = clock()
        val transactions = ledgerTriple.first
        val wallets = ledgerTriple.second
        val categories = ledgerTriple.third
        val walletMap = wallets.associateBy { it.id }

        val snapshots = computeAllBudgetSnapshots(
            budgets = budgetInputs.budgets,
            savedPeriods = budgetInputs.periods,
            settings = budgetInputs.settings,
            assignments = budgetInputs.assignments,
            transactions = transactions,
            financialYearStartMonth = prefs.financialYearStartMonth,
            referenceMillis = referenceMillis
        )

        val activeSnapshots = snapshots.filter { it.budget.status == BudgetStatus.ACTIVE }
        val summary = BudgetCalculator.computeCombinedDashboardSummary(activeSnapshots, transactions)

        val distinctActiveTxIds = activeSnapshots
            .flatMap { it.matchingTransactions }
            .distinctBy { it.id }
        val breakdownSource = if (distinctActiveTxIds.isNotEmpty()) {
            distinctActiveTxIds
        } else {
            val monthStart = DateTimeFormatter.startOfThisMonthLocal(referenceMillis)
            transactions.filter {
                !it.isDeleted &&
                    it.type == TransactionType.EXPENSE &&
                    it.transactionDateMillis >= monthStart
            }
        }
        val categoryBreakdown = BudgetCalculator.computeCategoryBreakdown(breakdownSource)

        val recentBudgetTxWithWallets = distinctActiveTxIds
            .sortedWith(
                compareByDescending<TransactionEntity> { it.transactionDateMillis }
                    .thenByDescending { it.createdAtMillis }
            )
            .take(8)
            .mapNotNull { tx ->
                val wallet = walletMap[tx.walletId] ?: return@mapNotNull null
                TransactionWithWallet(
                    transaction = tx,
                    walletName = wallet.name,
                    walletIcon = wallet.icon,
                    walletColor = wallet.color
                )
            }

        BudgetDashboardData(
            summary = summary,
            allSnapshots = snapshots,
            activeSnapshots = activeSnapshots,
            exceededSnapshots = activeSnapshots.filter { it.isExceeded },
            approachingSnapshots = activeSnapshots.filter { it.isApproachingLimit },
            overallBudget = activeSnapshots.firstOrNull { it.budget.budgetType == BudgetType.OVERALL },
            categoryBreakdown = categoryBreakdown,
            recentBudgetTransactions = recentBudgetTxWithWallets,
            recentAlerts = alerts,
            unreadAlertCount = unreadCount,
            categories = categories.filter { it.type == TransactionType.EXPENSE },
            wallets = wallets,
            settings = budgetInputs.settings
        )
    }

    fun observeBudgetDetails(budgetId: Long): Flow<BudgetDetailsData?> = combine(
        combine(
            budgetDao.observeAllBudgets(),
            budgetDao.observeAllPeriods(),
            budgetSettings,
            budgetDao.observeAllExpenseAssignments()
        ) { budgets, periods, settings, assignments ->
            BudgetStateInputs(budgets, periods, settings, assignments)
        },
        combine(
            transactionDao.observeAllTransactions(),
            walletDao.observeAllWallets(),
            categoryDao.observeAllCategories()
        ) { transactions, wallets, categories ->
            Triple(transactions, wallets, categories)
        },
        budgetDao.observeAlertsForBudget(budgetId),
        settingsRepository.userPreferences
    ) { budgetInputs, ledgerTriple, budgetAlerts, prefs ->
        val referenceMillis = clock()
        val targetBudget = budgetInputs.budgets.firstOrNull { it.id == budgetId }
            ?: return@combine null
        val transactions = ledgerTriple.first
        val wallets = ledgerTriple.second
        val categories = ledgerTriple.third
        val walletMap = wallets.associateBy { it.id }

        val snapshots = computeAllBudgetSnapshots(
            budgets = budgetInputs.budgets,
            savedPeriods = budgetInputs.periods,
            settings = budgetInputs.settings,
            assignments = budgetInputs.assignments,
            transactions = transactions,
            financialYearStartMonth = prefs.financialYearStartMonth,
            referenceMillis = referenceMillis
        )
        val snapshot = snapshots.firstOrNull { it.budget.id == budgetId } ?: return@combine null

        val selectedCatIds = BudgetCalculator.parseIdCsv(targetBudget.categoryIdsCsv)
        val budgetCategories = when (targetBudget.budgetType) {
            BudgetType.OVERALL -> categories.filter { it.type == TransactionType.EXPENSE }
            BudgetType.CATEGORY, BudgetType.CUSTOM -> categories.filter { it.id in selectedCatIds }
        }

        val excludedWalletIds = BudgetCalculator.parseIdCsv(targetBudget.excludedWalletIdsCsv)
        val excludedWallets = wallets.filter { it.id in excludedWalletIds }

        val includedWithWallets = snapshot.matchingTransactions.mapNotNull { tx ->
            val wallet = walletMap[tx.walletId] ?: return@mapNotNull null
            TransactionWithWallet(
                transaction = tx,
                walletName = wallet.name,
                walletIcon = wallet.icon,
                walletColor = wallet.color
            )
        }

        val categoryBreakdown = BudgetCalculator.computeCategoryBreakdown(snapshot.matchingTransactions)
        val periodHistory = budgetInputs.periods
            .filter { it.budgetId == budgetId }
            .sortedByDescending { it.periodStartMillis }

        val overlapOptions = if (targetBudget.budgetType == BudgetType.CUSTOM) {
            buildOverlapReassignmentOptions(
                targetBudget = targetBudget,
                window = snapshot.periodWindow,
                allBudgets = budgetInputs.budgets,
                transactions = transactions,
                walletMap = walletMap,
                assignments = budgetInputs.assignments,
                financialYearStartMonth = prefs.financialYearStartMonth
            )
        } else {
            emptyList()
        }

        BudgetDetailsData(
            snapshot = snapshot,
            categories = budgetCategories,
            excludedWallets = excludedWallets,
            includedTransactions = includedWithWallets,
            categoryBreakdown = categoryBreakdown,
            periodHistory = periodHistory,
            alertsForBudget = budgetAlerts,
            overlapOptions = overlapOptions,
            settings = budgetInputs.settings
        )
    }

    suspend fun getBudgetById(budgetId: Long): BudgetEntity? = budgetDao.getBudgetById(budgetId)

    suspend fun getAllExpenseCategories(): List<CategoryEntity> {
        return categoryDao.observeCategoriesByType(TransactionType.EXPENSE).first()
    }

    suspend fun getActiveExpenseCategories(): List<CategoryEntity> {
        return categoryDao.observeActiveCategoriesByType(TransactionType.EXPENSE).first()
    }

    suspend fun getAllWalletsOnce(): List<WalletEntity> = walletDao.observeAllWallets().first()

    suspend fun getBudgetSettingsOnce(): BudgetSettingsEntity =
        budgetDao.getBudgetSettings() ?: BudgetSettingsEntity()

    suspend fun createBudget(
        name: String,
        budgetType: BudgetType,
        amountRupees: Long,
        periodType: BudgetPeriodType,
        startDateMillis: Long,
        endDateMillis: Long? = null,
        categoryIds: Set<Long> = emptySet(),
        excludedWalletIds: Set<Long> = emptySet(),
        rolloverMode: BudgetRolloverMode = BudgetRolloverMode.RESET,
        overlapMode: BudgetOverlapMode = BudgetOverlapMode.COUNT_EVERY_MATCHING,
        useFinancialYearForYearly: Boolean = true,
        icon: BudgetIcon = BudgetIcon.PIE_CHART,
        color: WalletColor = WalletColor.EMERALD,
        description: String? = null
    ): BudgetSaveResult {
        val validationError = validateBudgetFields(
            editingBudgetId = null,
            name = name,
            budgetType = budgetType,
            amountRupees = amountRupees,
            periodType = periodType,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis,
            categoryIds = categoryIds
        )
        if (validationError != null) {
            return BudgetSaveResult.ValidationError(validationError)
        }

        val now = clock()
        val normalizedStart = DateTimeFormatter.startOfDayLocal(startDateMillis)
        val normalizedEnd = if (periodType == BudgetPeriodType.CUSTOM_RANGE) {
            DateTimeFormatter.endOfDayLocal(endDateMillis ?: startDateMillis)
        } else {
            null
        }
        val effectiveCategoryCsv = if (budgetType == BudgetType.OVERALL) "" else BudgetCalculator.toIdCsv(categoryIds)
        val cleanDescription = description?.trim()?.takeIf { it.isNotEmpty() }

        val newId = transactionRunner.runInTransaction {
            val existingCount = budgetDao.getAllBudgetsOnce().size
            val entity = BudgetEntity(
                name = name.trim(),
                budgetType = budgetType,
                amountRupees = amountRupees,
                periodType = periodType,
                startDateMillis = normalizedStart,
                endDateMillis = normalizedEnd,
                categoryIdsCsv = effectiveCategoryCsv,
                excludedWalletIdsCsv = BudgetCalculator.toIdCsv(excludedWalletIds),
                rolloverMode = rolloverMode,
                overlapMode = overlapMode,
                useFinancialYearForYearly = useFinancialYearForYearly,
                priorityOrder = existingCount,
                icon = icon,
                color = color,
                description = cleanDescription,
                status = BudgetStatus.ACTIVE,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            budgetDao.insertBudget(entity)
        }

        reconcilePeriodsAndEvaluateAlerts(referenceMillis = clock())
        return BudgetSaveResult.Success(newId)
    }

    suspend fun updateBudget(
        budgetId: Long,
        name: String,
        budgetType: BudgetType,
        amountRupees: Long,
        periodType: BudgetPeriodType,
        startDateMillis: Long,
        endDateMillis: Long? = null,
        categoryIds: Set<Long> = emptySet(),
        excludedWalletIds: Set<Long> = emptySet(),
        rolloverMode: BudgetRolloverMode = BudgetRolloverMode.RESET,
        overlapMode: BudgetOverlapMode = BudgetOverlapMode.COUNT_EVERY_MATCHING,
        useFinancialYearForYearly: Boolean = true,
        icon: BudgetIcon = BudgetIcon.PIE_CHART,
        color: WalletColor = WalletColor.EMERALD,
        description: String? = null
    ): BudgetSaveResult {
        val existing = budgetDao.getBudgetById(budgetId) ?: return BudgetSaveResult.NotFound
        val validationError = validateBudgetFields(
            editingBudgetId = budgetId,
            name = name,
            budgetType = budgetType,
            amountRupees = amountRupees,
            periodType = periodType,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis,
            categoryIds = categoryIds
        )
        if (validationError != null) {
            return BudgetSaveResult.ValidationError(validationError)
        }

        val normalizedStart = DateTimeFormatter.startOfDayLocal(startDateMillis)
        val normalizedEnd = if (periodType == BudgetPeriodType.CUSTOM_RANGE) {
            DateTimeFormatter.endOfDayLocal(endDateMillis ?: startDateMillis)
        } else {
            null
        }
        val effectiveCategoryCsv = if (budgetType == BudgetType.OVERALL) "" else BudgetCalculator.toIdCsv(categoryIds)
        val cleanDescription = description?.trim()?.takeIf { it.isNotEmpty() }

        val updated = existing.copy(
            name = name.trim(),
            budgetType = budgetType,
            amountRupees = amountRupees,
            periodType = periodType,
            startDateMillis = normalizedStart,
            endDateMillis = normalizedEnd,
            categoryIdsCsv = effectiveCategoryCsv,
            excludedWalletIdsCsv = BudgetCalculator.toIdCsv(excludedWalletIds),
            rolloverMode = rolloverMode,
            overlapMode = overlapMode,
            useFinancialYearForYearly = useFinancialYearForYearly,
            icon = icon,
            color = color,
            description = cleanDescription,
            updatedAtMillis = clock()
        )
        budgetDao.updateBudget(updated)
        reconcilePeriodsAndEvaluateAlerts(referenceMillis = clock())
        return BudgetSaveResult.Success(budgetId)
    }

    suspend fun setBudgetStatus(budgetId: Long, status: BudgetStatus): BudgetActionResult {
        val existing = budgetDao.getBudgetById(budgetId) ?: return BudgetActionResult.NotFound
        if (status == BudgetStatus.ACTIVE && existing.budgetType == BudgetType.OVERALL) {
            val otherActiveOverall = budgetDao.getAllBudgetsOnce().any {
                it.id != budgetId &&
                    it.budgetType == BudgetType.OVERALL &&
                    it.status != BudgetStatus.COMPLETED
            }
            if (otherActiveOverall) {
                return BudgetActionResult.ValidationError(
                    "Another Overall Budget already exists. Edit or remove it first."
                )
            }
        }
        budgetDao.updateBudget(existing.copy(status = status, updatedAtMillis = clock()))
        reconcilePeriodsAndEvaluateAlerts(referenceMillis = clock())
        return BudgetActionResult.Success("Budget marked as ${status.label}.")
    }

    suspend fun deleteBudgetSafely(budgetId: Long): BudgetActionResult {
        budgetDao.getBudgetById(budgetId) ?: return BudgetActionResult.NotFound
        val settingsThresholds = BudgetAlertThreshold.parseCsv(getBudgetSettingsOnce().alertLevelsCsv)
            .map { it.percentage }
        val rows = budgetDao.deleteBudgetById(budgetId)
        return if (rows > 0) {
            alertDispatcher.cancelAlertsForBudget(
                budgetId = budgetId,
                thresholds = (settingsThresholds + listOf(50, 75, 80, 90, 100, 120, 150, 200)).distinct()
            )
            BudgetActionResult.Success("Budget deleted.")
        } else {
            BudgetActionResult.NotFound
        }
    }

    suspend fun assignExpenseToCustomBudget(
        transactionId: Long,
        targetBudgetId: Long
    ): BudgetActionResult {
        val tx = transactionDao.getTransactionById(transactionId)
            ?: return BudgetActionResult.ValidationError("Expense transaction not found.")
        if (tx.isDeleted || tx.type != TransactionType.EXPENSE) {
            return BudgetActionResult.ValidationError("Only active expense transactions can be reassigned.")
        }
        val targetBudget = budgetDao.getBudgetById(targetBudgetId)
            ?: return BudgetActionResult.NotFound
        if (targetBudget.budgetType != BudgetType.CUSTOM) {
            return BudgetActionResult.ValidationError("Target budget must be a Custom Budget.")
        }

        val fyMonth = settingsRepository.userPreferences.first().financialYearStartMonth
        val window = BudgetCalculator.computePeriodForReference(targetBudget, tx.transactionDateMillis, fyMonth)
        if (!BudgetCalculator.isTransactionEligibleForBudget(tx, targetBudget, window)) {
            return BudgetActionResult.ValidationError(
                "This expense does not match ${targetBudget.name}'s categories, period, or wallet rules."
            )
        }

        budgetDao.upsertExpenseAssignment(
            BudgetExpenseAssignmentEntity(
                transactionId = transactionId,
                budgetId = targetBudgetId,
                assignedAtMillis = clock()
            )
        )
        reconcilePeriodsAndEvaluateAlerts(referenceMillis = clock())
        return BudgetActionResult.Success("Expense assigned to ${targetBudget.name}.")
    }

    suspend fun updateBudgetSettings(
        defaultRolloverMode: BudgetRolloverMode,
        defaultOverlapMode: BudgetOverlapMode,
        defaultPeriodType: BudgetPeriodType,
        defaultExcludedWalletIds: Set<Long>,
        alertLevels: List<BudgetAlertThreshold>,
        exceededAlertsEnabled: Boolean,
        notificationsEnabled: Boolean
    ): BudgetActionResult {
        if (alertLevels.isEmpty()) {
            return BudgetActionResult.ValidationError("Keep at least one alert threshold.")
        }
        val normalizedCsv = BudgetAlertThreshold.toCsv(alertLevels)
        if (normalizedCsv.isBlank()) {
            return BudgetActionResult.ValidationError("Alert thresholds must be between 1% and 500%.")
        }
        val updated = BudgetSettingsEntity(
            id = BudgetSettingsEntity.SINGLETON_ID,
            defaultRolloverMode = defaultRolloverMode,
            defaultOverlapMode = defaultOverlapMode,
            defaultPeriodType = defaultPeriodType,
            defaultExcludedWalletIdsCsv = BudgetCalculator.toIdCsv(defaultExcludedWalletIds),
            alertLevelsCsv = normalizedCsv,
            exceededAlertsEnabled = exceededAlertsEnabled,
            notificationsEnabled = notificationsEnabled,
            updatedAtMillis = clock()
        )
        budgetDao.upsertBudgetSettings(updated)
        reconcilePeriodsAndEvaluateAlerts(referenceMillis = clock())
        return BudgetActionResult.Success("Budget settings updated.")
    }

    suspend fun markAllAlertsRead() {
        budgetDao.markAllAlertsRead()
    }

    suspend fun markAlertRead(alertId: Long) {
        budgetDao.markAlertRead(alertId)
    }

    override suspend fun onTransactionsChanged(referenceMillis: Long?): List<BudgetAlertLogEntity> {
        return reconcilePeriodsAndEvaluateAlerts(referenceMillis ?: clock())
    }

    suspend fun reconcilePeriodsAndEvaluateAlerts(
        referenceMillis: Long = clock()
    ): List<BudgetAlertLogEntity> {
        val fyMonth = settingsRepository.userPreferences.first().financialYearStartMonth
        val settingsSnapshot = getBudgetSettingsOnce()

        val newlyTriggered = transactionRunner.runInTransaction {
            val allBudgets = budgetDao.getAllBudgetsOnce()
            if (allBudgets.isEmpty()) return@runInTransaction emptyList<BudgetAlertLogEntity>()

            val settings = budgetDao.getBudgetSettings() ?: settingsSnapshot
            val transactions = transactionDao.getAllActiveTransactionsOnce()
            val assignments = budgetDao.getExpenseAssignmentsOnce().associate { it.transactionId to it.budgetId }
            val alertsToDispatch = mutableListOf<BudgetAlertLogEntity>()

            val activeCustomBudgets = allBudgets.filter {
                it.status == BudgetStatus.ACTIVE && it.budgetType == BudgetType.CUSTOM
            }

            for (budget in allBudgets) {
                if (budget.status == BudgetStatus.PAUSED || budget.status == BudgetStatus.COMPLETED) {
                    continue
                }

                val savedPeriodsByKey = budgetDao.getPeriodsForBudgetOnce(budget.id)
                    .associateBy { it.periodKey }
                val windows = BudgetCalculator.enumeratePeriodsUpTo(
                    budget = budget,
                    targetReferenceMillis = referenceMillis,
                    financialYearStartMonth = fyMonth
                )

                var runningCarryForward = 0L
                val lastWindowIndex = windows.lastIndex
                for ((index, window) in windows.withIndex()) {
                    val existingPeriod = savedPeriodsByKey[window.periodKey]
                    val hasEnded = window.endMillis < referenceMillis
                    val isCurrentWindow = index == lastWindowIndex

                    if (existingPeriod != null && existingPeriod.isClosed) {
                        val closedSpent = existingPeriod.closedSpentRupees ?: 0L
                        runningCarryForward = BudgetCalculator.computeRolloverDelta(
                            rolloverMode = budget.rolloverMode,
                            effectiveBudgetRupees = existingPeriod.effectiveBudgetRupees,
                            spentRupees = closedSpent
                        )
                        continue
                    }

                    val matchingTxs = filterEligibleTransactionsForWindow(
                        budget = budget,
                        window = window,
                        activeCustomBudgets = activeCustomBudgets,
                        allTransactions = transactions,
                        assignments = assignments,
                        financialYearStartMonth = fyMonth
                    )
                    val spent = matchingTxs.sumOf { it.amountRupees }
                    val baseBudget = existingPeriod?.baseBudgetRupees?.takeIf { isCurrentWindow.not() }
                        ?: budget.amountRupees
                    val carried = existingPeriod?.carriedForwardRupees ?: runningCarryForward
                    val effective = baseBudget + carried

                    if (hasEnded) {
                        val closedEntity = BudgetPeriodEntity(
                            id = existingPeriod?.id ?: 0L,
                            budgetId = budget.id,
                            periodKey = window.periodKey,
                            periodLabel = window.periodLabel,
                            periodStartMillis = window.startMillis,
                            periodEndMillis = window.endMillis,
                            baseBudgetRupees = baseBudget,
                            carriedForwardRupees = carried,
                            effectiveBudgetRupees = effective,
                            closedSpentRupees = spent,
                            isClosed = true,
                            closedAtMillis = referenceMillis
                        )
                        budgetDao.upsertPeriod(closedEntity)
                        runningCarryForward = BudgetCalculator.computeRolloverDelta(
                            rolloverMode = budget.rolloverMode,
                            effectiveBudgetRupees = effective,
                            spentRupees = spent
                        )

                        if (budget.periodType == BudgetPeriodType.CUSTOM_RANGE && isCurrentWindow) {
                            budgetDao.updateBudget(
                                budget.copy(status = BudgetStatus.COMPLETED, updatedAtMillis = referenceMillis)
                            )
                        }
                    } else {
                        val openEntity = BudgetPeriodEntity(
                            id = existingPeriod?.id ?: 0L,
                            budgetId = budget.id,
                            periodKey = window.periodKey,
                            periodLabel = window.periodLabel,
                            periodStartMillis = window.startMillis,
                            periodEndMillis = window.endMillis,
                            baseBudgetRupees = budget.amountRupees,
                            carriedForwardRupees = carried,
                            effectiveBudgetRupees = budget.amountRupees + carried,
                            closedSpentRupees = null,
                            isClosed = false,
                            closedAtMillis = null
                        )
                        if (existingPeriod == null || existingPeriod != openEntity) {
                            budgetDao.upsertPeriod(openEntity)
                        }

                        if (isCurrentWindow) {
                            val alreadyTriggered = budgetDao
                                .getTriggeredThresholdsForPeriod(budget.id, window.periodKey)
                                .toSet()
                            val positiveLimit = (budget.amountRupees + carried).coerceAtLeast(0L)
                            val newlyCrossed = BudgetCalculator.evaluateNewlyCrossedThresholds(
                                spentRupees = spent,
                                effectiveLimitRupees = positiveLimit,
                                settings = settings,
                                alreadyTriggeredPercents = alreadyTriggered
                            )
                            val actualPercent = BudgetCalculator.computeUsagePercentage(spent, positiveLimit)
                            for (threshold in newlyCrossed) {
                                val message = buildAlertMessage(
                                    budgetName = budget.name,
                                    thresholdPercent = threshold,
                                    spentRupees = spent,
                                    effectiveLimitRupees = budget.amountRupees + carried
                                )
                                val alertEntity = BudgetAlertLogEntity(
                                    budgetId = budget.id,
                                    budgetName = budget.name,
                                    periodKey = window.periodKey,
                                    thresholdPercent = threshold,
                                    spentRupees = spent,
                                    effectiveLimitRupees = budget.amountRupees + carried,
                                    actualPercent = actualPercent,
                                    message = message,
                                    isRead = false,
                                    triggeredAtMillis = referenceMillis
                                )
                                val insertedId = budgetDao.insertAlertLog(alertEntity)
                                if (insertedId > 0L) {
                                    alertsToDispatch.add(alertEntity.copy(id = insertedId))
                                }
                            }
                        }
                    }
                }
            }
            alertsToDispatch
        }

        if (settingsSnapshot.notificationsEnabled && newlyTriggered.isNotEmpty()) {
            alertDispatcher.dispatchBudgetAlerts(newlyTriggered)
        }
        return newlyTriggered
    }

    private suspend fun validateBudgetFields(
        editingBudgetId: Long?,
        name: String,
        budgetType: BudgetType,
        amountRupees: Long,
        periodType: BudgetPeriodType,
        startDateMillis: Long,
        endDateMillis: Long?,
        categoryIds: Set<Long>
    ): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return "Budget name cannot be empty."
        if (trimmed.length > 50) return "Budget name must be 50 characters or fewer."
        if (amountRupees <= 0L) return "Budget amount must be greater than zero."

        if (periodType == BudgetPeriodType.CUSTOM_RANGE) {
            if (endDateMillis == null) return "Select an end date for a custom date range budget."
            if (DateTimeFormatter.startOfDayLocal(endDateMillis) < DateTimeFormatter.startOfDayLocal(startDateMillis)) {
                return "End date cannot be earlier than start date."
            }
        }

        val allBudgets = budgetDao.getAllBudgetsOnce()
        if (budgetType == BudgetType.OVERALL) {
            val conflictingOverall = allBudgets.firstOrNull {
                it.id != editingBudgetId &&
                    it.budgetType == BudgetType.OVERALL &&
                    it.status != BudgetStatus.COMPLETED
            }
            if (conflictingOverall != null) {
                return "An Overall Budget (${conflictingOverall.name}) already exists. Edit or delete it first."
            }
        } else {
            if (categoryIds.isEmpty()) {
                return "Select at least one expense category."
            }
            val expenseCategoryIds = getAllExpenseCategories().map { it.id }.toSet()
            if (categoryIds.any { it !in expenseCategoryIds }) {
                return "Selected categories must be valid expense categories."
            }
        }
        return null
    }

    fun computeSnapshotsForAnalytics(
        budgets: List<BudgetEntity>,
        savedPeriods: List<BudgetPeriodEntity>,
        settings: BudgetSettingsEntity,
        assignments: List<BudgetExpenseAssignmentEntity>,
        transactions: List<TransactionEntity>,
        financialYearStartMonth: Int,
        referenceMillis: Long
    ): List<BudgetProgressSnapshot> = computeAllBudgetSnapshots(
        budgets = budgets,
        savedPeriods = savedPeriods,
        settings = settings,
        assignments = assignments,
        transactions = transactions,
        financialYearStartMonth = financialYearStartMonth,
        referenceMillis = referenceMillis
    )

    private fun computeAllBudgetSnapshots(
        budgets: List<BudgetEntity>,
        savedPeriods: List<BudgetPeriodEntity>,
        settings: BudgetSettingsEntity,
        assignments: List<BudgetExpenseAssignmentEntity>,
        transactions: List<TransactionEntity>,
        financialYearStartMonth: Int,
        referenceMillis: Long
    ): List<BudgetProgressSnapshot> {
        if (budgets.isEmpty()) return emptyList()

        val periodsByBudget = savedPeriods
            .groupBy { it.budgetId }
            .mapValues { (_, list) -> list.associateBy { it.periodKey } }
        val assignmentMap = assignments.associate { it.transactionId to it.budgetId }
        val activeCustomBudgets = budgets.filter {
            it.status == BudgetStatus.ACTIVE && it.budgetType == BudgetType.CUSTOM
        }

        val currentWindowsById = budgets.associate { budget ->
            budget.id to BudgetCalculator.computePeriodForReference(budget, referenceMillis, financialYearStartMonth)
        }
        val overlappingIds = BudgetCalculator.resolveOverlappingTransactionIdsForCustomBudgets(
            transactions = transactions,
            customBudgets = activeCustomBudgets,
            windowsByBudgetId = currentWindowsById
        )

        return budgets.map { budget ->
            val budgetPeriodsMap = periodsByBudget[budget.id].orEmpty()
            val windows = BudgetCalculator.enumeratePeriodsUpTo(
                budget = budget,
                targetReferenceMillis = referenceMillis,
                financialYearStartMonth = financialYearStartMonth
            )

            var runningCarry = 0L
            var currentCarry = 0L
            var currentWindow = windows.last()
            for ((idx, window) in windows.withIndex()) {
                val saved = budgetPeriodsMap[window.periodKey]
                if (idx == windows.lastIndex) {
                    currentWindow = window
                    currentCarry = saved?.carriedForwardRupees ?: runningCarry
                } else if (saved != null && saved.isClosed) {
                    runningCarry = BudgetCalculator.computeRolloverDelta(
                        rolloverMode = budget.rolloverMode,
                        effectiveBudgetRupees = saved.effectiveBudgetRupees,
                        spentRupees = saved.closedSpentRupees ?: 0L
                    )
                } else {
                    val pastTxs = filterEligibleTransactionsForWindow(
                        budget = budget,
                        window = window,
                        activeCustomBudgets = activeCustomBudgets,
                        allTransactions = transactions,
                        assignments = assignmentMap,
                        financialYearStartMonth = financialYearStartMonth
                    )
                    val pastSpent = pastTxs.sumOf { it.amountRupees }
                    val pastBase = saved?.baseBudgetRupees ?: budget.amountRupees
                    val pastCarry = saved?.carriedForwardRupees ?: runningCarry
                    runningCarry = BudgetCalculator.computeRolloverDelta(
                        rolloverMode = budget.rolloverMode,
                        effectiveBudgetRupees = pastBase + pastCarry,
                        spentRupees = pastSpent
                    )
                }
            }

            val savedCurrent = budgetPeriodsMap[currentWindow.periodKey]
            val currentMatching = filterEligibleTransactionsForWindow(
                budget = budget,
                window = currentWindow,
                activeCustomBudgets = activeCustomBudgets,
                allTransactions = transactions,
                assignments = assignmentMap,
                financialYearStartMonth = financialYearStartMonth
            )

            BudgetCalculator.computeBudgetProgress(
                budget = budget,
                periodWindow = currentWindow,
                periodRecord = savedCurrent,
                carriedForwardRupees = currentCarry,
                matchingTransactions = currentMatching,
                settings = settings,
                overlappingTransactionIds = if (budget.budgetType == BudgetType.CUSTOM) overlappingIds else emptySet()
            )
        }
    }

    private fun filterEligibleTransactionsForWindow(
        budget: BudgetEntity,
        window: BudgetPeriodWindow,
        activeCustomBudgets: List<BudgetEntity>,
        allTransactions: List<TransactionEntity>,
        assignments: Map<Long, Long>,
        financialYearStartMonth: Int
    ): List<TransactionEntity> {
        val candidateTxs = allTransactions.filter { tx ->
            BudgetCalculator.isTransactionEligibleForBudget(tx, budget, window)
        }
        if (budget.budgetType != BudgetType.CUSTOM || candidateTxs.isEmpty()) {
            return candidateTxs
        }
        if (budget.status != BudgetStatus.ACTIVE || activeCustomBudgets.size <= 1) {
            return candidateTxs
        }

        val sortedCustom = activeCustomBudgets.sortedWith(
            compareBy<BudgetEntity> { it.priorityOrder }
                .thenBy { it.createdAtMillis }
                .thenBy { it.id }
        )

        return candidateTxs.filter { tx ->
            val matchingCustom = sortedCustom.filter { other ->
                val otherWindow = BudgetCalculator.computePeriodForReference(
                    budget = other,
                    referenceMillis = tx.transactionDateMillis,
                    financialYearStartMonth = financialYearStartMonth
                )
                BudgetCalculator.isTransactionEligibleForBudget(tx, other, otherWindow)
            }
            if (matchingCustom.size <= 1) {
                true
            } else {
                when (budget.overlapMode) {
                    BudgetOverlapMode.COUNT_EVERY_MATCHING -> true
                    BudgetOverlapMode.COUNT_SINGLE_SELECTED -> {
                        val explicitAssignedId = assignments[tx.id]
                        val winnerId = matchingCustom.firstOrNull { it.id == explicitAssignedId }?.id
                            ?: matchingCustom.first().id
                        budget.id == winnerId
                    }
                }
            }
        }
    }

    private fun buildOverlapReassignmentOptions(
        targetBudget: BudgetEntity,
        window: BudgetPeriodWindow,
        allBudgets: List<BudgetEntity>,
        transactions: List<TransactionEntity>,
        walletMap: Map<Long, WalletEntity>,
        assignments: List<BudgetExpenseAssignmentEntity>,
        financialYearStartMonth: Int
    ): List<OverlappingExpenseReassignmentOption> {
        val activeCustom = allBudgets.filter {
            it.status == BudgetStatus.ACTIVE && it.budgetType == BudgetType.CUSTOM
        }.sortedWith(
            compareBy<BudgetEntity> { it.priorityOrder }
                .thenBy { it.createdAtMillis }
                .thenBy { it.id }
        )
        if (activeCustom.size < 2) return emptyList()

        val assignmentMap = assignments.associate { it.transactionId to it.budgetId }
        return transactions
            .filter { BudgetCalculator.isTransactionEligibleForBudget(it, targetBudget, window) }
            .mapNotNull { tx ->
                val matching = activeCustom.filter { other ->
                    val otherWindow = BudgetCalculator.computePeriodForReference(
                        other,
                        tx.transactionDateMillis,
                        financialYearStartMonth
                    )
                    BudgetCalculator.isTransactionEligibleForBudget(tx, other, otherWindow)
                }
                if (matching.size < 2) return@mapNotNull null

                val explicit = assignmentMap[tx.id]
                val winnerId = matching.firstOrNull { it.id == explicit }?.id ?: matching.first().id
                val countingInTarget = when (targetBudget.overlapMode) {
                    BudgetOverlapMode.COUNT_EVERY_MATCHING -> true
                    BudgetOverlapMode.COUNT_SINGLE_SELECTED -> winnerId == targetBudget.id
                }
                OverlappingExpenseReassignmentOption(
                    transaction = tx,
                    walletName = walletMap[tx.walletId]?.name ?: "Wallet",
                    matchingCustomBudgets = matching,
                    assignedBudgetId = winnerId,
                    isCountingInThisBudget = countingInTarget
                )
            }
            .sortedByDescending { it.transaction.transactionDateMillis }
    }

    private fun buildAlertMessage(
        budgetName: String,
        thresholdPercent: Int,
        spentRupees: Long,
        effectiveLimitRupees: Long
    ): String {
        val spentText = CurrencyFormatter.formatRupees(spentRupees)
        val limitText = CurrencyFormatter.formatRupees(effectiveLimitRupees.coerceAtLeast(0L))
        return if (thresholdPercent >= BudgetCalculator.EXCEEDED_THRESHOLD_PERCENT) {
            "$budgetName exceeded its limit ($spentText spent of $limitText)."
        } else {
            "$budgetName reached $thresholdPercent% ($spentText of $limitText)."
        }
    }

    private data class BudgetStateInputs(
        val budgets: List<BudgetEntity>,
        val periods: List<BudgetPeriodEntity>,
        val settings: BudgetSettingsEntity,
        val assignments: List<BudgetExpenseAssignmentEntity>
    )
}
