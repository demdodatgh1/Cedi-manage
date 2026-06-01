package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "budget_config")
data class BudgetConfig(
    @PrimaryKey val id: Int = 1,
    val totalIncome: Double = 10000.0,
    val monthName: String = "May/June",
    val currencySymbol: String = "GH¢"
)

@Entity(tableName = "budget_item")
data class BudgetItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val category: String,
    val name: String,
    val amount: Double,
    val isPaid: Boolean = false,
    val detail: String? = null,
    val date: Long = System.currentTimeMillis()
)
