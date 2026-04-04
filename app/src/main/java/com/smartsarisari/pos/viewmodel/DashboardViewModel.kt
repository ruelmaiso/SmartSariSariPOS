package com.smartsarisari.pos.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartsarisari.pos.database.BestSellingItemSummary
import com.smartsarisari.pos.database.ItemEntity
import com.smartsarisari.pos.repository.PosRepository
import kotlinx.coroutines.launch

class DashboardViewModel(private val repository: PosRepository) : ViewModel() {
    val dailyIncome = MutableLiveData(0.0)
    val weeklyIncome = MutableLiveData(0.0)
    val monthlyIncome = MutableLiveData(0.0)
    val yearlyIncome = MutableLiveData(0.0)
    val bestSellingItems = MutableLiveData<List<BestSellingItemSummary>>(emptyList())
    val lowStockItems = MutableLiveData<List<ItemEntity>>(emptyList())
    val outOfStockItems = MutableLiveData<List<ItemEntity>>(emptyList())
    val message = MutableLiveData<String>()

    fun load() {
        viewModelScope.launch {
            runCatching {
                DashboardSnapshot(
                    dailyIncome = repository.getDailyIncome(),
                    weeklyIncome = repository.getWeeklyIncome(),
                    monthlyIncome = repository.getMonthlyIncome(),
                    yearlyIncome = repository.getYearlyIncome(),
                    bestSellingItems = repository.getBestSellingItems(),
                    lowStockItems = repository.getLowStockItems(),
                    outOfStockItems = repository.getOutOfStockItems()
                )
            }.onSuccess { snapshot ->
                dailyIncome.value = snapshot.dailyIncome
                weeklyIncome.value = snapshot.weeklyIncome
                monthlyIncome.value = snapshot.monthlyIncome
                yearlyIncome.value = snapshot.yearlyIncome
                bestSellingItems.value = snapshot.bestSellingItems
                lowStockItems.value = snapshot.lowStockItems
                outOfStockItems.value = snapshot.outOfStockItems
            }.onFailure {
                message.value = it.message ?: "Unable to load dashboard."
            }
        }
    }
}

class DashboardVmFactory(private val repository: PosRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T = DashboardViewModel(repository) as T
}

private data class DashboardSnapshot(
    val dailyIncome: Double,
    val weeklyIncome: Double,
    val monthlyIncome: Double,
    val yearlyIncome: Double,
    val bestSellingItems: List<BestSellingItemSummary>,
    val lowStockItems: List<ItemEntity>,
    val outOfStockItems: List<ItemEntity>
)
