package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BudgetConfig
import com.example.data.BudgetItem
import com.example.data.BudgetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BudgetViewModel(private val repository: BudgetRepository) : ViewModel() {

    val configState: StateFlow<BudgetConfig> = repository.configFlow
        .map { it ?: BudgetConfig() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = BudgetConfig()
        )

    val itemsState: StateFlow<List<BudgetItem>> = repository.allItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Rich derived states
    val uiState: StateFlow<BudgetUiState> = combine(configState, itemsState) { config, items ->
        val income = config.totalIncome

        // Partition items
        val savingsList = items.filter { it.category == "Savings" }
        val investmentsList = items.filter { it.category == "Investment" }
        val debitsList = items.filter { it.category == "Debit" }
        val subsList = items.filter { it.category == "Subscription" }
        val troskyList = items.filter { it.category == "TT_Trosky" }
        val uberList = items.filter { it.category == "TT_Uber" }
        val foodList = items.filter { it.category == "Food" }
        val miscList = items.filter { it.category == "Misc" }

        // Calculations
        val savingsPlanned = savingsList.sumOf { it.amount }
        val savingsPaid = savingsList.filter { it.isPaid }.sumOf { it.amount }

        val investPlanned = investmentsList.sumOf { it.amount }
        val investPaid = investmentsList.filter { it.isPaid }.sumOf { it.amount }

        val debitsPlanned = debitsList.sumOf { it.amount }
        val debitsPaid = debitsList.filter { it.isPaid }.sumOf { it.amount }

        val subsPlanned = subsList.sumOf { it.amount }
        val subsPaid = subsList.filter { it.isPaid }.sumOf { it.amount }

        val troskyTotal = troskyList.sumOf { it.amount }
        val uberTotal = uberList.sumOf { it.amount }
        val ttTotal = troskyTotal + uberTotal

        val foodTotal = foodList.sumOf { it.amount }
        val miscTotal = miscList.sumOf { it.amount }

        val regularTotal = ttTotal + foodTotal + miscTotal

        // Rule breakdown
        val capRegular = income * 0.50
        val capSI = income * 0.30
        val capDebitsSubs = income * 0.20

        val actualSIPlanned = savingsPlanned + investPlanned
        val actualSIPaid = savingsPaid + investPaid

        val actualDebitsSubsPlanned = debitsPlanned + subsPlanned
        val actualDebitsSubsPaid = debitsPaid + subsPaid

        BudgetUiState(
            config = config,
            items = items,
            savingsList = savingsList,
            investmentsList = investmentsList,
            debitsList = debitsList,
            subsList = subsList,
            troskyList = troskyList,
            uberList = uberList,
            foodList = foodList,
            miscList = miscList,
            income = income,
            ruleSIPlanned = capSI,
            ruleDebitsSubsPlanned = capDebitsSubs,
            ruleRegularPlanned = capRegular,
            totalSavingsPlanned = savingsPlanned,
            totalSavingsPaid = savingsPaid,
            totalInvestPlanned = investPlanned,
            totalInvestPaid = investPaid,
            totalDebitsPlanned = debitsPlanned,
            totalDebitsPaid = debitsPaid,
            totalSubsPlanned = subsPlanned,
            totalSubsPaid = subsPaid,
            totalTrosky = troskyTotal,
            totalUber = uberTotal,
            totalRegularSpent = regularTotal,
            totalFoodSpent = foodTotal,
            totalMiscSpent = miscTotal,
            totalS_ISpentActual = actualSIPaid,
            totalS_IPlannedActual = actualSIPlanned,
            totalDebitsSubsSpentActual = actualDebitsSubsPaid,
            totalDebitsSubsPlannedActual = actualDebitsSubsPlanned
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BudgetUiState()
    )

    fun updateIncome(newIncome: Double) {
        viewModelScope.launch {
            val current = repository.getConfig() ?: BudgetConfig()
            repository.insertConfig(current.copy(totalIncome = newIncome))
        }
    }

    fun updateMonth(newMonthName: String) {
        viewModelScope.launch {
            val current = repository.getConfig() ?: BudgetConfig()
            repository.insertConfig(current.copy(monthName = newMonthName))
        }
    }

    fun updateCurrency(newSymbol: String) {
        viewModelScope.launch {
            val current = repository.getConfig() ?: BudgetConfig()
            repository.insertConfig(current.copy(currencySymbol = newSymbol))
        }
    }

    fun insertItem(category: String, name: String, amount: Double, isPaid: Boolean, detail: String? = null, date: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            repository.insertItem(BudgetItem(category = category, name = name, amount = amount, isPaid = isPaid, detail = detail, date = date))
        }
    }

    fun updateItem(item: BudgetItem) {
        viewModelScope.launch {
            repository.updateItem(item)
        }
    }

    fun toggleItemPaid(item: BudgetItem) {
        viewModelScope.launch {
            repository.updateItem(item.copy(isPaid = !item.isPaid))
        }
    }

    fun deleteItem(item: BudgetItem) {
        viewModelScope.launch {
            repository.deleteItem(item)
        }
    }

    fun deleteItemById(id: Int) {
        viewModelScope.launch {
            repository.deleteItemById(id)
        }
    }

    // Factory helper
    class Factory(private val repository: BudgetRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(BudgetViewModel::class.java)) {
                return BudgetViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}


data class BudgetUiState(
    val config: BudgetConfig = BudgetConfig(),
    val items: List<BudgetItem> = emptyList(),
    val savingsList: List<BudgetItem> = emptyList(),
    val investmentsList: List<BudgetItem> = emptyList(),
    val debitsList: List<BudgetItem> = emptyList(),
    val subsList: List<BudgetItem> = emptyList(),
    val troskyList: List<BudgetItem> = emptyList(),
    val uberList: List<BudgetItem> = emptyList(),
    val foodList: List<BudgetItem> = emptyList(),
    val miscList: List<BudgetItem> = emptyList(),
    val income: Double = 10000.0,
    val ruleSIPlanned: Double = 3000.0,
    val ruleDebitsSubsPlanned: Double = 2000.0,
    val ruleRegularPlanned: Double = 5000.0,
    val totalSavingsPlanned: Double = 0.0,
    val totalSavingsPaid: Double = 0.0,
    val totalInvestPlanned: Double = 0.0,
    val totalInvestPaid: Double = 0.0,
    val totalDebitsPlanned: Double = 0.0,
    val totalDebitsPaid: Double = 0.0,
    val totalSubsPlanned: Double = 0.0,
    val totalSubsPaid: Double = 0.0,
    val totalTrosky: Double = 0.0,
    val totalUber: Double = 0.0,
    val totalRegularSpent: Double = 0.0,
    val totalFoodSpent: Double = 0.0,
    val totalMiscSpent: Double = 0.0,
    val totalS_ISpentActual: Double = 0.0,
    val totalS_IPlannedActual: Double = 0.0,
    val totalDebitsSubsSpentActual: Double = 0.0,
    val totalDebitsSubsPlannedActual: Double = 0.0
)
