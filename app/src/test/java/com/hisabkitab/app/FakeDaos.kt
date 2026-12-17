package com.hisabkitab.app

import com.hisabkitab.app.data.DefaultCategories
import com.hisabkitab.app.data.DefaultIncomeSources
import com.hisabkitab.app.database.DatabaseTransactionRunner
import com.hisabkitab.app.database.dao.BudgetDao
import com.hisabkitab.app.database.dao.CategoryDao
import com.hisabkitab.app.database.dao.IncomeSourceDao
import com.hisabkitab.app.database.dao.PocketMoneyDao
import com.hisabkitab.app.database.dao.RecurringDao
import com.hisabkitab.app.database.dao.ReportDao
import com.hisabkitab.app.database.dao.SavingsDao
import com.hisabkitab.app.database.dao.SavingsGoalDao
import com.hisabkitab.app.database.dao.TransactionDao
import com.hisabkitab.app.database.dao.WalletDao
import com.hisabkitab.app.models.BudgetAlertLogEntity
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetExpenseAssignmentEntity
import com.hisabkitab.app.models.BudgetPeriodEntity
import com.hisabkitab.app.models.BudgetSettingsEntity
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.GeneratedReportHistoryEntity
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.PocketMoneyAccountEntity
import com.hisabkitab.app.models.PocketMoneyActivityEntity
import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.models.PocketMoneySettingsEntity
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.models.RecurringExecutionEntity
import com.hisabkitab.app.models.RecurringExecutionStatus
import com.hisabkitab.app.models.RecurringSettingsEntity
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.RecurringTransactionEntity
import com.hisabkitab.app.models.ReportPreferencesEntity
import com.hisabkitab.app.models.ReportScheduleFrequency
import com.hisabkitab.app.models.SavedReportConfigurationEntity
import com.hisabkitab.app.models.SavingsActivityEntity
import com.hisabkitab.app.models.SavingsActivityType
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class FakeTransactionRunner : DatabaseTransactionRunner {
    override suspend fun <T> runInTransaction(block: suspend () -> T): T = block()
}

class FakeWalletDao(
    initialWallets: List<WalletEntity> = emptyList()
) : WalletDao {
    private val backingStore = MutableStateFlow(initialWallets)
    private var nextId = (initialWallets.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeAllWallets(): Flow<List<WalletEntity>> =
        backingStore.map { list ->
            list.sortedWith(
                compareByDescending<WalletEntity> { it.isActive }
                    .thenByDescending { it.createdAtMillis }
            )
        }

    override fun observeWalletById(walletId: Long): Flow<WalletEntity?> =
        backingStore.map { list -> list.firstOrNull { it.id == walletId } }

    override suspend fun getWalletById(walletId: Long): WalletEntity? =
        backingStore.value.firstOrNull { it.id == walletId }

    override suspend fun getAllWalletsOnce(): List<WalletEntity> =
        backingStore.value.sortedWith(
            compareByDescending<WalletEntity> { it.isActive }
                .thenByDescending { it.createdAtMillis }
        )

    override fun observeWalletCount(): Flow<Int> =
        backingStore.map { it.size }

    override suspend fun insertWallet(wallet: WalletEntity): Long {
        val assignedId = if (wallet.id == 0L) nextId++ else wallet.id
        if (backingStore.value.any { it.id == assignedId }) {
            throw IllegalStateException("Duplicate wallet ID: $assignedId")
        }
        val stored = wallet.copy(id = assignedId)
        backingStore.value = backingStore.value + stored
        if (assignedId >= nextId) nextId = assignedId + 1L
        return assignedId
    }

    override suspend fun updateWallet(wallet: WalletEntity): Int {
        var updated = 0
        backingStore.value = backingStore.value.map { existing ->
            if (existing.id == wallet.id) {
                updated = 1
                wallet
            } else {
                existing
            }
        }
        return updated
    }

    override suspend fun adjustBalanceMinor(walletId: Long, deltaMinor: Long): Int {
        var updated = 0
        backingStore.value = backingStore.value.map { existing ->
            if (existing.id == walletId) {
                updated = 1
                existing.copy(balanceMinor = existing.balanceMinor + deltaMinor)
            } else {
                existing
            }
        }
        return updated
    }

    override suspend fun setWalletActive(walletId: Long, isActive: Boolean): Int {
        var updated = 0
        backingStore.value = backingStore.value.map { existing ->
            if (existing.id == walletId) {
                updated = 1
                existing.copy(isActive = isActive)
            } else {
                existing
            }
        }
        return updated
    }

    override suspend fun deleteWalletById(walletId: Long): Int {
        val before = backingStore.value.size
        backingStore.value = backingStore.value.filterNot { it.id == walletId }
        return if (backingStore.value.size < before) 1 else 0
    }

    override suspend fun insertWalletsReplace(wallets: List<WalletEntity>) {
        val incomingIds = wallets.map { it.id }.toSet()
        backingStore.value = backingStore.value.filterNot { it.id in incomingIds } + wallets
        val maxId = backingStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextId) nextId = maxId + 1L
    }

    override suspend fun deleteAllWallets() {
        backingStore.value = emptyList()
    }

    fun snapshot(): List<WalletEntity> = backingStore.value
}

class FakeCategoryDao(
    initialCategories: List<CategoryEntity> = DefaultCategories.predefined
) : CategoryDao {
    private val backingStore = MutableStateFlow(initialCategories)
    private var nextId = (initialCategories.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeCategoriesByType(type: TransactionType): Flow<List<CategoryEntity>> =
        backingStore.map { list ->
            list.filter { it.type == type }
                .sortedWith(
                    compareByDescending<CategoryEntity> { it.isActive }
                        .thenByDescending { it.isDefault }
                        .thenBy { it.id }
                )
        }

    override fun observeActiveCategoriesByType(type: TransactionType): Flow<List<CategoryEntity>> =
        backingStore.map { list ->
            list.filter { it.type == type && it.isActive }
                .sortedWith(compareByDescending<CategoryEntity> { it.isDefault }.thenBy { it.id })
        }

    override fun observeAllCategories(): Flow<List<CategoryEntity>> =
        backingStore.map { list ->
            list.sortedWith(
                compareBy<CategoryEntity> { it.type.name }
                    .thenByDescending { it.isActive }
                    .thenByDescending { it.isDefault }
                    .thenBy { it.id }
            )
        }

    override suspend fun getAllCategoriesOnce(): List<CategoryEntity> =
        backingStore.value.sortedWith(
            compareBy<CategoryEntity> { it.type.name }
                .thenByDescending { it.isActive }
                .thenByDescending { it.isDefault }
                .thenBy { it.id }
        )

    override suspend fun getCategoryById(categoryId: Long): CategoryEntity? =
        backingStore.value.firstOrNull { it.id == categoryId }

    override suspend fun getCategoryByNameAndTypeIgnoreCase(name: String, type: TransactionType): CategoryEntity? =
        backingStore.value.firstOrNull {
            it.type == type && it.name.trim().equals(name.trim(), ignoreCase = true)
        }

    override suspend fun getCategoryCount(): Int = backingStore.value.size

    override suspend fun insertCategory(category: CategoryEntity): Long {
        val assigned = if (category.id == 0L) nextId++ else category.id
        backingStore.value = backingStore.value + category.copy(id = assigned)
        if (assigned >= nextId) nextId = assigned + 1L
        return assigned
    }

    override suspend fun insertCategories(categories: List<CategoryEntity>) {
        val existingIds = backingStore.value.map { it.id }.toSet()
        val toAdd = categories.filterNot { it.id in existingIds }
        backingStore.value = backingStore.value + toAdd
        val maxId = backingStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextId) nextId = maxId + 1L
    }

    override suspend fun updateCategory(category: CategoryEntity): Int {
        var count = 0
        backingStore.value = backingStore.value.map {
            if (it.id == category.id) {
                count = 1
                category
            } else {
                it
            }
        }
        return count
    }

    override suspend fun setCategoryActive(categoryId: Long, isActive: Boolean, updatedAtMillis: Long): Int {
        var count = 0
        backingStore.value = backingStore.value.map {
            if (it.id == categoryId) {
                count = 1
                it.copy(isActive = isActive, updatedAtMillis = updatedAtMillis)
            } else {
                it
            }
        }
        return count
    }

    override suspend fun deleteCategoryById(categoryId: Long): Int {
        val before = backingStore.value.size
        backingStore.value = backingStore.value.filterNot { it.id == categoryId }
        return if (backingStore.value.size < before) 1 else 0
    }

    override suspend fun insertCategoriesReplace(categories: List<CategoryEntity>) {
        val incomingIds = categories.map { it.id }.toSet()
        backingStore.value = backingStore.value.filterNot { it.id in incomingIds } + categories
        val maxId = backingStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextId) nextId = maxId + 1L
    }

    override suspend fun deleteAllCategories() {
        backingStore.value = emptyList()
    }
}

class FakeIncomeSourceDao(
    initialSources: List<IncomeSourceEntity> = DefaultIncomeSources.predefined
) : IncomeSourceDao {
    private val backingStore = MutableStateFlow(initialSources)
    private var nextId = (initialSources.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeAllIncomeSources(): Flow<List<IncomeSourceEntity>> =
        backingStore.map { list ->
            list.sortedWith(
                compareByDescending<IncomeSourceEntity> { it.isActive }
                    .thenByDescending { it.isDefault }
                    .thenBy { it.id }
            )
        }

    override fun observeActiveIncomeSources(): Flow<List<IncomeSourceEntity>> =
        backingStore.map { list ->
            list.filter { it.isActive }
                .sortedWith(compareByDescending<IncomeSourceEntity> { it.isDefault }.thenBy { it.id })
        }

    override suspend fun getAllIncomeSourcesOnce(): List<IncomeSourceEntity> =
        backingStore.value.sortedWith(
            compareByDescending<IncomeSourceEntity> { it.isActive }
                .thenByDescending { it.isDefault }
                .thenBy { it.id }
        )

    override suspend fun getIncomeSourceById(sourceId: Long): IncomeSourceEntity? =
        backingStore.value.firstOrNull { it.id == sourceId }

    override suspend fun getIncomeSourceByNameIgnoreCase(name: String): IncomeSourceEntity? =
        backingStore.value.firstOrNull { it.name.trim().equals(name.trim(), ignoreCase = true) }

    override suspend fun getIncomeSourceCount(): Int = backingStore.value.size

    override suspend fun insertIncomeSource(source: IncomeSourceEntity): Long {
        val assigned = if (source.id == 0L) nextId++ else source.id
        backingStore.value = backingStore.value + source.copy(id = assigned)
        if (assigned >= nextId) nextId = assigned + 1L
        return assigned
    }

    override suspend fun insertIncomeSources(sources: List<IncomeSourceEntity>) {
        val existingIds = backingStore.value.map { it.id }.toSet()
        val toAdd = sources.filterNot { it.id in existingIds }
        backingStore.value = backingStore.value + toAdd
        val maxId = backingStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextId) nextId = maxId + 1L
    }

    override suspend fun updateIncomeSource(source: IncomeSourceEntity): Int {
        var count = 0
        backingStore.value = backingStore.value.map {
            if (it.id == source.id) {
                count = 1
                source
            } else {
                it
            }
        }
        return count
    }

    override suspend fun setIncomeSourceActive(sourceId: Long, isActive: Boolean, updatedAtMillis: Long): Int {
        var count = 0
        backingStore.value = backingStore.value.map {
            if (it.id == sourceId) {
                count = 1
                it.copy(isActive = isActive, updatedAtMillis = updatedAtMillis)
            } else {
                it
            }
        }
        return count
    }

    override suspend fun deleteIncomeSourceById(sourceId: Long): Int {
        val before = backingStore.value.size
        backingStore.value = backingStore.value.filterNot { it.id == sourceId }
        return if (backingStore.value.size < before) 1 else 0
    }

    override suspend fun insertIncomeSourcesReplace(sources: List<IncomeSourceEntity>) {
        val incomingIds = sources.map { it.id }.toSet()
        backingStore.value = backingStore.value.filterNot { it.id in incomingIds } + sources
        val maxId = backingStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextId) nextId = maxId + 1L
    }

    override suspend fun deleteAllIncomeSources() {
        backingStore.value = emptyList()
    }
}

class FakeTransactionDao(
    initialTransactions: List<TransactionEntity> = emptyList()
) : TransactionDao {
    private val backingStore = MutableStateFlow(initialTransactions)
    private var nextId = (initialTransactions.maxOfOrNull { it.id } ?: 0L) + 1L

    private fun List<TransactionEntity>.sortedActive(): List<TransactionEntity> =
        filter { !it.isDeleted }
            .sortedWith(
                compareByDescending<TransactionEntity> { it.transactionDateMillis }
                    .thenByDescending { it.createdAtMillis }
            )

    override fun observeAllTransactions(): Flow<List<TransactionEntity>> =
        backingStore.map { it.sortedActive() }

    override suspend fun getAllActiveTransactionsOnce(): List<TransactionEntity> =
        backingStore.value.sortedActive()

    override fun observeRecentTransactions(limit: Int): Flow<List<TransactionEntity>> =
        backingStore.map { it.sortedActive().take(limit) }

    override fun observeFilteredTransactions(
        searchQuery: String,
        type: TransactionType?,
        walletId: Long?,
        categoryId: Long?,
        startDateMillis: Long?,
        endDateMillis: Long?
    ): Flow<List<TransactionEntity>> =
        backingStore.map { list ->
            val q = searchQuery.trim().lowercase()
            list.sortedActive().filter { tx ->
                (type == null || tx.type == type) &&
                    (walletId == null || tx.walletId == walletId) &&
                    (categoryId == null || tx.categoryId == categoryId) &&
                    (startDateMillis == null || tx.transactionDateMillis >= startDateMillis) &&
                    (endDateMillis == null || tx.transactionDateMillis <= endDateMillis) &&
                    (
                        q.isEmpty() ||
                            (tx.description?.lowercase()?.contains(q) == true) ||
                            tx.categoryName.lowercase().contains(q)
                        )
            }
        }

    override suspend fun getTransactionById(transactionId: Long): TransactionEntity? =
        backingStore.value.firstOrNull { it.id == transactionId }

    override fun observeTransactionCount(): Flow<Int> =
        backingStore.map { list -> list.count { !it.isDeleted } }

    override fun observeTotalIncomeRupees(): Flow<Long> =
        backingStore.map { list ->
            list.filter { !it.isDeleted && it.type == TransactionType.INCOME }
                .sumOf { it.amountRupees }
        }

    override fun observeTotalExpenseRupees(): Flow<Long> =
        backingStore.map { list ->
            list.filter { !it.isDeleted && it.type == TransactionType.EXPENSE }
                .sumOf { it.amountRupees }
        }

    override fun observeTransactionCountForWallet(walletId: Long): Flow<Int> =
        backingStore.map { list -> list.count { it.walletId == walletId } }

    override suspend fun countTransactionsForWallet(walletId: Long): Int =
        backingStore.value.count { it.walletId == walletId }

    override suspend fun insertTransaction(transaction: TransactionEntity): Long {
        val id = if (transaction.id == 0L) nextId++ else transaction.id
        backingStore.value = backingStore.value + transaction.copy(id = id)
        if (id >= nextId) nextId = id + 1L
        return id
    }

    override suspend fun updateTransaction(transaction: TransactionEntity): Int {
        var updated = 0
        backingStore.value = backingStore.value.map { existing ->
            if (existing.id == transaction.id) {
                updated = 1
                transaction
            } else {
                existing
            }
        }
        return updated
    }

    override suspend fun markSoftDeleted(transactionId: Long, deletedAtMillis: Long): Int {
        var updated = 0
        backingStore.value = backingStore.value.map { existing ->
            if (existing.id == transactionId && !existing.isDeleted) {
                updated = 1
                existing.copy(isDeleted = true, deletedAtMillis = deletedAtMillis)
            } else {
                existing
            }
        }
        return updated
    }

    override suspend fun restoreSoftDeleted(transactionId: Long): Int {
        var updated = 0
        backingStore.value = backingStore.value.map { existing ->
            if (existing.id == transactionId && existing.isDeleted) {
                updated = 1
                existing.copy(isDeleted = false, deletedAtMillis = null)
            } else {
                existing
            }
        }
        return updated
    }

    override suspend fun permanentlyDeleteSoftDeletedById(transactionId: Long): Int {
        val before = backingStore.value.size
        backingStore.value = backingStore.value.filterNot { it.id == transactionId && it.isDeleted }
        return if (backingStore.value.size < before) 1 else 0
    }

    override suspend fun purgeSoftDeletedTransactions(): Int {
        val before = backingStore.value.size
        backingStore.value = backingStore.value.filterNot { it.isDeleted }
        return before - backingStore.value.size
    }

    override suspend fun countTransactionsByCategoryId(categoryId: Long): Int =
        backingStore.value.count { it.categoryId == categoryId }

    override suspend fun countTransactionsByIncomeSourceId(incomeSourceId: Long): Int =
        backingStore.value.count { it.incomeSourceId == incomeSourceId }

    override suspend fun reassignCategory(
        oldCategoryId: Long,
        newCategoryId: Long,
        newCategoryName: String,
        updatedAtMillis: Long
    ): Int {
        var count = 0
        backingStore.value = backingStore.value.map {
            if (it.categoryId == oldCategoryId) {
                count++
                it.copy(categoryId = newCategoryId, categoryName = newCategoryName, updatedAtMillis = updatedAtMillis)
            } else {
                it
            }
        }
        return count
    }

    override suspend fun reassignIncomeSource(
        oldSourceId: Long,
        newSourceId: Long,
        newSourceName: String,
        updatedAtMillis: Long
    ): Int {
        var count = 0
        backingStore.value = backingStore.value.map {
            if (it.incomeSourceId == oldSourceId) {
                count++
                it.copy(incomeSourceId = newSourceId, incomeSourceName = newSourceName, updatedAtMillis = updatedAtMillis)
            } else {
                it
            }
        }
        return count
    }

    override suspend fun getAllTransactionsIncludingDeletedOnce(): List<TransactionEntity> =
        backingStore.value.sortedBy { it.id }

    override suspend fun insertTransactionsReplace(transactions: List<TransactionEntity>) {
        val incomingIds = transactions.map { it.id }.toSet()
        backingStore.value = backingStore.value.filterNot { it.id in incomingIds } + transactions
        val maxId = backingStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextId) nextId = maxId + 1L
    }

    override suspend fun deleteAllTransactions() {
        backingStore.value = emptyList()
    }

    fun snapshot(): List<TransactionEntity> = backingStore.value
}

class FakeBudgetDao(
    initialBudgets: List<BudgetEntity> = emptyList(),
    initialSettings: BudgetSettingsEntity = BudgetSettingsEntity()
) : BudgetDao {
    private val budgetsStore = MutableStateFlow(initialBudgets)
    private val periodsStore = MutableStateFlow<List<BudgetPeriodEntity>>(emptyList())
    private val settingsStore = MutableStateFlow<BudgetSettingsEntity?>(initialSettings)
    private val alertsStore = MutableStateFlow<List<BudgetAlertLogEntity>>(emptyList())
    private val assignmentsStore = MutableStateFlow<List<BudgetExpenseAssignmentEntity>>(emptyList())

    private var nextBudgetId = (initialBudgets.maxOfOrNull { it.id } ?: 0L) + 1L
    private var nextPeriodId = 1L
    private var nextAlertId = 1L

    override fun observeAllBudgets(): Flow<List<BudgetEntity>> =
        budgetsStore.map { list ->
            list.sortedWith(compareBy<BudgetEntity> { it.priorityOrder }.thenByDescending { it.createdAtMillis })
        }

    override suspend fun getAllBudgetsOnce(): List<BudgetEntity> =
        budgetsStore.value.sortedWith(
            compareBy<BudgetEntity> { it.priorityOrder }.thenByDescending { it.createdAtMillis }
        )

    override fun observeBudgetById(id: Long): Flow<BudgetEntity?> =
        budgetsStore.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getBudgetById(id: Long): BudgetEntity? =
        budgetsStore.value.firstOrNull { it.id == id }

    override fun observeBudgetCount(): Flow<Int> = budgetsStore.map { it.size }

    override suspend fun insertBudget(budget: BudgetEntity): Long {
        val assignedId = if (budget.id == 0L) nextBudgetId++ else budget.id
        budgetsStore.value = budgetsStore.value.filterNot { it.id == assignedId } + budget.copy(id = assignedId)
        if (assignedId >= nextBudgetId) nextBudgetId = assignedId + 1L
        return assignedId
    }

    override suspend fun updateBudget(budget: BudgetEntity): Int {
        var count = 0
        budgetsStore.value = budgetsStore.value.map { existing ->
            if (existing.id == budget.id) {
                count = 1
                budget
            } else {
                existing
            }
        }
        return count
    }

    override suspend fun deleteBudgetById(id: Long): Int {
        val before = budgetsStore.value.size
        budgetsStore.value = budgetsStore.value.filterNot { it.id == id }
        if (budgetsStore.value.size < before) {
            periodsStore.value = periodsStore.value.filterNot { it.budgetId == id }
            alertsStore.value = alertsStore.value.filterNot { it.budgetId == id }
            assignmentsStore.value = assignmentsStore.value.filterNot { it.budgetId == id }
            return 1
        }
        return 0
    }

    override fun observeAllPeriods(): Flow<List<BudgetPeriodEntity>> =
        periodsStore.map { it.sortedByDescending { p -> p.periodStartMillis } }

    override fun observePeriodsForBudget(budgetId: Long): Flow<List<BudgetPeriodEntity>> =
        periodsStore.map { list ->
            list.filter { it.budgetId == budgetId }.sortedByDescending { it.periodStartMillis }
        }

    override suspend fun getPeriodsForBudgetOnce(budgetId: Long): List<BudgetPeriodEntity> =
        periodsStore.value.filter { it.budgetId == budgetId }.sortedBy { it.periodStartMillis }

    override suspend fun upsertPeriod(period: BudgetPeriodEntity): Long {
        val existingByKey = periodsStore.value.firstOrNull {
            it.budgetId == period.budgetId && it.periodKey == period.periodKey
        }
        val assignedId = when {
            period.id != 0L -> period.id
            existingByKey != null -> existingByKey.id
            else -> nextPeriodId++
        }
        val stored = period.copy(id = assignedId)
        periodsStore.value = periodsStore.value.filterNot {
            it.id == assignedId || (it.budgetId == period.budgetId && it.periodKey == period.periodKey)
        } + stored
        if (assignedId >= nextPeriodId) nextPeriodId = assignedId + 1L
        return assignedId
    }

    override suspend fun upsertPeriods(periods: List<BudgetPeriodEntity>) {
        periods.forEach { upsertPeriod(it) }
    }

    override fun observeBudgetSettings(): Flow<BudgetSettingsEntity?> = settingsStore

    override suspend fun getBudgetSettings(): BudgetSettingsEntity? = settingsStore.value

    override suspend fun upsertBudgetSettings(settings: BudgetSettingsEntity) {
        settingsStore.value = settings
    }

    override fun observeRecentAlerts(limit: Int): Flow<List<BudgetAlertLogEntity>> =
        alertsStore.map { list -> list.sortedByDescending { it.triggeredAtMillis }.take(limit) }

    override fun observeUnreadAlertCount(): Flow<Int> =
        alertsStore.map { list -> list.count { !it.isRead } }

    override fun observeAlertsForBudget(budgetId: Long): Flow<List<BudgetAlertLogEntity>> =
        alertsStore.map { list ->
            list.filter { it.budgetId == budgetId }.sortedByDescending { it.triggeredAtMillis }
        }

    override suspend fun getTriggeredThresholdsForPeriod(budgetId: Long, periodKey: String): List<Int> =
        alertsStore.value
            .filter { it.budgetId == budgetId && it.periodKey == periodKey }
            .map { it.thresholdPercent }

    override suspend fun insertAlertLog(log: BudgetAlertLogEntity): Long {
        val duplicate = alertsStore.value.any {
            it.budgetId == log.budgetId &&
                it.periodKey == log.periodKey &&
                it.thresholdPercent == log.thresholdPercent
        }
        if (duplicate) return -1L
        val id = if (log.id == 0L) nextAlertId++ else log.id
        alertsStore.value = alertsStore.value + log.copy(id = id)
        if (id >= nextAlertId) nextAlertId = id + 1L
        return id
    }

    override suspend fun markAllAlertsRead(): Int {
        var count = 0
        alertsStore.value = alertsStore.value.map {
            if (!it.isRead) {
                count++
                it.copy(isRead = true)
            } else {
                it
            }
        }
        return count
    }

    override suspend fun markAlertRead(alertId: Long): Int {
        var count = 0
        alertsStore.value = alertsStore.value.map {
            if (it.id == alertId && !it.isRead) {
                count = 1
                it.copy(isRead = true)
            } else {
                it
            }
        }
        return count
    }

    override fun observeAllExpenseAssignments(): Flow<List<BudgetExpenseAssignmentEntity>> = assignmentsStore

    override suspend fun getExpenseAssignmentsOnce(): List<BudgetExpenseAssignmentEntity> = assignmentsStore.value

    override suspend fun upsertExpenseAssignment(assignment: BudgetExpenseAssignmentEntity) {
        assignmentsStore.value = assignmentsStore.value.filterNot {
            it.transactionId == assignment.transactionId
        } + assignment
    }

    override suspend fun deleteExpenseAssignment(transactionId: Long) {
        assignmentsStore.value = assignmentsStore.value.filterNot { it.transactionId == transactionId }
    }

    override suspend fun getAllPeriodsOnce(): List<BudgetPeriodEntity> =
        periodsStore.value.sortedBy { it.id }

    override suspend fun getAllAlertsOnce(): List<BudgetAlertLogEntity> =
        alertsStore.value.sortedBy { it.id }

    override suspend fun insertBudgetsReplace(budgets: List<BudgetEntity>) {
        val incomingIds = budgets.map { it.id }.toSet()
        budgetsStore.value = budgetsStore.value.filterNot { it.id in incomingIds } + budgets
        val maxId = budgetsStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextBudgetId) nextBudgetId = maxId + 1L
    }

    override suspend fun insertPeriodsReplace(periods: List<BudgetPeriodEntity>) {
        val incomingIds = periods.map { it.id }.toSet()
        periodsStore.value = periodsStore.value.filterNot { it.id in incomingIds } + periods
        val maxId = periodsStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextPeriodId) nextPeriodId = maxId + 1L
    }

    override suspend fun insertAlertLogsReplace(logs: List<BudgetAlertLogEntity>) {
        val incomingIds = logs.map { it.id }.toSet()
        alertsStore.value = alertsStore.value.filterNot { it.id in incomingIds } + logs
        val maxId = alertsStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextAlertId) nextAlertId = maxId + 1L
    }

    override suspend fun insertExpenseAssignmentsReplace(assignments: List<BudgetExpenseAssignmentEntity>) {
        val incomingIds = assignments.map { it.transactionId }.toSet()
        assignmentsStore.value = assignmentsStore.value.filterNot { it.transactionId in incomingIds } + assignments
    }

    override suspend fun deleteAllExpenseAssignments() {
        assignmentsStore.value = emptyList()
    }

    override suspend fun deleteAllAlertLogs() {
        alertsStore.value = emptyList()
    }

    override suspend fun deleteAllPeriods() {
        periodsStore.value = emptyList()
    }

    override suspend fun deleteAllBudgets() {
        budgetsStore.value = emptyList()
    }

    override suspend fun deleteAllBudgetSettings() {
        settingsStore.value = null
    }

    fun snapshotBudgets(): List<BudgetEntity> = budgetsStore.value
    fun snapshotPeriods(): List<BudgetPeriodEntity> = periodsStore.value
    fun snapshotAlerts(): List<BudgetAlertLogEntity> = alertsStore.value
}

class FakeSavingsGoalDao(
    initialGoals: List<SavingsGoalEntity> = emptyList()
) : SavingsGoalDao {
    private val backingStore = MutableStateFlow(initialGoals)
    private var nextId = (initialGoals.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeAllSavingsGoals(): Flow<List<SavingsGoalEntity>> =
        backingStore.map { list ->
            list.sortedWith(
                compareBy<SavingsGoalEntity> { it.status.ordinal }
                    .thenByDescending { it.createdAtMillis }
            )
        }

    override fun observeGoalById(goalId: Long): Flow<SavingsGoalEntity?> =
        backingStore.map { list -> list.firstOrNull { it.id == goalId } }

    override suspend fun getGoalById(goalId: Long): SavingsGoalEntity? =
        backingStore.value.firstOrNull { it.id == goalId }

    override suspend fun getAllGoalsOnce(): List<SavingsGoalEntity> =
        backingStore.value.sortedByDescending { it.createdAtMillis }

    override fun observeSavingsGoalCount(): Flow<Int> =
        backingStore.map { it.size }

    override suspend fun insertSavingsGoal(goal: SavingsGoalEntity): Long {
        val id = if (goal.id == 0L) nextId++ else goal.id
        backingStore.value = backingStore.value + goal.copy(id = id)
        if (id >= nextId) nextId = id + 1L
        return id
    }

    override suspend fun updateSavingsGoal(goal: SavingsGoalEntity): Int {
        var updated = 0
        backingStore.value = backingStore.value.map { existing ->
            if (existing.id == goal.id) {
                updated = 1
                goal
            } else {
                existing
            }
        }
        return updated
    }

    override suspend fun adjustGoalSavedAmount(
        goalId: Long,
        deltaRupees: Long,
        updatedAtMillis: Long
    ): Int {
        var updated = 0
        backingStore.value = backingStore.value.map { existing ->
            if (existing.id == goalId) {
                updated = 1
                existing.copy(
                    savedAmountRupees = existing.savedAmountRupees + deltaRupees,
                    updatedAtMillis = updatedAtMillis
                )
            } else {
                existing
            }
        }
        return updated
    }

    override suspend fun deleteSavingsGoalById(id: Long): Int {
        val before = backingStore.value.size
        backingStore.value = backingStore.value.filterNot { it.id == id }
        return if (backingStore.value.size < before) 1 else 0
    }

    override suspend fun insertGoalsReplace(goals: List<SavingsGoalEntity>) {
        val incomingIds = goals.map { it.id }.toSet()
        backingStore.value = backingStore.value.filterNot { it.id in incomingIds } + goals
        val maxId = backingStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextId) nextId = maxId + 1L
    }

    override suspend fun deleteAllGoals() {
        backingStore.value = emptyList()
    }

    fun snapshot(): List<SavingsGoalEntity> = backingStore.value
}

class FakeSavingsDao(
    initialSettings: SavingsSettingsEntity = SavingsSettingsEntity(),
    initialActivities: List<SavingsActivityEntity> = emptyList()
) : SavingsDao {
    private val settingsStore = MutableStateFlow<SavingsSettingsEntity?>(initialSettings)
    private val activitiesStore = MutableStateFlow(initialActivities)
    private var nextId = (initialActivities.maxOfOrNull { it.id } ?: 0L) + 1L

    private fun List<SavingsActivityEntity>.sortedRecent(): List<SavingsActivityEntity> =
        sortedWith(
            compareByDescending<SavingsActivityEntity> { it.activityDateMillis }
                .thenByDescending { it.createdAtMillis }
        )

    override fun observeSavingsSettings(): Flow<SavingsSettingsEntity?> = settingsStore

    override suspend fun getSavingsSettings(): SavingsSettingsEntity? = settingsStore.value

    override suspend fun upsertSavingsSettings(settings: SavingsSettingsEntity) {
        settingsStore.value = settings
    }

    override fun observeRecentSavingsActivities(limit: Int): Flow<List<SavingsActivityEntity>> =
        activitiesStore.map { it.sortedRecent().take(limit) }

    override fun observeAllSavingsActivities(): Flow<List<SavingsActivityEntity>> =
        activitiesStore.map { it.sortedRecent() }

    override suspend fun getAllSavingsActivitiesOnce(): List<SavingsActivityEntity> =
        activitiesStore.value.sortedRecent()

    override fun observeFilteredSavingsActivities(
        searchQuery: String,
        activityType: SavingsActivityType?,
        goalId: Long?,
        startDateMillis: Long?,
        endDateMillis: Long?
    ): Flow<List<SavingsActivityEntity>> =
        activitiesStore.map { list ->
            val q = searchQuery.trim().lowercase()
            list.sortedRecent().filter { act ->
                (activityType == null || act.activityType == activityType) &&
                    (goalId == null || act.goalId == goalId) &&
                    (startDateMillis == null || act.activityDateMillis >= startDateMillis) &&
                    (endDateMillis == null || act.activityDateMillis <= endDateMillis) &&
                    (
                        q.isEmpty() ||
                            (act.description?.lowercase()?.contains(q) == true) ||
                            (act.goalName?.lowercase()?.contains(q) == true) ||
                            (act.sourceWalletName?.lowercase()?.contains(q) == true) ||
                            (act.destinationWalletName?.lowercase()?.contains(q) == true)
                        )
            }
        }

    override fun observeActivitiesForGoal(goalId: Long): Flow<List<SavingsActivityEntity>> =
        activitiesStore.map { list ->
            list.filter { it.goalId == goalId }.sortedRecent()
        }

    override suspend fun insertSavingsActivity(activity: SavingsActivityEntity): Long {
        val id = if (activity.id == 0L) nextId++ else activity.id
        activitiesStore.value = activitiesStore.value + activity.copy(id = id)
        if (id >= nextId) nextId = id + 1L
        return id
    }

    override suspend fun getAllocationForTransaction(transactionId: Long): SavingsActivityEntity? =
        activitiesStore.value.firstOrNull {
            it.sourceTransactionId == transactionId &&
                it.activityType == SavingsActivityType.AUTO_ALLOCATION
        }

    override suspend fun getReversalsForTransaction(transactionId: Long): List<SavingsActivityEntity> =
        activitiesStore.value.filter {
            it.sourceTransactionId == transactionId &&
                it.activityType == SavingsActivityType.ALLOCATION_REVERSAL
        }

    override suspend fun countActivitiesForWallet(walletId: Long): Int =
        activitiesStore.value.count {
            it.sourceWalletId == walletId || it.destinationWalletId == walletId
        }

    override fun observeActivityCountForWallet(walletId: Long): Flow<Int> =
        activitiesStore.map { list ->
            list.count { it.sourceWalletId == walletId || it.destinationWalletId == walletId }
        }

    override suspend fun insertActivitiesReplace(activities: List<SavingsActivityEntity>) {
        val incomingIds = activities.map { it.id }.toSet()
        activitiesStore.value = activitiesStore.value.filterNot { it.id in incomingIds } + activities
        val maxId = activitiesStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextId) nextId = maxId + 1L
    }

    override suspend fun deleteAllActivities() {
        activitiesStore.value = emptyList()
    }

    override suspend fun deleteAllSettings() {
        settingsStore.value = null
    }

    fun snapshotActivities(): List<SavingsActivityEntity> = activitiesStore.value
}

class FakeReportDao(
    initialPreferences: ReportPreferencesEntity = ReportPreferencesEntity()
) : ReportDao {
    private val configsStore = MutableStateFlow<List<SavedReportConfigurationEntity>>(emptyList())
    private val historyStore = MutableStateFlow<List<GeneratedReportHistoryEntity>>(emptyList())
    private val prefsStore = MutableStateFlow<ReportPreferencesEntity?>(initialPreferences)
    private var nextConfigId = 1L
    private var nextHistoryId = 1L

    override fun observeSavedConfigurations(): Flow<List<SavedReportConfigurationEntity>> =
        configsStore.map { it.sortedByDescending { c -> c.updatedAtMillis } }

    override suspend fun getConfigurationById(id: Long): SavedReportConfigurationEntity? =
        configsStore.value.firstOrNull { it.id == id }

    override suspend fun insertConfiguration(config: SavedReportConfigurationEntity): Long {
        val assigned = if (config.id == 0L) nextConfigId++ else config.id
        configsStore.value = configsStore.value.filterNot { it.id == assigned } + config.copy(id = assigned)
        if (assigned >= nextConfigId) nextConfigId = assigned + 1L
        return assigned
    }

    override suspend fun updateConfiguration(config: SavedReportConfigurationEntity): Int {
        var count = 0
        configsStore.value = configsStore.value.map {
            if (it.id == config.id) {
                count = 1
                config
            } else {
                it
            }
        }
        return count
    }

    override suspend fun deleteConfigurationById(id: Long): Int {
        val before = configsStore.value.size
        configsStore.value = configsStore.value.filterNot { it.id == id }
        return if (configsStore.value.size < before) 1 else 0
    }

    override fun observeReportHistory(): Flow<List<GeneratedReportHistoryEntity>> =
        historyStore.map { it.sortedByDescending { h -> h.generatedAtMillis } }

    override suspend fun getReportHistoryById(id: Long): GeneratedReportHistoryEntity? =
        historyStore.value.firstOrNull { it.id == id }

    override suspend fun findAutoGeneratedReportForPeriod(
        frequency: ReportScheduleFrequency,
        periodKey: String
    ): GeneratedReportHistoryEntity? =
        historyStore.value.firstOrNull {
            it.isAutoGenerated && it.scheduleFrequency == frequency && it.periodKey == periodKey
        }

    override suspend fun getExpiredReportHistory(cutoffMillis: Long): List<GeneratedReportHistoryEntity> =
        historyStore.value.filter { it.generatedAtMillis < cutoffMillis }

    override suspend fun insertReportHistory(entry: GeneratedReportHistoryEntity): Long {
        val assigned = if (entry.id == 0L) nextHistoryId++ else entry.id
        historyStore.value = historyStore.value.filterNot { it.id == assigned } + entry.copy(id = assigned)
        if (assigned >= nextHistoryId) nextHistoryId = assigned + 1L
        return assigned
    }

    override suspend fun updateReportHistory(entry: GeneratedReportHistoryEntity): Int {
        var count = 0
        historyStore.value = historyStore.value.map {
            if (it.id == entry.id) {
                count = 1
                entry
            } else {
                it
            }
        }
        return count
    }

    override suspend fun deleteReportHistoryById(id: Long): Int {
        val before = historyStore.value.size
        historyStore.value = historyStore.value.filterNot { it.id == id }
        return if (historyStore.value.size < before) 1 else 0
    }

    override suspend fun deleteExpiredReportHistory(cutoffMillis: Long): Int {
        val before = historyStore.value.size
        historyStore.value = historyStore.value.filterNot { it.generatedAtMillis < cutoffMillis }
        return before - historyStore.value.size
    }

    override fun observeReportPreferences(): Flow<ReportPreferencesEntity?> = prefsStore

    override suspend fun getReportPreferences(): ReportPreferencesEntity? = prefsStore.value

    override suspend fun upsertReportPreferences(preferences: ReportPreferencesEntity) {
        prefsStore.value = preferences
    }

    override suspend fun getAllConfigurationsOnce(): List<SavedReportConfigurationEntity> =
        configsStore.value.sortedBy { it.id }

    override suspend fun getAllReportHistoryOnce(): List<GeneratedReportHistoryEntity> =
        historyStore.value.sortedBy { it.id }

    override suspend fun insertConfigurationsReplace(configs: List<SavedReportConfigurationEntity>) {
        val incomingIds = configs.map { it.id }.toSet()
        configsStore.value = configsStore.value.filterNot { it.id in incomingIds } + configs
        val maxId = configsStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextConfigId) nextConfigId = maxId + 1L
    }

    override suspend fun insertReportHistoryReplace(entries: List<GeneratedReportHistoryEntity>) {
        val incomingIds = entries.map { it.id }.toSet()
        historyStore.value = historyStore.value.filterNot { it.id in incomingIds } + entries
        val maxId = historyStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextHistoryId) nextHistoryId = maxId + 1L
    }

    override suspend fun deleteAllReportHistory() {
        historyStore.value = emptyList()
    }

    override suspend fun deleteAllConfigurations() {
        configsStore.value = emptyList()
    }

    override suspend fun deleteAllReportPreferences() {
        prefsStore.value = null
    }
}

class FakePocketMoneyDao(
    initialAccount: PocketMoneyAccountEntity? = null,
    initialSubWallets: List<PocketMoneySubWalletEntity> = emptyList(),
    initialSettings: PocketMoneySettingsEntity? = null,
    initialActivities: List<PocketMoneyActivityEntity> = emptyList()
) : PocketMoneyDao {
    private val accountStore = MutableStateFlow(initialAccount)
    private val subWalletsStore = MutableStateFlow(initialSubWallets)
    private val settingsStore = MutableStateFlow(initialSettings)
    private val activitiesStore = MutableStateFlow(initialActivities)
    private var nextSubWalletId = (initialSubWallets.maxOfOrNull { it.id } ?: 0L) + 1L
    private var nextActivityId = (initialActivities.maxOfOrNull { it.id } ?: 0L) + 1L

    private fun List<PocketMoneySubWalletEntity>.sortedSubs(): List<PocketMoneySubWalletEntity> =
        sortedWith(
            compareByDescending<PocketMoneySubWalletEntity> { it.isActive }
                .thenBy { it.sortOrder }
                .thenBy { it.createdAtMillis }
                .thenBy { it.id }
        )

    private fun List<PocketMoneyActivityEntity>.sortedActs(): List<PocketMoneyActivityEntity> =
        sortedWith(
            compareByDescending<PocketMoneyActivityEntity> { it.activityDateMillis }
                .thenByDescending { it.createdAtMillis }
                .thenByDescending { it.id }
        )

    override fun observeAccount(): Flow<PocketMoneyAccountEntity?> = accountStore

    override suspend fun getAccount(): PocketMoneyAccountEntity? = accountStore.value

    override suspend fun upsertAccount(account: PocketMoneyAccountEntity) {
        accountStore.value = account
    }

    override suspend fun adjustMainBalanceRupees(deltaRupees: Long, updatedAtMillis: Long): Int {
        val current = accountStore.value ?: return 0
        accountStore.value = current.copy(
            mainBalanceRupees = current.mainBalanceRupees + deltaRupees,
            updatedAtMillis = updatedAtMillis
        )
        return 1
    }

    override fun observeAllSubWallets(): Flow<List<PocketMoneySubWalletEntity>> =
        subWalletsStore.map { it.sortedSubs() }

    override suspend fun getAllSubWalletsOnce(): List<PocketMoneySubWalletEntity> =
        subWalletsStore.value.sortedSubs()

    override fun observeSubWalletById(subWalletId: Long): Flow<PocketMoneySubWalletEntity?> =
        subWalletsStore.map { list -> list.firstOrNull { it.id == subWalletId } }

    override suspend fun getSubWalletById(subWalletId: Long): PocketMoneySubWalletEntity? =
        subWalletsStore.value.firstOrNull { it.id == subWalletId }

    override suspend fun getSubWalletByName(name: String): PocketMoneySubWalletEntity? =
        subWalletsStore.value.firstOrNull { it.name.trim().equals(name.trim(), ignoreCase = true) }

    override suspend fun insertSubWallet(subWallet: PocketMoneySubWalletEntity): Long {
        val id = if (subWallet.id == 0L) nextSubWalletId++ else subWallet.id
        subWalletsStore.value = subWalletsStore.value + subWallet.copy(id = id)
        if (id >= nextSubWalletId) nextSubWalletId = id + 1L
        return id
    }

    override suspend fun insertSubWalletsIgnore(subWallets: List<PocketMoneySubWalletEntity>) {
        val current = subWalletsStore.value.toMutableList()
        subWallets.forEach { sw ->
            val exists = current.any {
                it.id == sw.id || it.name.trim().equals(sw.name.trim(), ignoreCase = true)
            }
            if (!exists) {
                val id = if (sw.id == 0L) nextSubWalletId++ else sw.id
                current.add(sw.copy(id = id))
                if (id >= nextSubWalletId) nextSubWalletId = id + 1L
            }
        }
        subWalletsStore.value = current
    }

    override suspend fun updateSubWallet(subWallet: PocketMoneySubWalletEntity): Int {
        var count = 0
        subWalletsStore.value = subWalletsStore.value.map {
            if (it.id == subWallet.id) {
                count = 1
                subWallet
            } else {
                it
            }
        }
        return count
    }

    override suspend fun adjustSubWalletBalanceRupees(
        subWalletId: Long,
        deltaRupees: Long,
        updatedAtMillis: Long
    ): Int {
        var count = 0
        subWalletsStore.value = subWalletsStore.value.map {
            if (it.id == subWalletId) {
                count = 1
                it.copy(
                    balanceRupees = it.balanceRupees + deltaRupees,
                    updatedAtMillis = updatedAtMillis
                )
            } else {
                it
            }
        }
        return count
    }

    override suspend fun setSubWalletActive(
        subWalletId: Long,
        isActive: Boolean,
        updatedAtMillis: Long
    ): Int {
        var count = 0
        subWalletsStore.value = subWalletsStore.value.map {
            if (it.id == subWalletId) {
                count = 1
                it.copy(isActive = isActive, updatedAtMillis = updatedAtMillis)
            } else {
                it
            }
        }
        return count
    }

    override suspend fun deleteSubWalletById(subWalletId: Long): Int {
        val before = subWalletsStore.value.size
        subWalletsStore.value = subWalletsStore.value.filterNot { it.id == subWalletId }
        return if (subWalletsStore.value.size < before) 1 else 0
    }

    override fun observeSettings(): Flow<PocketMoneySettingsEntity?> = settingsStore

    override suspend fun getSettings(): PocketMoneySettingsEntity? = settingsStore.value

    override suspend fun upsertSettings(settings: PocketMoneySettingsEntity) {
        settingsStore.value = settings
    }

    override fun observeAllActivities(): Flow<List<PocketMoneyActivityEntity>> =
        activitiesStore.map { it.sortedActs() }

    override suspend fun getAllActivitiesOnce(): List<PocketMoneyActivityEntity> =
        activitiesStore.value.sortedActs()

    override fun observeRecentActivities(limit: Int): Flow<List<PocketMoneyActivityEntity>> =
        activitiesStore.map { it.sortedActs().take(limit) }

    override suspend fun getActivityById(activityId: Long): PocketMoneyActivityEntity? =
        activitiesStore.value.firstOrNull { it.id == activityId }

    override suspend fun insertActivity(activity: PocketMoneyActivityEntity): Long {
        val id = if (activity.id == 0L) nextActivityId++ else activity.id
        activitiesStore.value = activitiesStore.value + activity.copy(id = id)
        if (id >= nextActivityId) nextActivityId = id + 1L
        return id
    }

    override suspend fun updateActivity(activity: PocketMoneyActivityEntity): Int {
        var count = 0
        activitiesStore.value = activitiesStore.value.map {
            if (it.id == activity.id) {
                count = 1
                activity
            } else {
                it
            }
        }
        return count
    }

    override suspend fun deleteActivityById(activityId: Long): Int {
        val before = activitiesStore.value.size
        activitiesStore.value = activitiesStore.value.filterNot { it.id == activityId }
        return if (activitiesStore.value.size < before) 1 else 0
    }

    override suspend fun getIncomeAllocationForTransaction(transactionId: Long): PocketMoneyActivityEntity? =
        activitiesStore.value.firstOrNull {
            it.sourceTransactionId == transactionId &&
                it.activityType == PocketMoneyActivityType.INCOME_ALLOCATION
        }

    override suspend fun getAllocationReversalsForTransaction(transactionId: Long): List<PocketMoneyActivityEntity> =
        activitiesStore.value.filter {
            it.sourceTransactionId == transactionId &&
                it.activityType == PocketMoneyActivityType.ALLOCATION_REVERSAL
        }

    override suspend fun countActivitiesForWallet(walletId: Long): Int =
        activitiesStore.value.count { it.sourceWalletId == walletId }

    override fun observeActivityCountForWallet(walletId: Long): Flow<Int> =
        activitiesStore.map { list -> list.count { it.sourceWalletId == walletId } }

    override suspend fun countActivitiesForSubWallet(subWalletId: Long): Int =
        activitiesStore.value.count { it.subWalletId == subWalletId || it.targetSubWalletId == subWalletId }

    override fun observeTotalSpentRupees(): Flow<Long> =
        activitiesStore.map { list ->
            list.filter { it.activityType == PocketMoneyActivityType.SPENDING }.sumOf { it.amountRupees }
        }

    override suspend fun detachSubWalletSourceReferences(subWalletId: Long): Int {
        var count = 0
        activitiesStore.value = activitiesStore.value.map {
            if (it.subWalletId == subWalletId) {
                count++
                it.copy(subWalletId = null)
            } else {
                it
            }
        }
        return count
    }

    override suspend fun detachSubWalletTargetReferences(subWalletId: Long): Int {
        var count = 0
        activitiesStore.value = activitiesStore.value.map {
            if (it.targetSubWalletId == subWalletId) {
                count++
                it.copy(targetSubWalletId = null)
            } else {
                it
            }
        }
        return count
    }

    override fun observeTotalPocketMoneyBalanceRupees(): Flow<Long> =
        combine(accountStore, subWalletsStore) { acc, subs ->
            (acc?.mainBalanceRupees ?: 0L) + subs.sumOf { it.balanceRupees }
        }

    override suspend fun countActivitiesByCategoryId(categoryId: Long): Int =
        activitiesStore.value.count { it.categoryId == categoryId }

    override suspend fun reassignActivityCategory(
        oldCategoryId: Long,
        newCategoryId: Long,
        newCategoryName: String,
        updatedAtMillis: Long
    ): Int {
        var count = 0
        activitiesStore.value = activitiesStore.value.map {
            if (it.categoryId == oldCategoryId) {
                count++
                it.copy(categoryId = newCategoryId, categoryName = newCategoryName, updatedAtMillis = updatedAtMillis)
            } else {
                it
            }
        }
        return count
    }

    override suspend fun insertSubWalletsReplace(subWallets: List<PocketMoneySubWalletEntity>) {
        val incomingIds = subWallets.map { it.id }.toSet()
        subWalletsStore.value = subWalletsStore.value.filterNot { it.id in incomingIds } + subWallets
        val maxId = subWalletsStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextSubWalletId) nextSubWalletId = maxId + 1L
    }

    override suspend fun insertActivitiesReplace(activities: List<PocketMoneyActivityEntity>) {
        val incomingIds = activities.map { it.id }.toSet()
        activitiesStore.value = activitiesStore.value.filterNot { it.id in incomingIds } + activities
        val maxId = activitiesStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextActivityId) nextActivityId = maxId + 1L
    }

    override suspend fun deleteAllActivities() {
        activitiesStore.value = emptyList()
    }

    override suspend fun deleteAllSettings() {
        settingsStore.value = null
    }

    override suspend fun deleteAllSubWallets() {
        subWalletsStore.value = emptyList()
    }

    override suspend fun deleteAllAccount() {
        accountStore.value = null
    }
}

class FakeRecurringDao(
    initialSchedules: List<RecurringTransactionEntity> = emptyList(),
    initialExecutions: List<RecurringExecutionEntity> = emptyList(),
    initialSettings: RecurringSettingsEntity? = RecurringSettingsEntity()
) : RecurringDao {
    private val schedulesStore = MutableStateFlow(initialSchedules)
    private val executionsStore = MutableStateFlow(initialExecutions)
    private val settingsStore = MutableStateFlow(initialSettings)
    private var nextScheduleId = (initialSchedules.maxOfOrNull { it.id } ?: 0L) + 1L
    private var nextExecutionId = (initialExecutions.maxOfOrNull { it.id } ?: 0L) + 1L

    private fun List<RecurringTransactionEntity>.sortedSchedules(): List<RecurringTransactionEntity> =
        sortedWith(
            compareBy<RecurringTransactionEntity> { it.status.ordinal }
                .thenBy { it.nextDueDateMillis ?: Long.MAX_VALUE }
                .thenByDescending { it.updatedAtMillis }
        )

    private fun List<RecurringExecutionEntity>.sortedExecs(): List<RecurringExecutionEntity> =
        sortedWith(
            compareByDescending<RecurringExecutionEntity> { it.scheduledDateMillis }
                .thenByDescending { it.updatedAtMillis }
                .thenByDescending { it.id }
        )

    override fun observeAllSchedules(): Flow<List<RecurringTransactionEntity>> =
        schedulesStore.map { it.sortedSchedules() }

    override suspend fun getAllSchedulesOnce(): List<RecurringTransactionEntity> =
        schedulesStore.value.sortedBy { it.id }

    override suspend fun getSchedulesByStatusOnce(status: RecurringStatus): List<RecurringTransactionEntity> =
        schedulesStore.value
            .filter { it.status == status }
            .sortedBy { it.nextDueDateMillis ?: Long.MAX_VALUE }

    override fun observeScheduleById(recurringId: Long): Flow<RecurringTransactionEntity?> =
        schedulesStore.map { list -> list.firstOrNull { it.id == recurringId } }

    override suspend fun getScheduleById(recurringId: Long): RecurringTransactionEntity? =
        schedulesStore.value.firstOrNull { it.id == recurringId }

    override suspend fun insertSchedule(entity: RecurringTransactionEntity): Long {
        val id = if (entity.id == 0L) nextScheduleId++ else entity.id
        schedulesStore.value = schedulesStore.value + entity.copy(id = id)
        if (id >= nextScheduleId) nextScheduleId = id + 1L
        return id
    }

    override suspend fun updateSchedule(entity: RecurringTransactionEntity): Int {
        var count = 0
        schedulesStore.value = schedulesStore.value.map {
            if (it.id == entity.id) {
                count = 1
                entity
            } else {
                it
            }
        }
        return count
    }

    override suspend fun deleteScheduleById(recurringId: Long): Int {
        val before = schedulesStore.value.size
        schedulesStore.value = schedulesStore.value.filterNot { it.id == recurringId }
        val deleted = if (schedulesStore.value.size < before) 1 else 0
        if (deleted == 1) {
            executionsStore.value = executionsStore.value.map {
                if (it.recurringId == recurringId) it.copy(recurringId = null) else it
            }
        }
        return deleted
    }

    override fun observeRecentExecutions(limit: Int): Flow<List<RecurringExecutionEntity>> =
        executionsStore.map { it.sortedExecs().take(limit) }

    override fun observeExecutionsForSchedule(recurringId: Long): Flow<List<RecurringExecutionEntity>> =
        executionsStore.map { list -> list.filter { it.recurringId == recurringId }.sortedExecs() }

    override suspend fun getExecutionForOccurrence(
        recurringId: Long,
        scheduledDateMillis: Long
    ): RecurringExecutionEntity? =
        executionsStore.value.firstOrNull {
            it.recurringId == recurringId && it.scheduledDateMillis == scheduledDateMillis
        }

    override suspend fun getExecutionById(executionId: Long): RecurringExecutionEntity? =
        executionsStore.value.firstOrNull { it.id == executionId }

    override suspend fun getExecutionsByStatusesOnce(
        statuses: List<RecurringExecutionStatus>
    ): List<RecurringExecutionEntity> =
        executionsStore.value
            .filter { it.status in statuses }
            .sortedWith(compareBy<RecurringExecutionEntity> { it.scheduledDateMillis }.thenBy { it.id })

    override suspend fun getAllExecutionsOnce(): List<RecurringExecutionEntity> =
        executionsStore.value.sortedExecs()

    override suspend fun insertExecutionIgnore(entity: RecurringExecutionEntity): Long {
        if (entity.recurringId != null &&
            executionsStore.value.any {
                it.recurringId == entity.recurringId && it.scheduledDateMillis == entity.scheduledDateMillis
            }
        ) {
            return -1L
        }
        val id = if (entity.id == 0L) nextExecutionId++ else entity.id
        executionsStore.value = executionsStore.value + entity.copy(id = id)
        if (id >= nextExecutionId) nextExecutionId = id + 1L
        return id
    }

    override suspend fun updateExecution(entity: RecurringExecutionEntity): Int {
        var count = 0
        executionsStore.value = executionsStore.value.map {
            if (it.id == entity.id) {
                count = 1
                entity
            } else {
                it
            }
        }
        return count
    }

    override fun observeSettings(): Flow<RecurringSettingsEntity?> = settingsStore

    override suspend fun getSettings(): RecurringSettingsEntity? = settingsStore.value

    override suspend fun upsertSettings(settings: RecurringSettingsEntity) {
        settingsStore.value = settings
    }

    override suspend fun countSchedulesByCategoryId(categoryId: Long): Int =
        schedulesStore.value.count { it.categoryId == categoryId }

    override suspend fun countSchedulesByIncomeSourceId(incomeSourceId: Long): Int =
        schedulesStore.value.count { it.incomeSourceId == incomeSourceId }

    override suspend fun reassignScheduleCategory(
        oldCategoryId: Long,
        newCategoryId: Long,
        newCategoryName: String,
        updatedAtMillis: Long
    ): Int {
        var count = 0
        schedulesStore.value = schedulesStore.value.map {
            if (it.categoryId == oldCategoryId) {
                count++
                it.copy(categoryId = newCategoryId, categoryNameSnapshot = newCategoryName, updatedAtMillis = updatedAtMillis)
            } else {
                it
            }
        }
        return count
    }

    override suspend fun reassignScheduleIncomeSource(
        oldSourceId: Long,
        newSourceId: Long,
        newSourceName: String,
        updatedAtMillis: Long
    ): Int {
        var count = 0
        schedulesStore.value = schedulesStore.value.map {
            if (it.incomeSourceId == oldSourceId) {
                count++
                it.copy(incomeSourceId = newSourceId, incomeSourceNameSnapshot = newSourceName, updatedAtMillis = updatedAtMillis)
            } else {
                it
            }
        }
        return count
    }

    override suspend fun insertSchedulesReplace(schedules: List<RecurringTransactionEntity>) {
        val incomingIds = schedules.map { it.id }.toSet()
        schedulesStore.value = schedulesStore.value.filterNot { it.id in incomingIds } + schedules
        val maxId = schedulesStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextScheduleId) nextScheduleId = maxId + 1L
    }

    override suspend fun insertExecutionsReplace(executions: List<RecurringExecutionEntity>) {
        val incomingIds = executions.map { it.id }.toSet()
        executionsStore.value = executionsStore.value.filterNot { it.id in incomingIds } + executions
        val maxId = executionsStore.value.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextExecutionId) nextExecutionId = maxId + 1L
    }

    override suspend fun deleteAllExecutions() {
        executionsStore.value = emptyList()
    }

    override suspend fun deleteAllSchedules() {
        schedulesStore.value = emptyList()
    }

    override suspend fun deleteAllSettings() {
        settingsStore.value = null
    }
}
