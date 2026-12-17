package com.hisabkitab.app.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hisabkitab.app.models.SavingsGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals ORDER BY status ASC, createdAtMillis DESC")
    fun observeAllSavingsGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals WHERE id = :goalId LIMIT 1")
    fun observeGoalById(goalId: Long): Flow<SavingsGoalEntity?>

    @Query("SELECT * FROM savings_goals WHERE id = :goalId LIMIT 1")
    suspend fun getGoalById(goalId: Long): SavingsGoalEntity?

    @Query("SELECT * FROM savings_goals ORDER BY createdAtMillis DESC")
    suspend fun getAllGoalsOnce(): List<SavingsGoalEntity>

    @Query("SELECT COUNT(*) FROM savings_goals")
    fun observeSavingsGoalCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSavingsGoal(goal: SavingsGoalEntity): Long

    @Update
    suspend fun updateSavingsGoal(goal: SavingsGoalEntity): Int

    @Query(
        """
        UPDATE savings_goals
        SET savedAmountRupees = savedAmountRupees + :deltaRupees,
            updatedAtMillis = :updatedAtMillis
        WHERE id = :goalId
        """
    )
    suspend fun adjustGoalSavedAmount(goalId: Long, deltaRupees: Long, updatedAtMillis: Long): Int

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteSavingsGoalById(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoalsReplace(goals: List<SavingsGoalEntity>)

    @Query("DELETE FROM savings_goals")
    suspend fun deleteAllGoals()
}
