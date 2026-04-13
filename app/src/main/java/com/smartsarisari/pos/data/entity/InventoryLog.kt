package com.smartsarisari.pos.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "inventory_logs")
data class InventoryLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val itemId: Long = 0,
    val changeType: String = "SALE", // ADD, STOCK_IN, SALE
    val quantity: Int = 0,
    val date: Long = System.currentTimeMillis()
)
