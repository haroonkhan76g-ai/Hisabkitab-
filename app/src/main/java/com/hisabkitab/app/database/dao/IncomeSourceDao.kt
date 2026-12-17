package com.hisabkitab.app.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hisabkitab.app.models.IncomeSourceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IncomeSourceDao {
    @Query("SELECT * FROM income_sources ORDER BY isActive DESC, isDefault DESC, id ASC")
    fun observeAllIncomeSources(): Flow<List<IncomeSourceEntity>>

    @Query("SELECT * FROM income_sources WHERE isActive = 1 ORDER BY isDefault DESC, id ASC")
    fun observeActiveIncomeSources(): Flow<List<IncomeSourceEntity>>

    @Query("SELECT * FROM income_sources ORDER BY isActive DESC, isDefault DESC, id ASC")
    suspend fun getAllIncomeSourcesOnce(): List<IncomeSourceEntity>

    @Query("SELECT * FROM income_sources WHERE id = :sourceId LIMIT 1")
    suspend fun getIncomeSourceById(sourceId: Long): IncomeSourceEntity?

    @Query("SELECT * FROM income_sources WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun getIncomeSourceByNameIgnoreCase(name: String): IncomeSourceEntity?

    @Query("SELECT COUNT(*) FROM income_sources")
    suspend fun getIncomeSourceCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertIncomeSource(source: IncomeSourceEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIncomeSources(sources: List<IncomeSourceEntity>)

    @Update
    suspend fun updateIncomeSource(source: IncomeSourceEntity): Int

    @Query("UPDATE income_sources SET isActive = :isActive, updatedAtMillis = :updatedAtMillis WHERE id = :sourceId")
    suspend fun setIncomeSourceActive(sourceId: Long, isActive: Boolean, updatedAtMillis: Long): Int

    @Query("DELETE FROM income_sources WHERE id = :sourceId")
    suspend fun deleteIncomeSourceById(sourceId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncomeSourcesReplace(sources: List<IncomeSourceEntity>)

    @Query("DELETE FROM income_sources")
    suspend fun deleteAllIncomeSources()
}
