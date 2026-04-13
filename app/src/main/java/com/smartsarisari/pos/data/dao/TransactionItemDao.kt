package com.smartsarisari.pos.data.dao

import androidx.room.*
import com.smartsarisari.pos.data.entity.TransactionItem

@Dao
interface TransactionItemDao {
    @Query("SELECT * FROM transaction_items WHERE transactionId = :transactionId")
    suspend fun getItemsForTransaction(transactionId: Long): List<TransactionItem>

    @Query("SELECT * FROM transaction_items")
    suspend fun getAllTransactionItems(): List<TransactionItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TransactionItem>)

    @Query("DELETE FROM transaction_items")
    suspend fun deleteAll()
}
