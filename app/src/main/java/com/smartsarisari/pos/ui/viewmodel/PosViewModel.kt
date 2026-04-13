package com.smartsarisari.pos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartsarisari.pos.data.entity.*
import com.smartsarisari.pos.data.repository.*
import com.smartsarisari.pos.util.AppSettings
import com.smartsarisari.pos.util.PreferencesManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ToastMessage(val message: String, val visible: Boolean = true)

class PosViewModel(
    private val repository: PosRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    // Factory for dependency injection
    class Factory(
        private val repository: PosRepository,
        private val preferencesManager: PreferencesManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PosViewModel(repository, preferencesManager) as T
        }
    }

    // ─── Data Flows ────────────────────────────────────────────
    val allItems: StateFlow<List<Item>> = repository.activeItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allTransactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val pendingCredits: StateFlow<List<Transaction>> = repository.pendingCredits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = preferencesManager.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val introSeen: StateFlow<Boolean> = preferencesManager.introSeenFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // ─── Cart State ────────────────────────────────────────────
    private val _cart = MutableStateFlow<List<CartItemData>>(emptyList())
    val cart: StateFlow<List<CartItemData>> = _cart.asStateFlow()

    val cartTotal: StateFlow<Double> = _cart.map { items ->
        items.sumOf { it.price * it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val cartItemCount: StateFlow<Int> = _cart.map { items ->
        items.sumOf { it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // ─── Toast ─────────────────────────────────────────────────
    private val _toast = MutableStateFlow(ToastMessage(""))
    val toast: StateFlow<ToastMessage> = _toast.asStateFlow()

    fun showToast(message: String) {
        viewModelScope.launch {
            _toast.emit(ToastMessage(message))
            kotlinx.coroutines.delay(3000)
            _toast.emit(ToastMessage("", false))
        }
    }

    // ─── Cart Operations ───────────────────────────────────────
    fun addToCart(item: Item) {
        val current = _cart.value.toMutableList()
        val existing = current.find { it.itemId == item.itemId }
        if (existing != null) {
            if (existing.quantity >= item.stock) return
            existing.quantity++
        } else {
            if (item.stock <= 0) return
            current.add(CartItemData(item.itemId, item.name, item.price, item.stock, 1))
        }
        _cart.value = current
    }

    fun updateCartQuantity(itemId: Long, quantity: Int) {
        if (quantity <= 0) {
            removeFromCart(itemId)
            return
        }
        _cart.value = _cart.value.map { ci ->
            if (ci.itemId == itemId) ci.copy(quantity = minOf(quantity, ci.stock)) else ci
        }
    }

    fun removeFromCart(itemId: Long) {
        _cart.value = _cart.value.filter { it.itemId != itemId }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    // ─── Transaction Operations ────────────────────────────────
    private val _lastTransactionId = MutableStateFlow<Long?>(null)
    val lastTransactionId: StateFlow<Long?> = _lastTransactionId.asStateFlow()

    fun createPaidTransaction(customerName: String?) {
        viewModelScope.launch {
            if (_cart.value.isEmpty()) {
                showToast("Cart is empty")
                return@launch
            }
            val tx = repository.createTransaction(customerName, "Cash", _cart.value)
            _lastTransactionId.value = tx.transactionId
            _cart.value = emptyList()
            showToast("Payment successful!")
        }
    }

    fun createCreditTransaction(customerName: String) {
        viewModelScope.launch {
            if (_cart.value.isEmpty()) {
                showToast("Cart is empty")
                return@launch
            }
            val tx = repository.createTransaction(customerName, "Credit", _cart.value)
            _lastTransactionId.value = tx.transactionId
            _cart.value = emptyList()
            showToast("Credit transaction recorded!")
        }
    }

    fun settleCredit(transactionId: Long) {
        viewModelScope.launch {
            repository.settleCredit(transactionId)
            showToast("Credit settled successfully!")
        }
    }

    fun consumeLastTransactionId() {
        _lastTransactionId.value = null
    }

    // ─── Search ────────────────────────────────────────────────
    private val _searchResults = MutableStateFlow<List<Item>>(emptyList())
    val searchResults: StateFlow<List<Item>> = _searchResults.asStateFlow()

    fun searchItems(query: String) {
        viewModelScope.launch {
            _searchResults.value = if (query.isBlank()) emptyList() else repository.searchItems(query)
        }
    }

    fun clearSearchResults() { _searchResults.value = emptyList() }

    // ─── Barcode Lookup ──────────────────────────────────────
    fun findAndAddToCartByBarcode(barcode: String) {
        viewModelScope.launch {
            val item = repository.getItemByBarcode(barcode)
            if (item != null && item.status == "ACTIVE") {
                addToCart(item)
                showToast("${item.name} added to cart")
            } else if (item != null && item.status != "ACTIVE") {
                showToast("${item.name} is no longer active")
            } else {
                showToast("No item found for barcode: $barcode")
            }
        }
    }

    suspend fun getItemByBarcode(barcode: String): Item? = repository.getItemByBarcode(barcode)

    // ─── Analytics ─────────────────────────────────────────────
    private val _todayIncome = MutableStateFlow(TodayIncome())
    val todayIncome: StateFlow<TodayIncome> = _todayIncome.asStateFlow()

    private val _lowStockItems = MutableStateFlow<List<Item>>(emptyList())
    val lowStockItems: StateFlow<List<Item>> = _lowStockItems.asStateFlow()

    private val _outOfStockItems = MutableStateFlow<List<Item>>(emptyList())
    val outOfStockItems: StateFlow<List<Item>> = _outOfStockItems.asStateFlow()

    private val _weeklyIncome = MutableStateFlow(0.0)
    val weeklyIncome: StateFlow<Double> = _weeklyIncome.asStateFlow()

    private val _monthlyIncome = MutableStateFlow(0.0)
    val monthlyIncome: StateFlow<Double> = _monthlyIncome.asStateFlow()

    private val _yearlyIncome = MutableStateFlow(0.0)
    val yearlyIncome: StateFlow<Double> = _yearlyIncome.asStateFlow()

    private val _topSellers = MutableStateFlow<List<TopSeller>>(emptyList())
    val topSellers: StateFlow<List<TopSeller>> = _topSellers.asStateFlow()

    private val _dailyChart = MutableStateFlow<List<DailyIncome>>(emptyList())
    val dailyChart: StateFlow<List<DailyIncome>> = _dailyChart.asStateFlow()

    fun refreshDashboardData() {
        viewModelScope.launch {
            _todayIncome.value = repository.getTodayIncome()
            _lowStockItems.value = repository.getLowStockItems()
            _outOfStockItems.value = repository.getOutOfStockItems()
        }
    }

    fun refreshReportsData() {
        viewModelScope.launch {
            _todayIncome.value = repository.getTodayIncome()
            _weeklyIncome.value = repository.getWeeklyIncome()
            _monthlyIncome.value = repository.getMonthlyIncome()
            _yearlyIncome.value = repository.getYearlyIncome()
            _topSellers.value = repository.getTopSellers()
            _dailyChart.value = repository.getDailyIncomeForChart()
            _lowStockItems.value = repository.getLowStockItems()
            _outOfStockItems.value = repository.getOutOfStockItems()
        }
    }

    // ─── Item Operations ───────────────────────────────────────
    fun addItem(name: String, price: Double, stock: Int, category: String, barcode: String) {
        viewModelScope.launch {
            repository.addItem(name, price, stock, category, barcode)
            showToast("Item added successfully!")
        }
    }

    fun updateItem(itemId: Long, name: String, price: Double, category: String) {
        viewModelScope.launch {
            repository.updateItem(itemId, name, price, category)
            showToast("Item updated successfully!")
        }
    }

    fun deactivateItem(itemId: Long) {
        viewModelScope.launch {
            repository.deactivateItem(itemId)
            showToast("Item deactivated")
        }
    }

    fun stockIn(itemId: Long, quantity: Int) {
        viewModelScope.launch {
            repository.stockIn(itemId, quantity)
            showToast("Stock updated!")
        }
    }

    suspend fun getItemById(itemId: Long): Item? = repository.getItemById(itemId)

    suspend fun getTransactionItems(transactionId: Long): List<TransactionItem> =
        repository.getTransactionItems(transactionId)

    suspend fun searchTransactions(query: String): List<Transaction> =
        repository.searchTransactions(query)

    // ─── Settings ──────────────────────────────────────────────
    fun updateStoreName(value: String) {
        viewModelScope.launch { preferencesManager.updateStoreName(value) }
    }
    fun updateOwnerName(value: String) {
        viewModelScope.launch { preferencesManager.updateOwnerName(value) }
    }
    fun updateContactNumber(value: String) {
        viewModelScope.launch { preferencesManager.updateContactNumber(value) }
    }
    fun updateStoreAddress(value: String) {
        viewModelScope.launch { preferencesManager.updateStoreAddress(value) }
    }
    fun updateReceiptHeader(value: String) {
        viewModelScope.launch { preferencesManager.updateReceiptHeader(value) }
    }
    fun updateReceiptFooter(value: String) {
        viewModelScope.launch { preferencesManager.updateReceiptFooter(value) }
    }
    fun updateLowStockThreshold(value: Int) {
        viewModelScope.launch { preferencesManager.updateLowStockThreshold(value) }
    }
    fun updateAutoPrintReceipt(value: Boolean) {
        viewModelScope.launch { preferencesManager.updateAutoPrintReceipt(value) }
    }
    fun updateSoundEnabled(value: Boolean) {
        viewModelScope.launch { preferencesManager.updateSoundEnabled(value) }
    }
    fun updateNotificationsEnabled(value: Boolean) {
        viewModelScope.launch { preferencesManager.updateNotificationsEnabled(value) }
    }

    // ─── Intro ─────────────────────────────────────────────────
    fun markIntroSeen() {
        viewModelScope.launch { preferencesManager.setIntroSeen() }
    }

    // ─── Seed ──────────────────────────────────────────────────
    fun seedData() {
        viewModelScope.launch { repository.seedDataIfEmpty() }
    }

    // ─── Clear All ─────────────────────────────────────────────
    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            showToast("Data cleared")
        }
    }
}
