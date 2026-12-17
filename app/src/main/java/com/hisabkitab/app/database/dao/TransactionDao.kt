package com.hisabkitab.app.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query(
        """
        SELECT * FROM transactions
        WHERE isDeleted = 0
        ORDER BY transactionDateMillis DESC, createdAtMillis DESC
        """
    )
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE isDeleted = 0
        ORDER BY transactionDateMillis DESC, createdAtMillis DESC
        """
    )
    suspend fun getAllActiveTransactionsOnce(): List<TransactionEntity>

    @Query(
        """
        SELECT * FROM transactions
        WHERE isDeleted = 0
        ORDER BY transactionDateMillis DESC, createdAtMillis DESC
        LIMIT :limit
        """
    )
    fun observeRecentTransactions(limit: Int): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE isDeleted = 0
          AND (:type IS NULL OR type = :type)
          AND (:walletId IS NULL OR walletId = :walletId)
          AND (:categoryId IS NULL OR categoryId = :categoryId)
          AND (:startDateMillis IS NULL OR transactionDateMillis >= :startDateMillis)
          AND (:endDateMillis IS NULL OR transactionDateMillis <= :endDateMillis)
          AND (
            :searchQuery = ''
            OR LOWER(COALESCE(description, '')) LIKE '%' || LOWER(:searchQuery) || '%'
            OR LOWER(categoryName) LIKE '%' || LOWER(:searchQuery) || '%'
            OR LOWER(COALESCE(incomeSourceName, '')) LIKE '%' || LOWER(:searchQuery) || '%'
          )
        ORDER BY transactionDateMillis DESC, createdAtMillis DESC
        """
    )
    fun observeFilteredTransactions(
        searchQuery: String,
        type: TransactionType?,
        walletId: Long?,
        categoryId: Long?,
        startDateMillis: Long?,
        endDateMillis: Long?
    ): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :transactionId LIMIT 1")
    suspend fun getTransactionById(transactionId: Long): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE isDeleted = 0")
    fun observeTransactionCount(): Flow<Int>

    @Query(
        """
        SELECT COALESCE(SUM(amountRupees), 0)
        FROM transactions
        WHERE isDeleted = 0 AND type = 'INCOME'
        """
    )
    fun observeTotalIncomeRupees(): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(amountRupees), 0)
        FROM transactions
        WHERE isDeleted = 0 AND type = 'EXPENSE'
        """
    )
    fun observeTotalExpenseRupees(): Flow<Long>

    @Query("SELECT COUNT(*) FROM transactions WHERE walletId = :walletId")
    fun observeTransactionCountForWallet(walletId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM transactions WHERE walletId = :walletId")
    suspend fun countTransactionsForWallet(walletId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity): Int

    @Query(
        """
        UPDATE transactions
        SET isDeleted = 1, deletedAtMillis = :deletedAtMillis
        WHERE id = :transactionId AND isDeleted = 0
        """
    )
    suspend fun markSoftDeleted(transactionId: Long, deletedAtMillis: Long): Int

    @Query(
        """
        UPDATE transactions
        SET isDeleted = 0, deletedAtMillis = NULL
        WHERE id = :transactionId AND isDeleted = 1
        """
    )
    suspend fun restoreSoftDeleted(transactionId: Long): Int

    @Query("DELETE FROM transactions WHERE id = :transactionId AND isDeleted = 1")
    suspend fun permanentlyDeleteSoftDeletedById(transactionId: Long): Int

    @Query("DELETE FROM transactions WHERE isDeleted = 1")
    suspend fun purgeSoftDeletedTransactions(): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId")
    suspend fun countTransactionsByCategoryId(categoryId: Long): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE incomeSourceId = :incomeSourceId")
    suspend fun countTransactionsByIncomeSourceId(incomeSourceId: Long): Int

    @Query(
        """
        UPDATE transactions
        SET categoryId = :newCategoryId, categoryName = :newCategoryName, updatedAtMillis = :updatedAtMillis
        WHERE categoryId = :oldCategoryId
        """
    )
    suspend fun reassignCategory(
        oldCategoryId: Long,
        newCategoryId: Long,
        newCategoryName: String,
        updatedAtMillis: Long
    ): Int

    @Query(
        """
        UPDATE transactions
        SET incomeSourceId = :newSourceId, incomeSourceName = :newSourceName, updatedAtMillis = :updatedAtMillis
        WHERE incomeSourceId = :oldSourceId
        """
    )
    suspend fun reassignIncomeSource(
        oldSourceId: Long,
        newSourceId: Long,
        newSourceName: String,
        updatedAtMillis: Long
    ): Int

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAllTransactionsIncludingDeletedOnce(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionsReplace(transactions: List<TransactionEntity>)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()
}
