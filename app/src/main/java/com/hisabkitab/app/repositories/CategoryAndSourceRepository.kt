package com.hisabkitab.app.repositories

import com.hisabkitab.app.data.DefaultCategories
import com.hisabkitab.app.data.DefaultIncomeSources
import com.hisabkitab.app.database.DatabaseTransactionRunner
import com.hisabkitab.app.database.dao.BudgetDao
import com.hisabkitab.app.database.dao.CategoryDao
import com.hisabkitab.app.database.dao.IncomeSourceDao
import com.hisabkitab.app.database.dao.PocketMoneyDao
import com.hisabkitab.app.database.dao.RecurringDao
import com.hisabkitab.app.database.dao.TransactionDao
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.utilities.BudgetCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

enum class CatalogSectionKind {
    INCOME_CATEGORY,
    INCOME_SOURCE,
    EXPENSE_CATEGORY
}

data class CatalogUsageSummary(
    val transactionCount: Int = 0,
    val recurringCount: Int = 0,
    val budgetCount: Int = 0,
    val pocketMoneyCount: Int = 0,
    val totalAmountRupees: Long = 0L
) {
    val totalLinkedReferences: Int
        get() = transactionCount + recurringCount + budgetCount + pocketMoneyCount
}

sealed interface CatalogSaveResult {
    data class Success(val id: Long, val message: String) : CatalogSaveResult
    data class ValidationError(val message: String) : CatalogSaveResult
    data object NotFound : CatalogSaveResult
}

data class SafeDeleteReplacementOption(
    val id: Long,
    val name: String,
    val iconKey: String,
    val color: WalletColor
)

data class SafeDeletePreview(
    val kind: CatalogSectionKind,
    val itemId: Long,
    val itemName: String,
    val isPredefined: Boolean,
    val usage: CatalogUsageSummary,
    val replacementOptions: List<SafeDeleteReplacementOption>
) {
    val hasLinkedRecords: Boolean
        get() = usage.totalLinkedReferences > 0
}

sealed interface SafeDeleteDisposition {
    data object RequireDecisionIfLinked : SafeDeleteDisposition
    data class ReassignTo(val targetId: Long) : SafeDeleteDisposition
    data object KeepHistoricalSnapshotOnly : SafeDeleteDisposition
}

sealed interface SafeDeleteResult {
    data class Deleted(val reassignedCount: Int, val message: String) : SafeDeleteResult
    data class RequiresConfirmation(val preview: SafeDeletePreview) : SafeDeleteResult
    data class ValidationError(val message: String) : SafeDeleteResult
    data object NotFound : SafeDeleteResult
}

class CategoryAndSourceRepository(
    private val categoryDao: CategoryDao,
    private val incomeSourceDao: IncomeSourceDao,
    private val transactionDao: TransactionDao,
    private val recurringDao: RecurringDao,
    private val budgetDao: BudgetDao,
    private val pocketMoneyDao: PocketMoneyDao? = null,
    private val transactionRunner: DatabaseTransactionRunner,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    val allCategories: Flow<List<CategoryEntity>> = flow {
        ensureDefaultsSeeded()
        emitAll(categoryDao.observeAllCategories())
    }

    val incomeCategories: Flow<List<CategoryEntity>> = allCategories
        .map { list -> list.filter { it.type == TransactionType.INCOME } }

    val expenseCategories: Flow<List<CategoryEntity>> = allCategories
        .map { list -> list.filter { it.type == TransactionType.EXPENSE } }

    val activeIncomeCategories: Flow<List<CategoryEntity>> = incomeCategories
        .map { list -> list.filter { it.isActive } }

    val activeExpenseCategories: Flow<List<CategoryEntity>> = expenseCategories
        .map { list -> list.filter { it.isActive } }

    val incomeSources: Flow<List<IncomeSourceEntity>> = flow {
        ensureDefaultsSeeded()
        emitAll(incomeSourceDao.observeAllIncomeSources())
    }

    val activeIncomeSources: Flow<List<IncomeSourceEntity>> = incomeSources
        .map { list -> list.filter { it.isActive } }

    val categoryUsageMap: Flow<Map<Long, CatalogUsageSummary>> = combine(
        transactionDao.observeAllTransactions(),
        recurringDao.observeAllSchedules(),
        budgetDao.observeAllBudgets(),
        pocketMoneyDao?.observeAllActivities() ?: flow { emit(emptyList()) }
    ) { txs, schedules, budgets, pmActivities ->
        val txGroups = txs.filter { !it.isDeleted && it.categoryId != null }
            .groupBy { it.categoryId!! }
        val scheduleGroups = schedules.filter { it.categoryId != null }
            .groupBy { it.categoryId!! }
        val pmGroups = pmActivities.filter { it.categoryId != null }
            .groupBy { it.categoryId!! }
        val budgetCounts = mutableMapOf<Long, Int>()
        budgets.forEach { budget ->
            BudgetCalculator.parseIdCsv(budget.categoryIdsCsv).forEach { catId ->
                budgetCounts[catId] = (budgetCounts[catId] ?: 0) + 1
            }
        }

        val allIds = txGroups.keys + scheduleGroups.keys + pmGroups.keys + budgetCounts.keys
        allIds.associateWith { id ->
            val catTxs = txGroups[id].orEmpty()
            val catPms = pmGroups[id].orEmpty()
            CatalogUsageSummary(
                transactionCount = catTxs.size,
                recurringCount = scheduleGroups[id]?.size ?: 0,
                budgetCount = budgetCounts[id] ?: 0,
                pocketMoneyCount = catPms.size,
                totalAmountRupees = catTxs.sumOf { it.amountRupees } + catPms.sumOf { it.amountRupees }
            )
        }
    }

    val incomeSourceUsageMap: Flow<Map<Long, CatalogUsageSummary>> = combine(
        transactionDao.observeAllTransactions(),
        recurringDao.observeAllSchedules()
    ) { txs, schedules ->
        val txGroups = txs.filter {
            !it.isDeleted && it.type == TransactionType.INCOME && it.incomeSourceId != null
        }.groupBy { it.incomeSourceId!! }
        val scheduleGroups = schedules.filter {
            it.type == TransactionType.INCOME && it.incomeSourceId != null
        }.groupBy { it.incomeSourceId!! }

        val allIds = txGroups.keys + scheduleGroups.keys
        allIds.associateWith { id ->
            val srcTxs = txGroups[id].orEmpty()
            CatalogUsageSummary(
                transactionCount = srcTxs.size,
                recurringCount = scheduleGroups[id]?.size ?: 0,
                totalAmountRupees = srcTxs.sumOf { it.amountRupees }
            )
        }
    }

    suspend fun ensureDefaultsSeeded() {
        val existingCats = categoryDao.getAllCategoriesOnce()
        val existingCatKeys = existingCats.map { it.name.trim().lowercase() to it.type }.toSet()
        val existingCatIds = existingCats.map { it.id }.toSet()
        val missingCats = DefaultCategories.predefined.filter { cat ->
            cat.id !in existingCatIds && (cat.name.trim().lowercase() to cat.type) !in existingCatKeys
        }
        if (missingCats.isNotEmpty()) {
            categoryDao.insertCategories(missingCats)
        }

        val existingSources = incomeSourceDao.getAllIncomeSourcesOnce()
        val existingSourceNames = existingSources.map { it.name.trim().lowercase() }.toSet()
        val existingSourceIds = existingSources.map { it.id }.toSet()
        val missingSources = DefaultIncomeSources.predefined.filter { src ->
            src.id !in existingSourceIds && src.name.trim().lowercase() !in existingSourceNames
        }
        if (missingSources.isNotEmpty()) {
            incomeSourceDao.insertIncomeSources(missingSources)
        }
    }

    suspend fun createCategory(
        name: String,
        type: TransactionType,
        iconKey: String,
        color: WalletColor,
        isActive: Boolean = true
    ): CatalogSaveResult {
        if (type != TransactionType.INCOME && type != TransactionType.EXPENSE) {
            return CatalogSaveResult.ValidationError("Category must belong to Income or Expense.")
        }
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return CatalogSaveResult.ValidationError("Category name cannot be empty.")
        }
        if (trimmed.length > 40) {
            return CatalogSaveResult.ValidationError("Category name must be 40 characters or fewer.")
        }

        ensureDefaultsSeeded()
        val duplicate = categoryDao.getCategoryByNameAndTypeIgnoreCase(trimmed, type)
        if (duplicate != null) {
            return CatalogSaveResult.ValidationError("A category named \"$trimmed\" already exists.")
        }

        val now = clock()
        val insertedId = categoryDao.insertCategory(
            CategoryEntity(
                name = trimmed,
                type = type,
                iconKey = iconKey.trim().ifEmpty { "category" },
                color = color,
                isDefault = false,
                isPredefined = false,
                isActive = isActive,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        return CatalogSaveResult.Success(insertedId, "Added \"$trimmed\" category.")
    }

    suspend fun updateCategory(
        categoryId: Long,
        name: String,
        iconKey: String,
        color: WalletColor,
        isActive: Boolean
    ): CatalogSaveResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return CatalogSaveResult.ValidationError("Category name cannot be empty.")
        }
        if (trimmed.length > 40) {
            return CatalogSaveResult.ValidationError("Category name must be 40 characters or fewer.")
        }

        val existing = categoryDao.getCategoryById(categoryId)
            ?: return CatalogSaveResult.NotFound

        val duplicate = categoryDao.getCategoryByNameAndTypeIgnoreCase(trimmed, existing.type)
        if (duplicate != null && duplicate.id != categoryId) {
            return CatalogSaveResult.ValidationError("Another category named \"$trimmed\" already exists.")
        }

        if (!isActive && existing.isActive) {
            val activeCountSameType = categoryDao.getAllCategoriesOnce()
                .count { it.type == existing.type && it.isActive && it.id != categoryId }
            if (activeCountSameType == 0) {
                return CatalogSaveResult.ValidationError("Keep at least one active category in this section.")
            }
        }

        // Update only the master category entity so historical transaction snapshots remain intact.
        categoryDao.updateCategory(
            existing.copy(
                name = trimmed,
                iconKey = iconKey.trim().ifEmpty { existing.iconKey },
                color = color,
                isActive = isActive,
                updatedAtMillis = clock()
            )
        )
        return CatalogSaveResult.Success(categoryId, "Updated \"$trimmed\".")
    }

    suspend fun setCategoryActive(categoryId: Long, isActive: Boolean): CatalogSaveResult {
        val existing = categoryDao.getCategoryById(categoryId)
            ?: return CatalogSaveResult.NotFound
        if (!isActive && existing.isActive) {
            val activeCountSameType = categoryDao.getAllCategoriesOnce()
                .count { it.type == existing.type && it.isActive && it.id != categoryId }
            if (activeCountSameType == 0) {
                return CatalogSaveResult.ValidationError("Keep at least one active category in this section.")
            }
        }
        categoryDao.setCategoryActive(categoryId, isActive, clock())
        return CatalogSaveResult.Success(
            id = categoryId,
            message = if (isActive) "${existing.name} activated." else "${existing.name} deactivated."
        )
    }

    suspend fun createIncomeSource(
        name: String,
        iconKey: String,
        color: WalletColor,
        description: String? = null,
        isActive: Boolean = true
    ): CatalogSaveResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return CatalogSaveResult.ValidationError("Income source name cannot be empty.")
        }
        if (trimmed.length > 40) {
            return CatalogSaveResult.ValidationError("Income source name must be 40 characters or fewer.")
        }

        ensureDefaultsSeeded()
        val duplicate = incomeSourceDao.getIncomeSourceByNameIgnoreCase(trimmed)
        if (duplicate != null) {
            return CatalogSaveResult.ValidationError("An income source named \"$trimmed\" already exists.")
        }

        val now = clock()
        val insertedId = incomeSourceDao.insertIncomeSource(
            IncomeSourceEntity(
                name = trimmed,
                iconKey = iconKey.trim().ifEmpty { "payments" },
                color = color,
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                isDefault = false,
                isPredefined = false,
                isActive = isActive,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        return CatalogSaveResult.Success(insertedId, "Added \"$trimmed\" income source.")
    }

    suspend fun updateIncomeSource(
        sourceId: Long,
        name: String,
        iconKey: String,
        color: WalletColor,
        description: String? = null,
        isActive: Boolean
    ): CatalogSaveResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return CatalogSaveResult.ValidationError("Income source name cannot be empty.")
        }
        if (trimmed.length > 40) {
            return CatalogSaveResult.ValidationError("Income source name must be 40 characters or fewer.")
        }

        val existing = incomeSourceDao.getIncomeSourceById(sourceId)
            ?: return CatalogSaveResult.NotFound

        val duplicate = incomeSourceDao.getIncomeSourceByNameIgnoreCase(trimmed)
        if (duplicate != null && duplicate.id != sourceId) {
            return CatalogSaveResult.ValidationError("Another income source named \"$trimmed\" already exists.")
        }

        // Update only the master source entity so historical transaction snapshots remain intact.
        incomeSourceDao.updateIncomeSource(
            existing.copy(
                name = trimmed,
                iconKey = iconKey.trim().ifEmpty { existing.iconKey },
                color = color,
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                isActive = isActive,
                updatedAtMillis = clock()
            )
        )
        return CatalogSaveResult.Success(sourceId, "Updated \"$trimmed\".")
    }

    suspend fun setIncomeSourceActive(sourceId: Long, isActive: Boolean): CatalogSaveResult {
        val existing = incomeSourceDao.getIncomeSourceById(sourceId)
            ?: return CatalogSaveResult.NotFound
        incomeSourceDao.setIncomeSourceActive(sourceId, isActive, clock())
        return CatalogSaveResult.Success(
            id = sourceId,
            message = if (isActive) "${existing.name} activated." else "${existing.name} deactivated."
        )
    }

    suspend fun buildCategoryDeletePreview(categoryId: Long): SafeDeletePreview? {
        val target = categoryDao.getCategoryById(categoryId) ?: return null
        val txCount = transactionDao.countTransactionsByCategoryId(categoryId)
        val recurringCount = recurringDao.countSchedulesByCategoryId(categoryId)
        val pmCount = pocketMoneyDao?.countActivitiesByCategoryId(categoryId) ?: 0
        val linkedBudgets = budgetDao.getAllBudgetsOnce()
            .filter { categoryId in BudgetCalculator.parseIdCsv(it.categoryIdsCsv) }

        val activeTxsAmount = transactionDao.getAllActiveTransactionsOnce()
            .filter { !it.isDeleted && it.categoryId == categoryId }
            .sumOf { it.amountRupees }
        val activePmAmount = pocketMoneyDao?.getAllActivitiesOnce()
            ?.filter { it.categoryId == categoryId }
            ?.sumOf { it.amountRupees } ?: 0L

        val replacements = categoryDao.getAllCategoriesOnce()
            .filter { it.id != categoryId && it.type == target.type && it.isActive }
            .map {
                SafeDeleteReplacementOption(
                    id = it.id,
                    name = it.name,
                    iconKey = it.iconKey,
                    color = it.color
                )
            }

        return SafeDeletePreview(
            kind = if (target.type == TransactionType.INCOME) {
                CatalogSectionKind.INCOME_CATEGORY
            } else {
                CatalogSectionKind.EXPENSE_CATEGORY
            },
            itemId = target.id,
            itemName = target.name,
            isPredefined = target.isPredefined || target.isDefault,
            usage = CatalogUsageSummary(
                transactionCount = txCount,
                recurringCount = recurringCount,
                budgetCount = linkedBudgets.size,
                pocketMoneyCount = pmCount,
                totalAmountRupees = activeTxsAmount + activePmAmount
            ),
            replacementOptions = replacements
        )
    }

    suspend fun deleteCategorySafely(
        categoryId: Long,
        disposition: SafeDeleteDisposition = SafeDeleteDisposition.RequireDecisionIfLinked
    ): SafeDeleteResult = transactionRunner.runInTransaction {
        val target = categoryDao.getCategoryById(categoryId)
            ?: return@runInTransaction SafeDeleteResult.NotFound

        val allCategoriesSameType = categoryDao.getAllCategoriesOnce().filter { it.type == target.type }
        if (allCategoriesSameType.size <= 1) {
            return@runInTransaction SafeDeleteResult.ValidationError(
                "At least one category must remain in this section."
            )
        }

        val preview = buildCategoryDeletePreview(categoryId)
            ?: return@runInTransaction SafeDeleteResult.NotFound
        val linkedBudgets = budgetDao.getAllBudgetsOnce()
            .filter { categoryId in BudgetCalculator.parseIdCsv(it.categoryIdsCsv) }

        val now = clock()
        var reassignedCount = 0

        if (preview.hasLinkedRecords) {
            when (disposition) {
                SafeDeleteDisposition.RequireDecisionIfLinked -> {
                    return@runInTransaction SafeDeleteResult.RequiresConfirmation(preview)
                }

                is SafeDeleteDisposition.ReassignTo -> {
                    val replacement = categoryDao.getCategoryById(disposition.targetId)
                        ?: return@runInTransaction SafeDeleteResult.ValidationError("Replacement category was not found.")
                    if (replacement.id == categoryId) {
                        return@runInTransaction SafeDeleteResult.ValidationError("Choose a different category for reassignment.")
                    }
                    if (replacement.type != target.type) {
                        return@runInTransaction SafeDeleteResult.ValidationError("Replacement category must belong to the same section.")
                    }
                    if (!replacement.isActive) {
                        return@runInTransaction SafeDeleteResult.ValidationError("Replacement category must be active.")
                    }

                    reassignedCount += transactionDao.reassignCategory(
                        oldCategoryId = categoryId,
                        newCategoryId = replacement.id,
                        newCategoryName = replacement.name,
                        updatedAtMillis = now
                    )
                    reassignedCount += recurringDao.reassignScheduleCategory(
                        oldCategoryId = categoryId,
                        newCategoryId = replacement.id,
                        newCategoryName = replacement.name,
                        updatedAtMillis = now
                    )
                    reassignedCount += pocketMoneyDao?.reassignActivityCategory(
                        oldCategoryId = categoryId,
                        newCategoryId = replacement.id,
                        newCategoryName = replacement.name,
                        updatedAtMillis = now
                    ) ?: 0
                    linkedBudgets.forEach { budget ->
                        val updatedIds = BudgetCalculator.parseIdCsv(budget.categoryIdsCsv)
                            .map { id -> if (id == categoryId) replacement.id else id }
                            .toSet()
                        budgetDao.updateBudget(
                            budget.copy(
                                categoryIdsCsv = BudgetCalculator.toIdCsv(updatedIds),
                                updatedAtMillis = now
                            )
                        )
                        reassignedCount++
                    }
                }

                SafeDeleteDisposition.KeepHistoricalSnapshotOnly -> {
                    linkedBudgets.forEach { budget ->
                        val remainingIds = BudgetCalculator.parseIdCsv(budget.categoryIdsCsv)
                            .filter { it != categoryId }
                            .toSet()
                        budgetDao.updateBudget(
                            budget.copy(
                                categoryIdsCsv = BudgetCalculator.toIdCsv(remainingIds),
                                updatedAtMillis = now
                            )
                        )
                    }
                }
            }
        }

        val deletedRows = categoryDao.deleteCategoryById(categoryId)
        if (deletedRows <= 0) {
            return@runInTransaction SafeDeleteResult.NotFound
        }

        val msg = when {
            reassignedCount > 0 -> "Deleted \"${target.name}\" and reassigned $reassignedCount linked records."
            preview.hasLinkedRecords -> "Deleted \"${target.name}\". Historical names were preserved on past records."
            else -> "Deleted \"${target.name}\"."
        }
        SafeDeleteResult.Deleted(reassignedCount = reassignedCount, message = msg)
    }

    suspend fun buildIncomeSourceDeletePreview(sourceId: Long): SafeDeletePreview? {
        val target = incomeSourceDao.getIncomeSourceById(sourceId) ?: return null
        val txCount = transactionDao.countTransactionsByIncomeSourceId(sourceId)
        val recurringCount = recurringDao.countSchedulesByIncomeSourceId(sourceId)

        val activeTxsAmount = transactionDao.getAllActiveTransactionsOnce()
            .filter { !it.isDeleted && it.type == TransactionType.INCOME && it.incomeSourceId == sourceId }
            .sumOf { it.amountRupees }

        val replacements = incomeSourceDao.getAllIncomeSourcesOnce()
            .filter { it.id != sourceId && it.isActive }
            .map {
                SafeDeleteReplacementOption(
                    id = it.id,
                    name = it.name,
                    iconKey = it.iconKey,
                    color = it.color
                )
            }

        return SafeDeletePreview(
            kind = CatalogSectionKind.INCOME_SOURCE,
            itemId = target.id,
            itemName = target.name,
            isPredefined = target.isPredefined || target.isDefault,
            usage = CatalogUsageSummary(
                transactionCount = txCount,
                recurringCount = recurringCount,
                totalAmountRupees = activeTxsAmount
            ),
            replacementOptions = replacements
        )
    }

    suspend fun deleteIncomeSourceSafely(
        sourceId: Long,
        disposition: SafeDeleteDisposition = SafeDeleteDisposition.RequireDecisionIfLinked
    ): SafeDeleteResult = transactionRunner.runInTransaction {
        val target = incomeSourceDao.getIncomeSourceById(sourceId)
            ?: return@runInTransaction SafeDeleteResult.NotFound

        val preview = buildIncomeSourceDeletePreview(sourceId)
            ?: return@runInTransaction SafeDeleteResult.NotFound

        val now = clock()
        var reassignedCount = 0

        if (preview.hasLinkedRecords) {
            when (disposition) {
                SafeDeleteDisposition.RequireDecisionIfLinked -> {
                    return@runInTransaction SafeDeleteResult.RequiresConfirmation(preview)
                }

                is SafeDeleteDisposition.ReassignTo -> {
                    val replacement = incomeSourceDao.getIncomeSourceById(disposition.targetId)
                        ?: return@runInTransaction SafeDeleteResult.ValidationError("Replacement income source was not found.")
                    if (replacement.id == sourceId) {
                        return@runInTransaction SafeDeleteResult.ValidationError("Choose a different income source for reassignment.")
                    }
                    if (!replacement.isActive) {
                        return@runInTransaction SafeDeleteResult.ValidationError("Replacement income source must be active.")
                    }

                    reassignedCount += transactionDao.reassignIncomeSource(
                        oldSourceId = sourceId,
                        newSourceId = replacement.id,
                        newSourceName = replacement.name,
                        updatedAtMillis = now
                    )
                    reassignedCount += recurringDao.reassignScheduleIncomeSource(
                        oldSourceId = sourceId,
                        newSourceId = replacement.id,
                        newSourceName = replacement.name,
                        updatedAtMillis = now
                    )
                }

                SafeDeleteDisposition.KeepHistoricalSnapshotOnly -> {
                    // ON DELETE SET NULL clears FK while preserving historical incomeSourceName snapshots.
                }
            }
        }

        val deletedRows = incomeSourceDao.deleteIncomeSourceById(sourceId)
        if (deletedRows <= 0) {
            return@runInTransaction SafeDeleteResult.NotFound
        }

        val msg = when {
            reassignedCount > 0 -> "Deleted \"${target.name}\" and reassigned $reassignedCount linked records."
            preview.hasLinkedRecords -> "Deleted \"${target.name}\". Historical source names were preserved."
            else -> "Deleted \"${target.name}\"."
        }
        SafeDeleteResult.Deleted(reassignedCount = reassignedCount, message = msg)
    }
}
