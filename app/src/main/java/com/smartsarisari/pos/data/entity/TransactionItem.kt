package com.smartsarisari.pos.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transaction_items")
data class TransactionItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val transactionId: Long = 0,
    val itemId: Long = 0,
    val quantity: Int = 0,
    val price: Double = 0.0,
    val subtotal: Double = 0.0
)
