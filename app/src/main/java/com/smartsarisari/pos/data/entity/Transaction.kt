package com.smartsarisari.pos.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey
    val transactionId: Long = System.currentTimeMillis(),
    val customerName: String? = null,
    val status: String = "PAID", // PAID or PENDING_CREDIT
    val createdAt: Long = System.currentTimeMillis(),
    val paidAt: Long? = null,
    val totalAmount: Double = 0.0,
    val paymentType: String = "Cash" // Cash or Credit
)
