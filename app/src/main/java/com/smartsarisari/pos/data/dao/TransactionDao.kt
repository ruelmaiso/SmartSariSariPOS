package com.smartsarisari.pos.data.dao

import androidx.room.*
import com.smartsarisari.pos.data.entity.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY createdAt DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE transactionId = :transactionId")
    suspend fun getTransactionById(transactionId: Long): Transaction?

    @Query("SELECT * FROM transactions WHERE status = 'PENDING_CREDIT' ORDER BY createdAt DESC")
    fun getPendingCredits(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE (customerName LIKE '%' || :query || '%' OR CAST(transactionId AS TEXT) LIKE '%' || :query || '%') ORDER BY createdAt DESC")
    suspend fun searchTransactions(query: String): List<Transaction>

    @Query("SELECT * FROM transactions WHERE status = 'PAID' AND paidAt >= :startOfDay")
    suspend fun getTodayPaidTransactions(startOfDay: Long): List<Transaction>

    @Query("SELECT * FROM transactions WHERE status = 'PAID' AND paidAt >= :weekStart")
    suspend fun getWeeklyPaidTransactions(weekStart: Long): List<Transaction>

    @Query("SELECT * FROM transactions WHERE status = 'PAID' AND paidAt >= :monthStart")
    suspend fun getMonthlyPaidTransactions(monthStart: Long): List<Transaction>

    @Query("SELECT * FROM transactions WHERE status = 'PAID' AND paidAt >= :yearStart")
    suspend fun getYearlyPaidTransactions(yearStart: Long): List<Transaction>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: Transaction)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<Transaction>)

    @Query("UPDATE transactions SET status = 'PAID', paidAt = :paidAt WHERE transactionId = :transactionId")
    suspend fun settleCredit(transactionId: Long, paidAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
