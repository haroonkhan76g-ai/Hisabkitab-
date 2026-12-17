package com.hisabkitab.app.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hisabkitab.app.models.WalletEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallets ORDER BY isActive DESC, createdAtMillis DESC")
    fun observeAllWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets WHERE id = :walletId LIMIT 1")
    fun observeWalletById(walletId: Long): Flow<WalletEntity?>

    @Query("SELECT * FROM wallets WHERE id = :walletId LIMIT 1")
    suspend fun getWalletById(walletId: Long): WalletEntity?

    @Query("SELECT * FROM wallets ORDER BY isActive DESC, createdAtMillis DESC")
    suspend fun getAllWalletsOnce(): List<WalletEntity>

    @Query("SELECT COUNT(*) FROM wallets")
    fun observeWalletCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWallet(wallet: WalletEntity): Long

    @Update
    suspend fun updateWallet(wallet: WalletEntity): Int

    @Query("UPDATE wallets SET balanceMinor = balanceMinor + :deltaMinor WHERE id = :walletId")
    suspend fun adjustBalanceMinor(walletId: Long, deltaMinor: Long): Int

    @Query("UPDATE wallets SET isActive = :isActive WHERE id = :walletId")
    suspend fun setWalletActive(walletId: Long, isActive: Boolean): Int

    @Query("DELETE FROM wallets WHERE id = :walletId")
    suspend fun deleteWalletById(walletId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWalletsReplace(wallets: List<WalletEntity>)

    @Query("DELETE FROM wallets")
    suspend fun deleteAllWallets()
}
