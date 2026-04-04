package com.smartsarisari.pos.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.smartsarisari.pos.database.TransactionEntity
import com.smartsarisari.pos.repository.PosRepository
import kotlinx.coroutines.launch

class CreditsViewModel(private val repository: PosRepository) : ViewModel() {
    private val searchQuery = MutableLiveData("")
    val credits: LiveData<List<TransactionEntity>> = searchQuery.switchMap { query ->
        repository.observeCredits(query)
    }
    val message = MutableLiveData<String>()
    val settlingTransactionId = MutableLiveData<Int?>(null)

    fun setSearchQuery(query: String) {
        val normalized = query.trim()
        if (searchQuery.value == normalized) return
        searchQuery.value = normalized
    }

    fun settleCredit(transactionId: Int) {
        if (settlingTransactionId.value == transactionId) return
        viewModelScope.launch {
            settlingTransactionId.value = transactionId
            runCatching {
                repository.settleCredit(transactionId)
            }.onSuccess { updated ->
                message.value = if (updated) {
                    "Credit marked as paid."
                } else {
                    "Transaction is already paid."
                }
            }.onFailure {
                message.value = it.message ?: "Unable to settle credit."
            }
            settlingTransactionId.value = null
        }
    }
}

class CreditsVmFactory(private val repository: PosRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T = CreditsViewModel(repository) as T
}
