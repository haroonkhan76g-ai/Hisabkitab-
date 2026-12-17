package com.hisabkitab.app.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hisabkitab.app.models.SavingsActivityEntity
import com.hisabkitab.app.models.SavingsActivityType
import com.hisabkitab.app.models.SavingsSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsDao {
    @Query("SELECT * FROM savings_settings WHERE id = ${SavingsSettingsEntity.SINGLETON_ID} LIMIT 1")
    fun observeSavingsSettings(): Flow<SavingsSettingsEntity?>

    @Query("SELECT * FROM savings_settings WHERE id = ${SavingsSettingsEntity.SINGLETON_ID} LIMIT 1")
    suspend fun getSavingsSettings(): SavingsSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavingsSettings(settings: SavingsSettingsEntity)

    @Query(
        """
        SELECT * FROM savings_activities
        ORDER BY activityDateMillis DESC, createdAtMillis DESC
        """
    )
    fun observeAllSavingsActivities(): Flow<List<SavingsActivityEntity>>

    @Query(
        """
        SELECT * FROM savings_activities
        ORDER BY activityDateMillis DESC, createdAtMillis DESC
        """
    )
    suspend fun getAllSavingsActivitiesOnce(): List<SavingsActivityEntity>

    @Query(
        """
        SELECT * FROM savings_activities
        ORDER BY activityDateMillis DESC, createdAtMillis DESC
        LIMIT :limit
        """
    )
    fun observeRecentSavingsActivities(limit: Int): Flow<List<SavingsActivityEntity>>

    @Query(
        """
        SELECT * FROM savings_activities
        WHERE (:activityType IS NULL OR activityType = :activityType)
          AND (:goalId IS NULL OR goalId = :goalId)
          AND (:startDateMillis IS NULL OR activityDateMillis >= :startDateMillis)
          AND (:endDateMillis IS NULL OR activityDateMillis <= :endDateMillis)
          AND (
            :searchQuery = ''
            OR LOWER(COALESCE(description, '')) LIKE '%' || LOWER(:searchQuery) || '%'
            OR LOWER(COALESCE(goalName, '')) LIKE '%' || LOWER(:searchQuery) || '%'
            OR LOWER(COALESCE(sourceWalletName, '')) LIKE '%' || LOWER(:searchQuery) || '%'
            OR LOWER(COALESCE(destinationWalletName, '')) LIKE '%' || LOWER(:searchQuery) || '%'
          )
        ORDER BY activityDateMillis DESC, createdAtMillis DESC
        """
    )
    fun observeFilteredSavingsActivities(
        searchQuery: String,
        activityType: SavingsActivityType?,
        goalId: Long?,
        startDateMillis: Long?,
        endDateMillis: Long?
    ): Flow<List<SavingsActivityEntity>>

    @Query(
        """
        SELECT * FROM savings_activities
        WHERE goalId = :goalId
        ORDER BY activityDateMillis DESC, createdAtMillis DESC
        """
    )
    fun observeActivitiesForGoal(goalId: Long): Flow<List<SavingsActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSavingsActivity(activity: SavingsActivityEntity): Long

    @Query(
        """
        SELECT * FROM savings_activities
        WHERE sourceTransactionId = :transactionId AND activityType = 'AUTO_ALLOCATION'
        LIMIT 1
        """
    )
    suspend fun getAllocationForTransaction(transactionId: Long): SavingsActivityEntity?

    @Query(
        """
        SELECT * FROM savings_activities
        WHERE sourceTransactionId = :transactionId AND activityType = 'ALLOCATION_REVERSAL'
        """
    )
    suspend fun getReversalsForTransaction(transactionId: Long): List<SavingsActivityEntity>

    @Query(
        """
        SELECT COUNT(*) FROM savings_activities
        WHERE sourceWalletId = :walletId OR destinationWalletId = :walletId
        """
    )
    suspend fun countActivitiesForWallet(walletId: Long): Int

    @Query(
        """
        SELECT COUNT(*) FROM savings_activities
        WHERE sourceWalletId = :walletId OR destinationWalletId = :walletId
        """
    )
    fun observeActivityCountForWallet(walletId: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivitiesReplace(activities: List<SavingsActivityEntity>)

    @Query("DELETE FROM savings_activities")
    suspend fun deleteAllActivities()

    @Query("DELETE FROM savings_settings")
    suspend fun deleteAllSettings()
}
