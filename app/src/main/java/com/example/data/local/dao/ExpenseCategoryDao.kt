package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.ExpenseCategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseCategoryDao {
    @Query("SELECT * FROM expense_categories ORDER BY id ASC")
    fun observeAllCategories(): Flow<List<ExpenseCategoryEntity>>

    @Query("SELECT * FROM expense_categories ORDER BY id ASC")
    suspend fun getAllCategoriesOnce(): List<ExpenseCategoryEntity>

    @Query("SELECT * FROM expense_categories WHERE groupType = :groupType AND name = :name LIMIT 1")
    suspend fun findByGroupAndName(groupType: String, name: String): ExpenseCategoryEntity?

    @Query("SELECT COUNT(*) FROM expense_categories")
    suspend fun countCategories(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<ExpenseCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: ExpenseCategoryEntity): Long
}
