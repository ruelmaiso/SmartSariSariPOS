package com.smartsarisari.pos.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartsarisari.pos.database.ItemEntity
import com.smartsarisari.pos.repository.PosRepository
import kotlinx.coroutines.launch

class ItemEditViewModel(private val repository: PosRepository) : ViewModel() {
    private val _item = MutableLiveData<ItemEntity?>()
    val item: LiveData<ItemEntity?> = _item

    private val _message = MutableLiveData<String>()
    val message: LiveData<String> = _message

    fun loadItem(itemId: Int) {
        viewModelScope.launch { _item.value = repository.getItem(itemId) }
    }

    fun saveNewItem(name: String, price: Double, stock: Int, category: String, barcode: String?) {
        viewModelScope.launch {
            repository.addManualItem(name, price, category, stock, barcode)
                .onSuccess {
                    _item.value = it
                    _message.value = "Item saved."
                }
                .onFailure { _message.value = it.message ?: "Failed to save item." }
        }
    }

    fun updateCurrentItem(name: String, price: Double, stock: Int, category: String) {
        val current = _item.value ?: return
        viewModelScope.launch {
            repository.updateItemFields(current.itemId, name, price, stock, category)
                .onSuccess {
                    _message.value = "Item updated."
                    loadItem(current.itemId)
                }
                .onFailure {
                    _message.value = it.message ?: "Failed to update item."
                }
        }
    }

    fun softDeleteCurrentItem() {
        val current = _item.value ?: return
        viewModelScope.launch {
            repository.softDeleteItem(current.itemId)
            _message.value = "Item marked inactive."
            loadItem(current.itemId)
        }
    }
}

class ItemEditVmFactory(private val repository: PosRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T = ItemEditViewModel(repository) as T
}
