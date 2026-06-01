package com.example.data

import kotlinx.coroutines.flow.Flow

class BudgetRepository(private val budgetDao: BudgetDao) {
    val allItems: Flow<List<BudgetItem>> = budgetDao.getAllItems()
    val configFlow: Flow<BudgetConfig?> = budgetDao.getConfigFlow()

    suspend fun getConfig(): BudgetConfig? = budgetDao.getConfig()

    suspend fun insertItem(item: BudgetItem) {
        budgetDao.insertItem(item)
    }

    suspend fun updateItem(item: BudgetItem) {
        budgetDao.updateItem(item)
    }

    suspend fun deleteItem(item: BudgetItem) {
        budgetDao.deleteItem(item)
    }

    suspend fun deleteItemById(id: Int) {
        budgetDao.deleteItemById(id)
    }

    suspend fun insertConfig(config: BudgetConfig) {
        budgetDao.insertConfig(config)
    }
}
