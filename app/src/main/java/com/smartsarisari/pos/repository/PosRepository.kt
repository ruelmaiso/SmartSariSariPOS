package com.smartsarisari.pos.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.LiveData
import com.smartsarisari.pos.database.BestSellingItemSummary
import com.smartsarisari.pos.database.CheckoutLine
import com.smartsarisari.pos.database.ItemEntity
import com.smartsarisari.pos.database.PaymentType
import com.smartsarisari.pos.database.PosDao
import com.smartsarisari.pos.database.TransactionEntity
import com.smartsarisari.pos.database.TransactionItemEntity
import com.smartsarisari.pos.utils.BarcodeGenerator

class PosRepository(private val dao: PosDao) {
    companion object {
        const val DEFAULT_LOW_STOCK_THRESHOLD = 5
    }

    fun observeItems(): LiveData<List<ItemEntity>> = dao.observeActiveItems()
    fun observeTransactions(customerQuery: String = ""): LiveData<List<TransactionEntity>> =
        if (customerQuery.isBlank()) {
            dao.observePaidTransactions()
        } else {
            dao.searchPaidTransactionsByCustomer(customerQuery.trim())
        }

    fun observeCredits(customerQuery: String = ""): LiveData<List<TransactionEntity>> =
        if (customerQuery.isBlank()) {
            dao.observeCredits()
        } else {
            dao.searchCreditsByCustomer(customerQuery.trim())
        }

    suspend fun addManualItem(
        name: String,
        price: Double,
        category: String = "General",
        stock: Int = 0,
        barcode: String? = null
    ): Result<ItemEntity> = runCatching {
        val input = validateItemInput(name, price, stock, category, barcode)
        val timestamp = System.currentTimeMillis()
        dao.findItemByName(input.name)?.let { throw IllegalStateException("Item name already exists.") }

        if (input.barcode != null) {
            dao.getItemByBarcode(input.barcode)?.let { throw IllegalStateException("Barcode already exists.") }
            val id = dao.insertItemIntoMasterAndPos(
                ItemEntity(
                    barcode = input.barcode,
                    name = input.name,
                    price = input.price,
                    stock = input.stock,
                    category = input.category,
                    status = "ACTIVE",
                    lastModifiedAt = timestamp
                )
            )
            ItemEntity(
                itemId = id,
                barcode = input.barcode,
                name = input.name,
                price = input.price,
                stock = input.stock,
                category = input.category,
                status = "ACTIVE",
                lastModifiedAt = timestamp
            )
        } else {
            generateAndInsert(input.name, input.price, input.stock, input.category)
        }
    }

    private suspend fun generateAndInsert(name: String, price: Double, stock: Int, category: String): ItemEntity {
        var attempt = 0
        while (true) {
            attempt++
            val next = dao.maxGeneratedBarcode() + 1
            val barcode = BarcodeGenerator.generate(next)
            val timestamp = System.currentTimeMillis()
            try {
                val id = dao.insertItemIntoMasterAndPos(
                    ItemEntity(
                        barcode = barcode,
                        name = name,
                        price = price,
                        stock = stock,
                        category = category,
                        status = "ACTIVE",
                        lastModifiedAt = timestamp
                    )
                )
                return ItemEntity(
                    itemId = id,
                    barcode = barcode,
                    name = name,
                    price = price,
                    stock = stock,
                    category = category,
                    status = "ACTIVE",
                    lastModifiedAt = timestamp
                )
            } catch (e: SQLiteConstraintException) {
                if (attempt >= 3) throw e
            }
        }
    }

    suspend fun findItemByBarcode(barcode: String): ItemEntity? {
        val normalizedBarcode = barcode.trim()
        val item = dao.findActiveItemByBarcode(normalizedBarcode) ?: return null
        val posItem = dao.findPosItemByBarcode(normalizedBarcode) ?: return null
        return if (posItem.status == "ACTIVE" && item.status == "ACTIVE") item else null
    }

    suspend fun findAnyItemByBarcode(barcode: String): ItemEntity? = dao.getItemByBarcode(barcode.trim())

    suspend fun stockInByBarcode(barcode: String, quantity: Int): Result<ItemEntity> = runCatching {
        dao.stockInByBarcode(barcode.trim(), quantity)
    }

    suspend fun reactivateAndStockInByBarcode(barcode: String, quantity: Int): Result<ItemEntity> = runCatching {
        dao.reactivateAndStockInByBarcode(barcode.trim(), quantity)
    }

    suspend fun getItem(itemId: Int): ItemEntity? = dao.getItem(itemId)

    suspend fun updateItem(item: ItemEntity) =
        dao.updateItem(item.copy(lastModifiedAt = System.currentTimeMillis()))

    suspend fun updateItemFields(itemId: Int, name: String, price: Double, stock: Int, category: String): Result<Unit> = runCatching {
        val input = validateItemInput(name, price, stock, category, barcode = null)
        dao.findItemByName(input.name)?.takeIf { it.itemId != itemId }
            ?.let { throw IllegalStateException("Item name already exists.") }

        dao.updateItemFields(
            itemId = itemId,
            name = input.name,
            price = input.price,
            stock = input.stock,
            category = input.category,
            modifiedAt = System.currentTimeMillis()
        )
    }

    suspend fun softDeleteItem(itemId: Int) = dao.softDeleteItem(itemId)

    suspend fun searchInventory(query: String): List<ItemEntity> = dao.searchActiveItemsByNameOrBarcode(query)

    suspend fun searchPosByName(query: String, limit: Int = 20): List<ItemEntity> = dao.searchActiveItemsByName(query, limit)

    suspend fun checkoutPaid(
        cart: Map<ItemEntity, Int>,
        customerName: String?,
        paymentType: String = PaymentType.CASH,
        createdAt: Long = System.currentTimeMillis()
    ): Int {
        val lines = cart.toCheckoutLines()
        val total = lines.sumOf { it.subtotal }
        return dao.createPaidTransaction(
            customerName = normalizeCustomerName(customerName),
            paymentType = paymentType,
            createdAt = createdAt,
            totalAmount = total,
            items = lines
        )
    }

    suspend fun checkoutCredit(
        cart: Map<ItemEntity, Int>,
        customerName: String?,
        createdAt: Long = System.currentTimeMillis()
    ): Int {
        val lines = cart.toCheckoutLines()
        val total = lines.sumOf { it.subtotal }
        val normalizedCustomerName = normalizeCustomerName(customerName)
            ?: throw IllegalArgumentException("Customer name is required for credit sales.")
        return dao.createCreditTransaction(
            customerName = normalizedCustomerName,
            createdAt = createdAt,
            totalAmount = total,
            items = lines
        )
    }

    suspend fun settleCredit(transactionId: Int): Boolean = dao.markTransactionAsPaid(transactionId)

    suspend fun getTransactionItems(transactionId: Int): List<TransactionItemEntity> = dao.getTransactionItems(transactionId)
    suspend fun getTransaction(transactionId: Int): TransactionEntity? = dao.getTransaction(transactionId)
    suspend fun getAllTransactions(): List<TransactionEntity> = dao.getTransactions()
    suspend fun getAllItems(): List<ItemEntity> = dao.getItems()
    suspend fun getActiveItems(): List<ItemEntity> = dao.getActiveItems()
    suspend fun getDailyIncome(): Double = dao.getDailyIncome()
    suspend fun getWeeklyIncome(): Double = dao.getWeeklyIncome()
    suspend fun getMonthlyIncome(): Double = dao.getMonthlyIncome()
    suspend fun getYearlyIncome(): Double = dao.getYearlyIncome()
    suspend fun getBestSellingItems(): List<BestSellingItemSummary> = dao.getBestSellingItems()
    suspend fun getLowStockItems(threshold: Int = DEFAULT_LOW_STOCK_THRESHOLD): List<ItemEntity> =
        dao.getLowStockItems(threshold.coerceAtLeast(1))
    suspend fun getOutOfStockItems(): List<ItemEntity> = dao.getOutOfStockItems()

    private fun normalizeCustomerName(customerName: String?): String? =
        customerName?.trim()?.takeIf { it.isNotEmpty() }

    private fun validateItemInput(
        name: String,
        price: Double,
        stock: Int,
        category: String,
        barcode: String?
    ): ValidatedItemInput {
        val normalizedName = name.trim().replace(Regex("\\s+"), " ")
        require(normalizedName.isNotEmpty()) { "Item name is required." }
        require(price.isFinite() && price > 0.0) { "Price must be greater than 0." }
        require(stock >= 0) { "Stock cannot be negative." }

        val normalizedCategory = category.trim().replace(Regex("\\s+"), " ").ifBlank { "General" }
        val normalizedBarcode = barcode?.trim()?.takeIf { it.isNotEmpty() }
        require(normalizedBarcode?.contains(' ') != true) { "Barcode cannot contain spaces." }

        return ValidatedItemInput(
            name = normalizedName,
            price = price,
            stock = stock,
            category = normalizedCategory,
            barcode = normalizedBarcode
        )
    }

    private fun Map<ItemEntity, Int>.toCheckoutLines(): List<CheckoutLine> = entries.map { entry ->
        CheckoutLine(
            itemId = entry.key.itemId,
            quantity = entry.value,
            price = entry.key.price,
            subtotal = entry.key.price * entry.value
        )
    }
}

private data class ValidatedItemInput(
    val name: String,
    val price: Double,
    val stock: Int,
    val category: String,
    val barcode: String?
)
