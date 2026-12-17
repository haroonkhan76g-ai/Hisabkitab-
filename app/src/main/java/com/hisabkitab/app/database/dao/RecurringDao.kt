package com.hisabkitab.app.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hisabkitab.app.models.RecurringExecutionEntity
import com.hisabkitab.app.models.RecurringExecutionStatus
import com.hisabkitab.app.models.RecurringSettingsEntity
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.RecurringTransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring_transactions ORDER BY status ASC, COALESCE(nextDueDateMillis, 9223372036854775807) ASC, updatedAtMillis DESC")
    fun observeAllSchedules(): Flow<List<RecurringTransactionEntity>>

    @Query("SELECT * FROM recurring_transactions ORDER BY id ASC")
    suspend fun getAllSchedulesOnce(): List<RecurringTransactionEntity>

    @Query("SELECT * FROM recurring_transactions WHERE status = :status ORDER BY COALESCE(nextDueDateMillis, 9223372036854775807) ASC")
    suspend fun getSchedulesByStatusOnce(status: RecurringStatus): List<RecurringTransactionEntity>

    @Query("SELECT * FROM recurring_transactions WHERE id = :recurringId")
    fun observeScheduleById(recurringId: Long): Flow<RecurringTransactionEntity?>

    @Query("SELECT * FROM recurring_transactions WHERE id = :recurringId")
    suspend fun getScheduleById(recurringId: Long): RecurringTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSchedule(entity: RecurringTransactionEntity): Long

    @Update
    suspend fun updateSchedule(entity: RecurringTransactionEntity): Int

    @Query("DELETE FROM recurring_transactions WHERE id = :recurringId")
    suspend fun deleteScheduleById(recurringId: Long): Int

    @Query("SELECT * FROM recurring_executions ORDER BY scheduledDateMillis DESC, updatedAtMillis DESC LIMIT :limit")
    fun observeRecentExecutions(limit: Int = 200): Flow<List<RecurringExecutionEntity>>

    @Query("SELECT * FROM recurring_executions WHERE recurringId = :recurringId ORDER BY scheduledDateMillis DESC, updatedAtMillis DESC")
    fun observeExecutionsForSchedule(recurringId: Long): Flow<List<RecurringExecutionEntity>>

    @Query("SELECT * FROM recurring_executions WHERE recurringId = :recurringId AND scheduledDateMillis = :scheduledDateMillis LIMIT 1")
    suspend fun getExecutionForOccurrence(recurringId: Long, scheduledDateMillis: Long): RecurringExecutionEntity?

    @Query("SELECT * FROM recurring_executions WHERE id = :executionId")
    suspend fun getExecutionById(executionId: Long): RecurringExecutionEntity?

    @Query("SELECT * FROM recurring_executions WHERE status IN (:statuses) ORDER BY scheduledDateMillis ASC, id ASC")
    suspend fun getExecutionsByStatusesOnce(statuses: List<RecurringExecutionStatus>): List<RecurringExecutionEntity>

    @Query("SELECT * FROM recurring_executions ORDER BY scheduledDateMillis DESC, id DESC")
    suspend fun getAllExecutionsOnce(): List<RecurringExecutionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExecutionIgnore(entity: RecurringExecutionEntity): Long

    @Update
    suspend fun updateExecution(entity: RecurringExecutionEntity): Int

    @Query("SELECT * FROM recurring_settings WHERE id = 1")
    fun observeSettings(): Flow<RecurringSettingsEntity?>

    @Query("SELECT * FROM recurring_settings WHERE id = 1")
    suspend fun getSettings(): RecurringSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: RecurringSettingsEntity)

    @Query("SELECT COUNT(*) FROM recurring_transactions WHERE categoryId = :categoryId")
    suspend fun countSchedulesByCategoryId(categoryId: Long): Int

    @Query("SELECT COUNT(*) FROM recurring_transactions WHERE incomeSourceId = :incomeSourceId")
    suspend fun countSchedulesByIncomeSourceId(incomeSourceId: Long): Int

    @Query(
        """
        UPDATE recurring_transactions
        SET categoryId = :newCategoryId, categoryNameSnapshot = :newCategoryName, updatedAtMillis = :updatedAtMillis
        WHERE categoryId = :oldCategoryId
        """
    )
    suspend fun reassignScheduleCategory(
        oldCategoryId: Long,
        newCategoryId: Long,
        newCategoryName: String,
        updatedAtMillis: Long
    ): Int

    @Query(
        """
        UPDATE recurring_transactions
        SET incomeSourceId = :newSourceId, incomeSourceNameSnapshot = :newSourceName, updatedAtMillis = :updatedAtMillis
        WHERE incomeSourceId = :oldSourceId
        """
    )
    suspend fun reassignScheduleIncomeSource(
        oldSourceId: Long,
        newSourceId: Long,
        newSourceName: String,
        updatedAtMillis: Long
    ): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedulesReplace(schedules: List<RecurringTransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExecutionsReplace(executions: List<RecurringExecutionEntity>)

    @Query("DELETE FROM recurring_executions")
    suspend fun deleteAllExecutions()

    @Query("DELETE FROM recurring_transactions")
    suspend fun deleteAllSchedules()

    @Query("DELETE FROM recurring_settings")
    suspend fun deleteAllSettings()
}
