package com.finter.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.finter.app.data.local.entity.TransactionEntity
import com.finter.app.data.local.entity.TransactionType
import com.finter.app.data.local.entity.TransactionWithCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Transaction
    @Query("SELECT * FROM transactions ORDER BY timestampEpochMs DESC, id DESC")
    fun observeAllWithCategory(): Flow<List<TransactionWithCategory>>

    @Transaction
    @Query(
        "SELECT * FROM transactions " +
            "WHERE timestampEpochMs >= :startEpochMs AND timestampEpochMs < :endEpochMs " +
            "ORDER BY timestampEpochMs DESC, id DESC",
    )
    fun observeRangeWithCategory(
        startEpochMs: Long,
        endEpochMs: Long,
    ): Flow<List<TransactionWithCategory>>

    @Query(
        "SELECT COALESCE(SUM(amountMinorUnits), 0) FROM transactions " +
            "WHERE type = :type AND timestampEpochMs >= :startEpochMs AND timestampEpochMs < :endEpochMs",
    )
    fun observeTotalInRange(
        type: TransactionType,
        startEpochMs: Long,
        endEpochMs: Long,
    ): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
