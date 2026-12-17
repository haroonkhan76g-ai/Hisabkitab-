package com.hisabkitab.app.repositories

import com.hisabkitab.app.data.DefaultCategories
import com.hisabkitab.app.data.DefaultIncomeSources
import com.hisabkitab.app.database.DatabaseTransactionRunner
import com.hisabkitab.app.database.dao.CategoryDao
import com.hisabkitab.app.database.dao.IncomeSourceDao
import com.hisabkitab.app.database.dao.TransactionDao
import com.hisabkitab.app.database.dao.WalletDao
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.TransactionWithWallet
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.EditTransactionPreview
import com.hisabkitab.app.utilities.TransactionBalanceCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

data class TransactionFilterCriteria(
    val searchQuery: String = "",
    val type: TransactionType? = null,
    val walletId: Long? = null,
    val categoryId: Long? = null,
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            type != null ||
            walletId != null ||
            categoryId != null ||
            startDateMillis != null ||
            endDateMillis != null

    val activeFilterCount: Int
        get() = listOf(
            searchQuery.isNotBlank(),
            type != null,
            walletId != null,
            categoryId != null,
            startDateMillis != null || endDateMillis != null
        ).count { it }
}

sealed interface TransactionSaveResult {
    data class Success(val transactionId: Long) : TransactionSaveResult
    data class ValidationError(val message: String) : TransactionSaveResult
    data class NegativeBalanceWarning(
        val walletName: String,
        val currentBalanceRupees: Long,
        val projectedBalanceRupees: Long
    ) : TransactionSaveResult
    data object NotFound : TransactionSaveResult
}

sealed interface EditPreviewResult {
    data class Ready(val preview: EditTransactionPreview) : EditPreviewResult
    data class ValidationError(val message: String) : EditPreviewResult
    data object NotFound : EditPreviewResult
}

sealed interface TransactionDeleteResult {
    data class SoftDeleted(val transaction: TransactionEntity) : TransactionDeleteResult
    data object NotFoundOrAlreadyDeleted : TransactionDeleteResult
}

sealed interface TransactionUndoResult {
    data class Restored(val transaction: TransactionEntity) : TransactionUndoResult
    data object ExpiredOrNotFound : TransactionUndoResult
}

interface IncomeAllocationCoordinator {
    suspend fun handleIncomeDeletedInTransaction(transaction: TransactionEntity)
    suspend fun handleIncomeEditedInTransaction(original: TransactionEntity, updated: TransactionEntity)

    companion object NoOp : IncomeAllocationCoordinator {
        override suspend fun handleIncomeDeletedInTransaction(transaction: TransactionEntity) = Unit
        override suspend fun handleIncomeEditedInTransaction(
            original: TransactionEntity,
            updated: TransactionEntity
        ) = Unit
    }
}

class CompositeIncomeAllocationCoordinator(
    private val coordinators: List<IncomeAllocationCoordinator>
) : IncomeAllocationCoordinator {
    override suspend fun handleIncomeDeletedInTransaction(transaction: TransactionEntity) {
        coordinators.forEach { it.handleIncomeDeletedInTransaction(transaction) }
    }

    override suspend fun handleIncomeEditedInTransaction(
        original: TransactionEntity,
        updated: TransactionEntity
    ) {
        coordinators.forEach { it.handleIncomeEditedInTransaction(original, updated) }
    }
}

class TransactionRepository(
    private val transactionDao: TransactionDao,
    private val walletDao: WalletDao,
    private val categoryDao: CategoryDao,
    private val transactionRunner: DatabaseTransactionRunner,
    private val allocationCoordinator: IncomeAllocationCoordinator = IncomeAllocationCoordinator.NoOp,
    private val budgetAlertCoordinator: BudgetAlertCoordinator = BudgetAlertCoordinator.NoOp,
    private val incomeSourceDao: IncomeSourceDao? = null
) {
    val activeTransactions: Flow<List<TransactionEntity>> =
        transactionDao.observeAllTransactions()

    val totalIncomeRupees: Flow<Long> = transactionDao.observeTotalIncomeRupees()
    val totalExpenseRupees: Flow<Long> = transactionDao.observeTotalExpenseRupees()

    fun observeRecentTransactionsWithWallets(limit: Int = 5): Flow<List<TransactionWithWallet>> =
        combine(
            transactionDao.observeRecentTransactions(limit),
            walletDao.observeAllWallets()
        ) { txList, wallets ->
            val walletMap = wallets.associateBy { it.id }
            txList.mapNotNull { tx ->
                val wallet = walletMap[tx.walletId] ?: return@mapNotNull null
                TransactionWithWallet(
                    transaction = tx,
                    walletName = wallet.name,
                    walletIcon = wallet.icon,
                    walletColor = wallet.color
                )
            }
        }

    fun observeFilteredTransactionsWithWallets(
        criteria: TransactionFilterCriteria
    ): Flow<List<TransactionWithWallet>> =
        combine(
            transactionDao.observeFilteredTransactions(
                searchQuery = criteria.searchQuery.trim(),
                type = criteria.type,
                walletId = criteria.walletId,
                categoryId = criteria.categoryId,
                startDateMillis = criteria.startDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) },
                endDateMillis = criteria.endDateMillis?.let { DateTimeFormatter.endOfDayLocal(it) }
            ),
            walletDao.observeAllWallets()
        ) { txList, wallets ->
            val walletMap = wallets.associateBy { it.id }
            txList.mapNotNull { tx ->
                val wallet = walletMap[tx.walletId] ?: return@mapNotNull null
                TransactionWithWallet(
                    transaction = tx,
                    walletName = wallet.name,
                    walletIcon = wallet.icon,
                    walletColor = wallet.color
                )
            }
        }

    fun observeAllCategories(): Flow<List<CategoryEntity>> = flow {
        ensureDefaultCategoriesSeeded()
        emitAll(categoryDao.observeAllCategories())
    }

    fun observeCategoriesByType(type: TransactionType): Flow<List<CategoryEntity>> = flow {
        ensureDefaultCategoriesSeeded()
        emitAll(categoryDao.observeCategoriesByType(type))
    }

    fun observeActiveCategoriesByType(type: TransactionType): Flow<List<CategoryEntity>> = flow {
        ensureDefaultCategoriesSeeded()
        emitAll(categoryDao.observeActiveCategoriesByType(type))
    }

    fun observeAllIncomeSources(): Flow<List<IncomeSourceEntity>> = flow {
        val dao = incomeSourceDao
        if (dao == null) {
            emit(emptyList())
        } else {
            ensureDefaultIncomeSourcesSeeded()
            emitAll(dao.observeAllIncomeSources())
        }
    }

    fun observeActiveIncomeSources(): Flow<List<IncomeSourceEntity>> = flow {
        val dao = incomeSourceDao
        if (dao == null) {
            emit(emptyList())
        } else {
            ensureDefaultIncomeSourcesSeeded()
            emitAll(dao.observeActiveIncomeSources())
        }
    }

    suspend fun getTransactionById(transactionId: Long): TransactionEntity? =
        transactionDao.getTransactionById(transactionId)

    suspend fun ensureDefaultCategoriesSeeded() {
        if (categoryDao.getCategoryCount() == 0) {
            categoryDao.insertCategories(DefaultCategories.predefined)
        }
        ensureDefaultIncomeSourcesSeeded()
    }

    suspend fun ensureDefaultIncomeSourcesSeeded() {
        val dao = incomeSourceDao ?: return
        if (dao.getIncomeSourceCount() == 0) {
            dao.insertIncomeSources(DefaultIncomeSources.predefined)
        }
    }

    suspend fun addTransaction(
        type: TransactionType,
        amountRupees: Long,
        walletId: Long?,
        categoryId: Long?,
        transactionDateMillis: Long,
        description: String?,
        allowNegativeBalance: Boolean = false,
        incomeSourceId: Long? = null,
        allowInactiveCatalogReferences: Boolean = false
    ): TransactionSaveResult {
        if (type != TransactionType.INCOME && type != TransactionType.EXPENSE) {
            return TransactionSaveResult.ValidationError("Transaction type must be Income or Expense.")
        }
        if (amountRupees <= 0L) {
            return TransactionSaveResult.ValidationError("Amount must be greater than zero.")
        }
        if (amountRupees > CurrencyFormatter.MAX_RUPEES) {
            return TransactionSaveResult.ValidationError("Amount exceeds supported ledger limit.")
        }
        if (walletId == null || walletId <= 0L) {
            return TransactionSaveResult.ValidationError("Please select a valid wallet.")
        }
        if (categoryId == null || categoryId <= 0L) {
            return TransactionSaveResult.ValidationError("Please select a valid category.")
        }

        ensureDefaultCategoriesSeeded()

        val result = transactionRunner.runInTransaction {
            val wallet = walletDao.getWalletById(walletId)
                ?: return@runInTransaction TransactionSaveResult.ValidationError("Selected wallet was not found.")
            if (!wallet.isActive) {
                return@runInTransaction TransactionSaveResult.ValidationError("Selected wallet is inactive. Choose an active wallet.")
            }

            val category = categoryDao.getCategoryById(categoryId)
                ?: return@runInTransaction TransactionSaveResult.ValidationError("Selected category was not found.")
            if (category.type != type) {
                return@runInTransaction TransactionSaveResult.ValidationError("Selected category does not match transaction type.")
            }
            if (!category.isActive && !allowInactiveCatalogReferences) {
                return@runInTransaction TransactionSaveResult.ValidationError("Selected category is inactive. Choose an active category.")
            }

            var resolvedSourceId: Long? = null
            var resolvedSourceName: String? = null
            if (type == TransactionType.INCOME && incomeSourceId != null) {
                val sourceDao = incomeSourceDao
                    ?: return@runInTransaction TransactionSaveResult.ValidationError("Income sources are unavailable.")
                val source = sourceDao.getIncomeSourceById(incomeSourceId)
                    ?: return@runInTransaction TransactionSaveResult.ValidationError("Selected income source was not found.")
                if (!source.isActive && !allowInactiveCatalogReferences) {
                    return@runInTransaction TransactionSaveResult.ValidationError("Selected income source is inactive. Choose an active source.")
                }
                resolvedSourceId = source.id
                resolvedSourceName = source.name
            }

            val projectedBalanceRupees = TransactionBalanceCalculator.computeNewTransactionProjectedBalanceRupees(
                wallet = wallet,
                type = type,
                amountRupees = amountRupees
            )
            if (projectedBalanceRupees < 0L && !allowNegativeBalance) {
                return@runInTransaction TransactionSaveResult.NegativeBalanceWarning(
                    walletName = wallet.name,
                    currentBalanceRupees = TransactionBalanceCalculator.minorToRupees(wallet.balanceMinor),
                    projectedBalanceRupees = projectedBalanceRupees
                )
            }

            val now = System.currentTimeMillis()
            val normalizedDate = DateTimeFormatter.startOfDayLocal(transactionDateMillis)
            val cleanDescription = description?.trim()?.takeIf { it.isNotEmpty() }

            val entity = TransactionEntity(
                type = type,
                amountRupees = amountRupees,
                walletId = wallet.id,
                categoryId = category.id,
                categoryName = category.name,
                incomeSourceId = resolvedSourceId,
                incomeSourceName = resolvedSourceName,
                transactionDateMillis = normalizedDate,
                description = cleanDescription,
                createdAtMillis = now,
                updatedAtMillis = now,
                isDeleted = false,
                deletedAtMillis = null
            )

            val newId = transactionDao.insertTransaction(entity)
            val signedRupees = TransactionBalanceCalculator.signedEffectRupees(type, amountRupees)
            walletDao.adjustBalanceMinor(
                walletId = wallet.id,
                deltaMinor = TransactionBalanceCalculator.rupeesToMinorDelta(signedRupees)
            )
            TransactionSaveResult.Success(newId)
        }
        if (result is TransactionSaveResult.Success && type == TransactionType.EXPENSE) {
            budgetAlertCoordinator.onTransactionsChanged()
        }
        return result
    }

    suspend fun buildEditPreview(
        transactionId: Long,
        updatedType: TransactionType,
        updatedAmountRupees: Long,
        updatedWalletId: Long?,
        updatedCategoryId: Long?
    ): EditPreviewResult {
        if (updatedType != TransactionType.INCOME && updatedType != TransactionType.EXPENSE) {
            return EditPreviewResult.ValidationError("Transaction type must be Income or Expense.")
        }
        if (updatedAmountRupees <= 0L) {
            return EditPreviewResult.ValidationError("Amount must be greater than zero.")
        }
        if (updatedAmountRupees > CurrencyFormatter.MAX_RUPEES) {
            return EditPreviewResult.ValidationError("Amount exceeds supported ledger limit.")
        }
        if (updatedWalletId == null || updatedWalletId <= 0L) {
            return EditPreviewResult.ValidationError("Please select a valid wallet.")
        }
        if (updatedCategoryId == null || updatedCategoryId <= 0L) {
            return EditPreviewResult.ValidationError("Please select a valid category.")
        }

        ensureDefaultCategoriesSeeded()

        val existing = transactionDao.getTransactionById(transactionId)
            ?: return EditPreviewResult.NotFound
        if (existing.isDeleted) return EditPreviewResult.NotFound

        val oldWallet = walletDao.getWalletById(existing.walletId)
            ?: return EditPreviewResult.ValidationError("Original wallet was not found.")
        val newWallet = walletDao.getWalletById(updatedWalletId)
            ?: return EditPreviewResult.ValidationError("Selected wallet was not found.")
        val category = categoryDao.getCategoryById(updatedCategoryId)
            ?: return EditPreviewResult.ValidationError("Selected category was not found.")
        if (category.type != updatedType) {
            return EditPreviewResult.ValidationError("Selected category does not match transaction type.")
        }

        val preview = TransactionBalanceCalculator.computeEditPreview(
            original = existing,
            originalWallet = oldWallet,
            updatedType = updatedType,
            updatedAmountRupees = updatedAmountRupees,
            updatedWallet = newWallet
        )
        return EditPreviewResult.Ready(preview)
    }

    suspend fun editTransaction(
        transactionId: Long,
        updatedType: TransactionType,
        updatedAmountRupees: Long,
        updatedWalletId: Long?,
        updatedCategoryId: Long?,
        updatedDateMillis: Long,
        updatedDescription: String?,
        allowNegativeBalance: Boolean = false,
        updatedIncomeSourceId: Long? = null
    ): TransactionSaveResult {
        if (updatedType != TransactionType.INCOME && updatedType != TransactionType.EXPENSE) {
            return TransactionSaveResult.ValidationError("Transaction type must be Income or Expense.")
        }
        if (updatedAmountRupees <= 0L) {
            return TransactionSaveResult.ValidationError("Amount must be greater than zero.")
        }
        if (updatedAmountRupees > CurrencyFormatter.MAX_RUPEES) {
            return TransactionSaveResult.ValidationError("Amount exceeds supported ledger limit.")
        }
        if (updatedWalletId == null || updatedWalletId <= 0L) {
            return TransactionSaveResult.ValidationError("Please select a valid wallet.")
        }
        if (updatedCategoryId == null || updatedCategoryId <= 0L) {
            return TransactionSaveResult.ValidationError("Please select a valid category.")
        }

        ensureDefaultCategoriesSeeded()

        val result = transactionRunner.runInTransaction {
            val existing = transactionDao.getTransactionById(transactionId)
                ?: return@runInTransaction TransactionSaveResult.NotFound
            if (existing.isDeleted) return@runInTransaction TransactionSaveResult.NotFound

            val oldWallet = walletDao.getWalletById(existing.walletId)
                ?: return@runInTransaction TransactionSaveResult.ValidationError("Original wallet was not found.")
            val newWallet = walletDao.getWalletById(updatedWalletId)
                ?: return@runInTransaction TransactionSaveResult.ValidationError("Selected wallet was not found.")
            if (!newWallet.isActive && existing.walletId != newWallet.id) {
                return@runInTransaction TransactionSaveResult.ValidationError("Selected wallet is inactive. Choose an active wallet.")
            }
            val category = categoryDao.getCategoryById(updatedCategoryId)
                ?: return@runInTransaction TransactionSaveResult.ValidationError("Selected category was not found.")
            if (category.type != updatedType) {
                return@runInTransaction TransactionSaveResult.ValidationError("Selected category does not match transaction type.")
            }
            if (!category.isActive && existing.categoryId != category.id) {
                return@runInTransaction TransactionSaveResult.ValidationError("Selected category is inactive. Choose an active category.")
            }

            var resolvedSourceId: Long? = null
            var resolvedSourceName: String? = null
            if (updatedType == TransactionType.INCOME && updatedIncomeSourceId != null) {
                val sourceDao = incomeSourceDao
                    ?: return@runInTransaction TransactionSaveResult.ValidationError("Income sources are unavailable.")
                val source = sourceDao.getIncomeSourceById(updatedIncomeSourceId)
                    ?: return@runInTransaction TransactionSaveResult.ValidationError("Selected income source was not found.")
                if (!source.isActive && existing.incomeSourceId != source.id) {
                    return@runInTransaction TransactionSaveResult.ValidationError("Selected income source is inactive. Choose an active source.")
                }
                resolvedSourceId = source.id
                resolvedSourceName = source.name
            }

            val preview = TransactionBalanceCalculator.computeEditPreview(
                original = existing,
                originalWallet = oldWallet,
                updatedType = updatedType,
                updatedAmountRupees = updatedAmountRupees,
                updatedWallet = newWallet
            )

            val negativeImpact = preview.impacts.firstOrNull { it.projectedBalanceRupees < 0L }
            if (negativeImpact != null && !allowNegativeBalance) {
                return@runInTransaction TransactionSaveResult.NegativeBalanceWarning(
                    walletName = negativeImpact.walletName,
                    currentBalanceRupees = negativeImpact.currentBalanceRupees,
                    projectedBalanceRupees = negativeImpact.projectedBalanceRupees
                )
            }

            val reversalRupees = TransactionBalanceCalculator.reversalEffectRupees(
                existing.type,
                existing.amountRupees
            )
            val newEffectRupees = TransactionBalanceCalculator.signedEffectRupees(
                updatedType,
                updatedAmountRupees
            )

            if (oldWallet.id == newWallet.id) {
                val netDeltaRupees = reversalRupees + newEffectRupees
                if (netDeltaRupees != 0L) {
                    walletDao.adjustBalanceMinor(
                        walletId = oldWallet.id,
                        deltaMinor = TransactionBalanceCalculator.rupeesToMinorDelta(netDeltaRupees)
                    )
                }
            } else {
                walletDao.adjustBalanceMinor(
                    walletId = oldWallet.id,
                    deltaMinor = TransactionBalanceCalculator.rupeesToMinorDelta(reversalRupees)
                )
                walletDao.adjustBalanceMinor(
                    walletId = newWallet.id,
                    deltaMinor = TransactionBalanceCalculator.rupeesToMinorDelta(newEffectRupees)
                )
            }

            val updatedEntity = existing.copy(
                type = updatedType,
                amountRupees = updatedAmountRupees,
                walletId = newWallet.id,
                categoryId = category.id,
                categoryName = category.name,
                incomeSourceId = resolvedSourceId,
                incomeSourceName = resolvedSourceName,
                transactionDateMillis = DateTimeFormatter.startOfDayLocal(updatedDateMillis),
                description = updatedDescription?.trim()?.takeIf { it.isNotEmpty() },
                updatedAtMillis = System.currentTimeMillis()
            )
            transactionDao.updateTransaction(updatedEntity)
            allocationCoordinator.handleIncomeEditedInTransaction(existing, updatedEntity)
            TransactionSaveResult.Success(transactionId)
        }
        if (result is TransactionSaveResult.Success) {
            budgetAlertCoordinator.onTransactionsChanged()
        }
        return result
    }

    suspend fun softDeleteTransaction(transactionId: Long): TransactionDeleteResult {
        val result = transactionRunner.runInTransaction {
            val existing = transactionDao.getTransactionById(transactionId)
                ?: return@runInTransaction TransactionDeleteResult.NotFoundOrAlreadyDeleted
            if (existing.isDeleted) {
                return@runInTransaction TransactionDeleteResult.NotFoundOrAlreadyDeleted
            }

            val now = System.currentTimeMillis()
            val markedRows = transactionDao.markSoftDeleted(transactionId, now)
            if (markedRows != 1) {
                return@runInTransaction TransactionDeleteResult.NotFoundOrAlreadyDeleted
            }

            val reversalRupees = TransactionBalanceCalculator.reversalEffectRupees(
                existing.type,
                existing.amountRupees
            )
            walletDao.adjustBalanceMinor(
                walletId = existing.walletId,
                deltaMinor = TransactionBalanceCalculator.rupeesToMinorDelta(reversalRupees)
            )
            allocationCoordinator.handleIncomeDeletedInTransaction(existing)
            TransactionDeleteResult.SoftDeleted(existing.copy(isDeleted = true, deletedAtMillis = now))
        }
        if (result is TransactionDeleteResult.SoftDeleted &&
            result.transaction.type == TransactionType.EXPENSE
        ) {
            budgetAlertCoordinator.onTransactionsChanged()
        }
        return result
    }

    suspend fun undoDeleteTransaction(transactionId: Long): TransactionUndoResult {
        val result = transactionRunner.runInTransaction {
            val existing = transactionDao.getTransactionById(transactionId)
                ?: return@runInTransaction TransactionUndoResult.ExpiredOrNotFound
            if (!existing.isDeleted) {
                return@runInTransaction TransactionUndoResult.ExpiredOrNotFound
            }

            val restoredRows = transactionDao.restoreSoftDeleted(transactionId)
            if (restoredRows != 1) {
                return@runInTransaction TransactionUndoResult.ExpiredOrNotFound
            }

            val reapplyRupees = TransactionBalanceCalculator.signedEffectRupees(
                existing.type,
                existing.amountRupees
            )
            walletDao.adjustBalanceMinor(
                walletId = existing.walletId,
                deltaMinor = TransactionBalanceCalculator.rupeesToMinorDelta(reapplyRupees)
            )
            TransactionUndoResult.Restored(existing.copy(isDeleted = false, deletedAtMillis = null))
        }
        if (result is TransactionUndoResult.Restored &&
            result.transaction.type == TransactionType.EXPENSE
        ) {
            budgetAlertCoordinator.onTransactionsChanged()
        }
        return result
    }

    suspend fun finalizeDeleteTransaction(transactionId: Long): Boolean {
        return transactionDao.permanentlyDeleteSoftDeletedById(transactionId) > 0
    }

    suspend fun cleanupStaleDeletedTransactions(): Int {
        return transactionDao.purgeSoftDeletedTransactions()
    }
}
