package com.smartsarisari.pos.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "items",
    indices = [
        Index(value = ["barcode"], unique = true),
        Index(value = ["name"], unique = true),
        Index(value = ["status"])
    ]
)
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "item_id") val itemId: Int = 0,
    val barcode: String,
    val name: String,
    val price: Double,
    val stock: Int,
    val category: String,
    val status: String = "ACTIVE",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "last_modified_at") val lastModifiedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String
)

@Entity(
    tableName = "pos_items",
    foreignKeys = [ForeignKey(entity = ItemEntity::class, parentColumns = ["item_id"], childColumns = ["item_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["item_id"]), Index(value = ["barcode"], unique = true)]
)
data class PosItemEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "pos_item_id") val posItemId: Int = 0,
    @ColumnInfo(name = "item_id") val itemId: Int,
    val barcode: String,
    val status: String = "ACTIVE"
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["status"]),
        Index(value = ["customer_name"]),
        Index(value = ["status", "customer_name"]),
        Index(value = ["created_at"]),
        Index(value = ["paid_at"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "transaction_id") val transactionId: Int = 0,
    @ColumnInfo(name = "customer_name") val customerName: String? = null,
    val status: String = TransactionStatus.PAID,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "paid_at") val paidAt: Long? = null,
    @ColumnInfo(name = "total_amount") val totalAmount: Double,
    @ColumnInfo(name = "payment_type") val paymentType: String
)

@Entity(
    tableName = "transaction_items",
    foreignKeys = [
        ForeignKey(entity = TransactionEntity::class, parentColumns = ["transaction_id"], childColumns = ["transaction_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ItemEntity::class, parentColumns = ["item_id"], childColumns = ["item_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["transaction_id"]), Index(value = ["item_id"])]
)
data class TransactionItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "transaction_id") val transactionId: Int,
    @ColumnInfo(name = "item_id") val itemId: Int,
    val quantity: Int,
    val price: Double,
    val subtotal: Double
)

@Entity(
    tableName = "inventory_logs",
    foreignKeys = [ForeignKey(entity = ItemEntity::class, parentColumns = ["item_id"], childColumns = ["item_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["item_id"])]
)
data class InventoryLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "item_id") val itemId: Int,
    @ColumnInfo(name = "change_type") val changeType: String,
    val quantity: Int,
    val date: Long = System.currentTimeMillis()
)

data class CheckoutLine(
    val itemId: Int,
    val quantity: Int,
    val price: Double,
    val subtotal: Double
)

data class BestSellingItemSummary(
    @ColumnInfo(name = "item_id") val itemId: Int,
    @ColumnInfo(name = "item_name") val itemName: String,
    @ColumnInfo(name = "total_quantity") val totalQuantity: Long,
    @ColumnInfo(name = "total_revenue") val totalRevenue: Double
)

object PaymentType {
    const val CASH = "Cash"
    const val CREDIT = "Credit"
}

object TransactionStatus {
    const val PAID = "PAID"
    const val PENDING_CREDIT = "PENDING_CREDIT"
}
