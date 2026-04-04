package com.smartsarisari.pos.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartsarisari.pos.database.ItemEntity
import com.smartsarisari.pos.database.PaymentType
import com.smartsarisari.pos.repository.PosRepository
import com.smartsarisari.pos.utils.ReceiptFormatter
import kotlinx.coroutines.launch

object CheckoutMode {
    const val PAID = "PAID"
    const val CREDIT = "CREDIT"
}

class PosViewModel(private val repository: PosRepository) : ViewModel() {
    val cart = MutableLiveData<MutableMap<ItemEntity, Int>>(mutableMapOf())
    val total = MutableLiveData(0.0)
    val message = MutableLiveData<String>()
    val receipt = MutableLiveData<String>()
    val searchResults = MutableLiveData<List<ItemEntity>>()
    val customerName = MutableLiveData("")
    val paymentMode = MutableLiveData(CheckoutMode.PAID)
    val isCheckoutInProgress = MutableLiveData(false)

    fun addByBarcode(barcode: String) {
        viewModelScope.launch {
            val item = repository.findItemByBarcode(barcode)
            if (item == null) {
                val existingItem = repository.findAnyItemByBarcode(barcode)
                message.value = when {
                    existingItem == null -> "Barcode not found in POS inventory."
                    existingItem.status != "ACTIVE" -> "${existingItem.name} is inactive."
                    existingItem.stock <= 0 -> "${existingItem.name} is out of stock."
                    else -> "${existingItem.name} is not available in POS inventory."
                }
                return@launch
            }
            addItemToCart(item)
        }
    }

    fun searchByName(query: String) {
        viewModelScope.launch {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) {
                searchResults.value = emptyList()
                return@launch
            }
            searchResults.value = repository.searchPosByName(trimmed)
        }
    }

    fun addToCart(item: ItemEntity) {
        addItemToCart(item)
    }

    fun updateQty(item: ItemEntity, delta: Int) {
        val map = cart.value?.toMutableMap() ?: mutableMapOf()
        val existingEntry = map.entries.firstOrNull { it.key.itemId == item.itemId } ?: return
        val updatedQuantity = existingEntry.value + delta

        if (delta > 0 && !canAddMore(item, existingEntry.value)) {
            return
        }

        map.remove(existingEntry.key)
        if (updatedQuantity > 0) {
            map[item] = updatedQuantity
        }
        cart.value = map
        computeTotal()
    }

    fun cancelTransaction() {
        cart.value = mutableMapOf()
        total.value = 0.0
        customerName.value = ""
        paymentMode.value = CheckoutMode.PAID
        isCheckoutInProgress.value = false
    }

    fun setCustomerName(value: String) {
        customerName.value = value
    }

    fun setPaymentMode(mode: String) {
        paymentMode.value = if (mode == CheckoutMode.CREDIT) CheckoutMode.CREDIT else CheckoutMode.PAID
    }

    fun checkoutSelectedMode() {
        if (isCheckoutInProgress.value == true) return
        viewModelScope.launch {
            val snapshot = cart.value?.toMap().orEmpty()
            if (snapshot.isEmpty()) {
                message.value = "Cart is empty."
                return@launch
            }
            val currentMode = paymentMode.value ?: CheckoutMode.PAID
            val currentCustomerName = customerName.value
            if (currentMode == CheckoutMode.CREDIT && currentCustomerName.isNullOrBlank()) {
                message.value = "Customer name is required for credit sales."
                return@launch
            }
            val createdAt = System.currentTimeMillis()
            isCheckoutInProgress.value = true

            runCatching {
                if (currentMode == CheckoutMode.CREDIT) {
                    repository.checkoutCredit(snapshot, currentCustomerName, createdAt)
                } else {
                    repository.checkoutPaid(snapshot, currentCustomerName, PaymentType.CASH, createdAt)
                }
            }.onSuccess { id ->
                val computedTotal = snapshot.entries.sumOf { it.key.price * it.value }
                if (currentMode == CheckoutMode.CREDIT) {
                    message.value = "Credit saved successfully."
                } else {
                    receipt.value = ReceiptFormatter.buildReceipt(
                        transactionId = id,
                        cart = snapshot,
                        total = computedTotal,
                        customerName = currentCustomerName,
                        paymentType = PaymentType.CASH,
                        createdAt = createdAt
                    )
                    message.value = "Payment successful."
                }
                cancelTransaction()
            }.onFailure {
                message.value = it.message ?: "Unable to complete transaction."
            }

            isCheckoutInProgress.value = false
        }
    }

    fun consumeReceipt() {
        receipt.value = ""
    }

    private fun computeTotal() {
        total.value = cart.value?.entries?.sumOf { it.key.price * it.value } ?: 0.0
    }

    private fun addItemToCart(item: ItemEntity) {
        val map = cart.value?.toMutableMap() ?: mutableMapOf()
        val existingEntry = map.entries.firstOrNull { it.key.itemId == item.itemId }
        val currentQuantity = existingEntry?.value ?: 0

        if (!canAddMore(item, currentQuantity)) {
            return
        }

        existingEntry?.key?.let(map::remove)
        map[item] = currentQuantity + 1
        cart.value = map
        computeTotal()
    }

    private fun canAddMore(item: ItemEntity, currentQuantity: Int): Boolean {
        if (item.stock <= 0) {
            message.value = "${item.name} is out of stock."
            return false
        }
        if (currentQuantity >= item.stock) {
            message.value = "Only ${item.stock} in stock for ${item.name}."
            return false
        }
        return true
    }
}

class PosVmFactory(private val repository: PosRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T = PosViewModel(repository) as T
}
