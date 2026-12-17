package com.hisabkitab.app.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hisabkitab.app.models.PocketMoneyAccountEntity
import com.hisabkitab.app.models.PocketMoneyActivityEntity
import com.hisabkitab.app.models.PocketMoneySettingsEntity
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PocketMoneyDao {
    @Query("SELECT * FROM pocket_money_account WHERE id = ${PocketMoneyAccountEntity.SINGLETON_ID} LIMIT 1")
    fun observeAccount(): Flow<PocketMoneyAccountEntity?>

    @Query("SELECT * FROM pocket_money_account WHERE id = ${PocketMoneyAccountEntity.SINGLETON_ID} LIMIT 1")
    suspend fun getAccount(): PocketMoneyAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: PocketMoneyAccountEntity)

    @Query(
        """
        UPDATE pocket_money_account
        SET mainBalanceRupees = mainBalanceRupees + :deltaRupees,
            updatedAtMillis = :updatedAtMillis
        WHERE id = ${PocketMoneyAccountEntity.SINGLETON_ID}
        """
    )
    suspend fun adjustMainBalanceRupees(deltaRupees: Long, updatedAtMillis: Long): Int

    @Query(
        """
        SELECT * FROM pocket_money_sub_wallets
        ORDER BY isActive DESC, sortOrder ASC, createdAtMillis ASC, id ASC
        """
    )
    fun observeAllSubWallets(): Flow<List<PocketMoneySubWalletEntity>>

    @Query(
        """
        SELECT * FROM pocket_money_sub_wallets
        ORDER BY isActive DESC, sortOrder ASC, createdAtMillis ASC, id ASC
        """
    )
    suspend fun getAllSubWalletsOnce(): List<PocketMoneySubWalletEntity>

    @Query("SELECT * FROM pocket_money_sub_wallets WHERE id = :subWalletId LIMIT 1")
    fun observeSubWalletById(subWalletId: Long): Flow<PocketMoneySubWalletEntity?>

    @Query("SELECT * FROM pocket_money_sub_wallets WHERE id = :subWalletId LIMIT 1")
    suspend fun getSubWalletById(subWalletId: Long): PocketMoneySubWalletEntity?

    @Query("SELECT * FROM pocket_money_sub_wallets WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun getSubWalletByName(name: String): PocketMoneySubWalletEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSubWallet(subWallet: PocketMoneySubWalletEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSubWalletsIgnore(subWallets: List<PocketMoneySubWalletEntity>)

    @Update
    suspend fun updateSubWallet(subWallet: PocketMoneySubWalletEntity): Int

    @Query(
        """
        UPDATE pocket_money_sub_wallets
        SET balanceRupees = balanceRupees + :deltaRupees,
            updatedAtMillis = :updatedAtMillis
        WHERE id = :subWalletId
        """
    )
    suspend fun adjustSubWalletBalanceRupees(subWalletId: Long, deltaRupees: Long, updatedAtMillis: Long): Int

    @Query("UPDATE pocket_money_sub_wallets SET isActive = :isActive, updatedAtMillis = :updatedAtMillis WHERE id = :subWalletId")
    suspend fun setSubWalletActive(subWalletId: Long, isActive: Boolean, updatedAtMillis: Long): Int

    @Query("DELETE FROM pocket_money_sub_wallets WHERE id = :subWalletId")
    suspend fun deleteSubWalletById(subWalletId: Long): Int

    @Query("SELECT * FROM pocket_money_settings WHERE id = ${PocketMoneySettingsEntity.SINGLETON_ID} LIMIT 1")
    fun observeSettings(): Flow<PocketMoneySettingsEntity?>

    @Query("SELECT * FROM pocket_money_settings WHERE id = ${PocketMoneySettingsEntity.SINGLETON_ID} LIMIT 1")
    suspend fun getSettings(): PocketMoneySettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: PocketMoneySettingsEntity)

    @Query(
        """
        SELECT * FROM pocket_money_activities
        ORDER BY activityDateMillis DESC, createdAtMillis DESC, id DESC
        """
    )
    fun observeAllActivities(): Flow<List<PocketMoneyActivityEntity>>

    @Query(
        """
        SELECT * FROM pocket_money_activities
        ORDER BY activityDateMillis DESC, createdAtMillis DESC, id DESC
        """
    )
    suspend fun getAllActivitiesOnce(): List<PocketMoneyActivityEntity>

    @Query(
        """
        SELECT * FROM pocket_money_activities
        ORDER BY activityDateMillis DESC, createdAtMillis DESC, id DESC
        LIMIT :limit
        """
    )
    fun observeRecentActivities(limit: Int): Flow<List<PocketMoneyActivityEntity>>

    @Query("SELECT * FROM pocket_money_activities WHERE id = :activityId LIMIT 1")
    suspend fun getActivityById(activityId: Long): PocketMoneyActivityEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertActivity(activity: PocketMoneyActivityEntity): Long

    @Update
    suspend fun updateActivity(activity: PocketMoneyActivityEntity): Int

    @Query("DELETE FROM pocket_money_activities WHERE id = :activityId")
    suspend fun deleteActivityById(activityId: Long): Int

    @Query(
        """
        SELECT * FROM pocket_money_activities
        WHERE sourceTransactionId = :transactionId AND activityType = 'INCOME_ALLOCATION'
        LIMIT 1
        """
    )
    suspend fun getIncomeAllocationForTransaction(transactionId: Long): PocketMoneyActivityEntity?

    @Query(
        """
        SELECT * FROM pocket_money_activities
        WHERE sourceTransactionId = :transactionId AND activityType = 'ALLOCATION_REVERSAL'
        """
    )
    suspend fun getAllocationReversalsForTransaction(transactionId: Long): List<PocketMoneyActivityEntity>

    @Query("SELECT COUNT(*) FROM pocket_money_activities WHERE sourceWalletId = :walletId")
    suspend fun countActivitiesForWallet(walletId: Long): Int

    @Query("SELECT COUNT(*) FROM pocket_money_activities WHERE sourceWalletId = :walletId")
    fun observeActivityCountForWallet(walletId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM pocket_money_activities WHERE subWalletId = :subWalletId OR targetSubWalletId = :subWalletId")
    suspend fun countActivitiesForSubWallet(subWalletId: Long): Int

    @Query(
        """
        SELECT COALESCE(SUM(amountRupees), 0)
        FROM pocket_money_activities
        WHERE activityType = 'SPENDING'
        """
    )
    fun observeTotalSpentRupees(): Flow<Long>

    @Query(
        """
        UPDATE pocket_money_activities
        SET subWalletId = NULL
        WHERE subWalletId = :subWalletId
        """
    )
    suspend fun detachSubWalletSourceReferences(subWalletId: Long): Int

    @Query(
        """
        UPDATE pocket_money_activities
        SET targetSubWalletId = NULL
        WHERE targetSubWalletId = :subWalletId
        """
    )
    suspend fun detachSubWalletTargetReferences(subWalletId: Long): Int

    @Query(
        """
        SELECT COALESCE(
            (SELECT mainBalanceRupees FROM pocket_money_account WHERE id = ${PocketMoneyAccountEntity.SINGLETON_ID}),
            0
        ) + COALESCE(
            (SELECT SUM(balanceRupees) FROM pocket_money_sub_wallets),
            0
        )
        """
    )
    fun observeTotalPocketMoneyBalanceRupees(): Flow<Long>

    @Query("SELECT COUNT(*) FROM pocket_money_activities WHERE categoryId = :categoryId")
    suspend fun countActivitiesByCategoryId(categoryId: Long): Int

    @Query(
        """
        UPDATE pocket_money_activities
        SET categoryId = :newCategoryId, categoryName = :newCategoryName, updatedAtMillis = :updatedAtMillis
        WHERE categoryId = :oldCategoryId
        """
    )
    suspend fun reassignActivityCategory(
        oldCategoryId: Long,
        newCategoryId: Long,
        newCategoryName: String,
        updatedAtMillis: Long
    ): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubWalletsReplace(subWallets: List<PocketMoneySubWalletEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivitiesReplace(activities: List<PocketMoneyActivityEntity>)

    @Query("DELETE FROM pocket_money_activities")
    suspend fun deleteAllActivities()

    @Query("DELETE FROM pocket_money_settings")
    suspend fun deleteAllSettings()

    @Query("DELETE FROM pocket_money_sub_wallets")
    suspend fun deleteAllSubWallets()

    @Query("DELETE FROM pocket_money_account")
    suspend fun deleteAllAccount()
}
