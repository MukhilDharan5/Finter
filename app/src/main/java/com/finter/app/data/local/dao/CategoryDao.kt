package com.finter.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.finter.app.data.local.entity.CategoryEntity
import com.finter.app.data.local.entity.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Query(
        "SELECT * FROM categories " +
            "WHERE isArchived = 0 AND type = :type " +
            "ORDER BY sortOrder ASC, id ASC",
    )
    fun observeActiveByType(type: TransactionType): Flow<List<CategoryEntity>>

    @Query(
        "SELECT * FROM categories " +
            "WHERE isArchived = 0 " +
            "ORDER BY type ASC, sortOrder ASC, id ASC",
    )
    fun observeAllActive(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun countAll(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM categories WHERE type = :type")
    suspend fun maxSortOrder(type: TransactionType): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("UPDATE categories SET isArchived = 1 WHERE id = :categoryId")
    suspend fun archive(categoryId: Long)
}
