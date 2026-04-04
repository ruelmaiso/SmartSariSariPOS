package com.smartsarisari.pos.utils

import com.smartsarisari.pos.database.ItemEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReceiptFormatter {
    fun buildReceipt(
        transactionId: Int,
        cart: Map<ItemEntity, Int>,
        total: Double,
        customerName: String?,
        paymentType: String,
        createdAt: Long
    ): String {
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val lines = cart.entries.joinToString("\n") {
            "${it.key.name} x${it.value} @ ${"%.2f".format(it.key.price)} = ${"%.2f".format(it.key.price * it.value)}"
        }
        val customerLine = customerName?.trim()?.takeIf { it.isNotEmpty() } ?: "Walk-in Customer"
        return """
            Smart Sari-Sari Store
            Transaction ID: $transactionId
            Customer: $customerLine
            Payment: $paymentType
            Date: ${df.format(Date(createdAt))}
            ------------------------------
            $lines
            ------------------------------
            Total: ${"%.2f".format(total)}
        """.trimIndent()
    }
}
