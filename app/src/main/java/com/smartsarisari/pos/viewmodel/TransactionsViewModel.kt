package com.smartsarisari.pos.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.LiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.smartsarisari.pos.database.TransactionEntity
import com.smartsarisari.pos.repository.PosRepository

class TransactionsViewModel(private val repository: PosRepository) : ViewModel() {
    private val searchQuery = MutableLiveData("")
    val transactions: LiveData<List<TransactionEntity>> = searchQuery.switchMap { query ->
        repository.observeTransactions(query)
    }

    fun setSearchQuery(query: String) {
        val normalized = query.trim()
        if (searchQuery.value == normalized) return
        searchQuery.value = normalized
    }
}

class TransactionsVmFactory(private val repository: PosRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T = TransactionsViewModel(repository) as T
}
