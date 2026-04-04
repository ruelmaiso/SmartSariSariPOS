package com.smartsarisari.pos.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartsarisari.pos.database.ItemEntity
import com.smartsarisari.pos.repository.PosRepository
import kotlinx.coroutines.launch

data class StockInDialogState(
    val itemId: Int,
    val itemName: String,
    val barcode: String,
    val currentStock: Int,
    val defaultQuantity: Int = 1,
    val reactivateOnConfirm: Boolean = false
)

data class InactiveItemState(
    val itemId: Int,
    val itemName: String,
    val barcode: String,
    val currentStock: Int
)

class InventoryViewModel(private val repository: PosRepository) : ViewModel() {
    val items: LiveData<List<ItemEntity>> = repository.observeItems()
    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message
    private val _searchResults = MutableLiveData<List<ItemEntity>>()
    val searchResults: LiveData<List<ItemEntity>> = _searchResults
    private val _stockInDialog = MutableLiveData<StockInDialogState?>()
    val stockInDialog: LiveData<StockInDialogState?> = _stockInDialog
    private val _inactiveItemPrompt = MutableLiveData<InactiveItemState?>()
    val inactiveItemPrompt: LiveData<InactiveItemState?> = _inactiveItemPrompt
    private val _openAddItem = MutableLiveData<String?>()
    val openAddItem: LiveData<String?> = _openAddItem
    private val _openItemDetails = MutableLiveData<Int?>()
    val openItemDetails: LiveData<Int?> = _openItemDetails
    private var currentQuery: String = ""

    fun addItem(name: String, price: Double, stock: Int, category: String, barcode: String?) {
        viewModelScope.launch {
            repository.addManualItem(name, price, category = category, stock = stock, barcode = barcode)
                .onSuccess { _message.value = "Item saved successfully." }
                .onFailure { _message.value = it.message ?: "Failed to add item." }
        }
    }

    fun search(query: String) {
        currentQuery = query.trim()
        viewModelScope.launch {
            if (currentQuery.isEmpty()) {
                _searchResults.value = items.value ?: emptyList()
            } else {
                _searchResults.value = repository.searchInventory(currentQuery)
            }
        }
    }

    fun onBarcodeScanned(rawBarcode: String) {
        val barcode = rawBarcode.trim()
        if (barcode.isEmpty()) {
            _message.value = "Barcode is empty."
            return
        }
        if (_stockInDialog.value?.barcode?.let { it != barcode } == true) {
            _message.value = "Finish the current stock-in first."
            return
        }
        if (_inactiveItemPrompt.value?.barcode?.let { it != barcode } == true) {
            _message.value = "Finish the current inactive item prompt first."
            return
        }

        viewModelScope.launch {
            val item = repository.findAnyItemByBarcode(barcode)
            when {
                item == null -> _openAddItem.value = barcode
                item.status == "ACTIVE" -> showStockInDialog(item, reactivateOnConfirm = false)
                else -> {
                    _inactiveItemPrompt.value = InactiveItemState(
                        itemId = item.itemId,
                        itemName = item.name,
                        barcode = item.barcode,
                        currentStock = item.stock
                    )
                }
            }
        }
    }

    fun confirmStockIn(barcode: String, quantity: Int, reactivateOnConfirm: Boolean) {
        if (quantity <= 0) {
            _message.value = "Quantity must be greater than 0."
            return
        }

        viewModelScope.launch {
            val result = if (reactivateOnConfirm) {
                repository.reactivateAndStockInByBarcode(barcode, quantity)
            } else {
                repository.stockInByBarcode(barcode, quantity)
            }

            result.onSuccess {
                refreshSearchResults()
                _message.value = if (reactivateOnConfirm) {
                    "Item reactivated and stock updated."
                } else {
                    "Stock updated."
                }
                clearBarcodeEvents()
            }.onFailure {
                _stockInDialog.value = null
                _message.value = it.message ?: "Failed to update stock."
            }
        }
    }

    fun prepareReactivationStockIn(item: InactiveItemState) {
        _inactiveItemPrompt.value = null
        _stockInDialog.value = StockInDialogState(
            itemId = item.itemId,
            itemName = item.itemName,
            barcode = item.barcode,
            currentStock = item.currentStock,
            reactivateOnConfirm = true
        )
    }

    fun openExistingItemDetails(itemId: Int) {
        _inactiveItemPrompt.value = null
        _openItemDetails.value = itemId
    }

    fun clearStockInDialog() {
        _stockInDialog.value = null
    }

    fun clearInactivePrompt() {
        _inactiveItemPrompt.value = null
    }

    fun clearOpenAddItem() {
        _openAddItem.value = null
    }

    fun clearOpenItemDetails() {
        _openItemDetails.value = null
    }

    private fun clearBarcodeEvents() {
        _stockInDialog.value = null
        _inactiveItemPrompt.value = null
        _openAddItem.value = null
        _openItemDetails.value = null
    }

    private fun showStockInDialog(item: ItemEntity, reactivateOnConfirm: Boolean) {
        val current = _stockInDialog.value
        if (current != null && current.barcode != item.barcode) {
            _message.value = "Finish the current stock-in first."
            return
        }

        _stockInDialog.value = if (
            current != null &&
            current.barcode == item.barcode &&
            current.reactivateOnConfirm == reactivateOnConfirm
        ) {
            current.copy(
                currentStock = item.stock,
                defaultQuantity = current.defaultQuantity + 1
            )
        } else {
            StockInDialogState(
                itemId = item.itemId,
                itemName = item.name,
                barcode = item.barcode,
                currentStock = item.stock,
                reactivateOnConfirm = reactivateOnConfirm
            )
        }
    }

    private suspend fun refreshSearchResults() {
        _searchResults.value = if (currentQuery.isEmpty()) {
            items.value ?: emptyList()
        } else {
            repository.searchInventory(currentQuery)
        }
    }
}

class InventoryVmFactory(private val repository: PosRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T = InventoryViewModel(repository) as T
}
