package com.hisabkitab.app.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hisabkitab.app.models.BudgetAlertLogEntity
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetExpenseAssignmentEntity
import com.hisabkitab.app.models.BudgetPeriodEntity
import com.hisabkitab.app.models.BudgetSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY priorityOrder ASC, createdAtMillis DESC")
    fun observeAllBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY priorityOrder ASC, createdAtMillis DESC")
    suspend fun getAllBudgetsOnce(): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE id = :id LIMIT 1")
    fun observeBudgetById(id: Long): Flow<BudgetEntity?>

    @Query("SELECT * FROM budgets WHERE id = :id LIMIT 1")
    suspend fun getBudgetById(id: Long): BudgetEntity?

    @Query("SELECT COUNT(*) FROM budgets")
    fun observeBudgetCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: BudgetEntity): Long

    @Update
    suspend fun updateBudget(budget: BudgetEntity): Int

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteBudgetById(id: Long): Int

    // Budget periods
    @Query("SELECT * FROM budget_periods ORDER BY periodStartMillis DESC")
    fun observeAllPeriods(): Flow<List<BudgetPeriodEntity>>

    @Query("SELECT * FROM budget_periods WHERE budgetId = :budgetId ORDER BY periodStartMillis DESC")
    fun observePeriodsForBudget(budgetId: Long): Flow<List<BudgetPeriodEntity>>

    @Query("SELECT * FROM budget_periods WHERE budgetId = :budgetId ORDER BY periodStartMillis ASC")
    suspend fun getPeriodsForBudgetOnce(budgetId: Long): List<BudgetPeriodEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPeriod(period: BudgetPeriodEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPeriods(periods: List<BudgetPeriodEntity>)

    // Budget settings singleton
    @Query("SELECT * FROM budget_settings WHERE id = 1 LIMIT 1")
    fun observeBudgetSettings(): Flow<BudgetSettingsEntity?>

    @Query("SELECT * FROM budget_settings WHERE id = 1 LIMIT 1")
    suspend fun getBudgetSettings(): BudgetSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudgetSettings(settings: BudgetSettingsEntity)

    // Budget alert logs
    @Query("SELECT * FROM budget_alert_logs ORDER BY triggeredAtMillis DESC LIMIT :limit")
    fun observeRecentAlerts(limit: Int = 25): Flow<List<BudgetAlertLogEntity>>

    @Query("SELECT COUNT(*) FROM budget_alert_logs WHERE isRead = 0")
    fun observeUnreadAlertCount(): Flow<Int>

    @Query("SELECT * FROM budget_alert_logs WHERE budgetId = :budgetId ORDER BY triggeredAtMillis DESC")
    fun observeAlertsForBudget(budgetId: Long): Flow<List<BudgetAlertLogEntity>>

    @Query("SELECT thresholdPercent FROM budget_alert_logs WHERE budgetId = :budgetId AND periodKey = :periodKey")
    suspend fun getTriggeredThresholdsForPeriod(budgetId: Long, periodKey: String): List<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlertLog(log: BudgetAlertLogEntity): Long

    @Query("UPDATE budget_alert_logs SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllAlertsRead(): Int

    @Query("UPDATE budget_alert_logs SET isRead = 1 WHERE id = :alertId")
    suspend fun markAlertRead(alertId: Long): Int

    // Custom budget single-selected expense assignments
    @Query("SELECT * FROM budget_expense_assignments")
    fun observeAllExpenseAssignments(): Flow<List<BudgetExpenseAssignmentEntity>>

    @Query("SELECT * FROM budget_expense_assignments")
    suspend fun getExpenseAssignmentsOnce(): List<BudgetExpenseAssignmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenseAssignment(assignment: BudgetExpenseAssignmentEntity)

    @Query("DELETE FROM budget_expense_assignments WHERE transactionId = :transactionId")
    suspend fun deleteExpenseAssignment(transactionId: Long)

    @Query("SELECT * FROM budget_periods ORDER BY id ASC")
    suspend fun getAllPeriodsOnce(): List<BudgetPeriodEntity>

    @Query("SELECT * FROM budget_alert_logs ORDER BY id ASC")
    suspend fun getAllAlertsOnce(): List<BudgetAlertLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgetsReplace(budgets: List<BudgetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeriodsReplace(periods: List<BudgetPeriodEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlertLogsReplace(logs: List<BudgetAlertLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenseAssignmentsReplace(assignments: List<BudgetExpenseAssignmentEntity>)

    @Query("DELETE FROM budget_expense_assignments")
    suspend fun deleteAllExpenseAssignments()

    @Query("DELETE FROM budget_alert_logs")
    suspend fun deleteAllAlertLogs()

    @Query("DELETE FROM budget_periods")
    suspend fun deleteAllPeriods()

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()

    @Query("DELETE FROM budget_settings")
    suspend fun deleteAllBudgetSettings()
}
