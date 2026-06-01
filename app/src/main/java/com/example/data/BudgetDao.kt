package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budget_item ORDER BY id DESC")
    fun getAllItems(): Flow<List<BudgetItem>>

    @Query("SELECT * FROM budget_config WHERE id = 1 LIMIT 1")
    fun getConfigFlow(): Flow<BudgetConfig?>

    @Query("SELECT * FROM budget_config WHERE id = 1 LIMIT 1")
    suspend fun getConfig(): BudgetConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: BudgetItem)

    @Update
    suspend fun updateItem(item: BudgetItem)

    @Delete
    suspend fun deleteItem(item: BudgetItem)

    @Query("DELETE FROM budget_item WHERE id = :id")
    suspend fun deleteItemById(id: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfig(config: BudgetConfig)
}
