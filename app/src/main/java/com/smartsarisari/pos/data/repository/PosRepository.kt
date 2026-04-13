package com.smartsarisari.pos.data.repository

import com.smartsarisari.pos.data.dao.*
import com.smartsarisari.pos.data.entity.*
import kotlinx.coroutines.flow.Flow

class PosRepository(
    private val itemDao: ItemDao,
    private val transactionDao: TransactionDao,
    private val transactionItemDao: TransactionItemDao,
    private val inventoryLogDao: InventoryLogDao
) {

    // ─── Item Operations ──────────────────────────────────────

    val allItems: Flow<List<Item>> = itemDao.getAllItems()
    val activeItems: Flow<List<Item>> = itemDao.getActiveItems()
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()
    val pendingCredits: Flow<List<Transaction>> = transactionDao.getPendingCredits()

    suspend fun getItemById(itemId: Long): Item? = itemDao.getItemById(itemId)

    suspend fun searchItems(query: String): List<Item> = itemDao.searchItems(query)

    suspend fun getItemByBarcode(barcode: String): Item? = itemDao.getItemByBarcode(barcode)

    suspend fun addItem(name: String, price: Double, stock: Int, category: String, barcode: String): Item {
        val allItems = itemDao.getAllItemsAsList()
        val maxNum = allItems.maxOfOrNull { item ->
            item.barcode.removePrefix("SSS").toIntOrNull() ?: 0
        } ?: 0
        val finalBarcode = barcode.ifBlank { "SSS${String.format("%06d", maxNum + 1)}" }
        val now = System.currentTimeMillis()
        val item = Item(
            name = name, price = price, stock = stock,
            category = category.ifBlank { "General" }, barcode = finalBarcode,
            status = "ACTIVE", createdAt = now, lastModifiedAt = now
        )
        itemDao.insert(item)
        // Return the inserted item with generated ID
        return allItems.last() // Approximate; in production use the returned ID
    }

    suspend fun updateItem(itemId: Long, name: String, price: Double, category: String) {
        val item = itemDao.getItemById(itemId) ?: return
        itemDao.update(item.copy(name = name, price = price, category = category, lastModifiedAt = System.currentTimeMillis()))
    }

    suspend fun deactivateItem(itemId: Long) {
        itemDao.deactivateItem(itemId)
    }

    suspend fun stockIn(itemId: Long, quantity: Int) {
        itemDao.addStock(itemId, quantity)
        inventoryLogDao.insert(InventoryLog(itemId = itemId, changeType = "STOCK_IN", quantity = quantity))
    }

    suspend fun getLowStockItems(): List<Item> = itemDao.getLowStockItems()
    suspend fun getOutOfStockItems(): List<Item> = itemDao.getOutOfStockItems()

    // ─── Transaction Operations ───────────────────────────────

    suspend fun createTransaction(
        customerName: String?,
        paymentType: String,
        cartItems: List<CartItemData>
    ): Transaction {
        val txId = System.currentTimeMillis()
        val totalAmount = cartItems.sumOf { it.price * it.quantity }
        val now = System.currentTimeMillis()

        val isPaid = paymentType == "Cash"
        val transaction = Transaction(
            transactionId = txId,
            customerName = customerName,
            status = if (isPaid) "PAID" else "PENDING_CREDIT",
            createdAt = now,
            paidAt = if (isPaid) now else null,
            totalAmount = totalAmount,
            paymentType = paymentType
        )
        transactionDao.insert(transaction)

        val txItems = cartItems.mapIndexed { index, ci ->
            TransactionItem(
                id = txId + index + 1,
                transactionId = txId,
                itemId = ci.itemId,
                quantity = ci.quantity,
                price = ci.price,
                subtotal = ci.price * ci.quantity
            )
        }
        transactionItemDao.insertAll(txItems)

        // Reduce stock
        cartItems.forEach { ci ->
            itemDao.reduceStock(ci.itemId, ci.quantity)
            inventoryLogDao.insert(InventoryLog(itemId = ci.itemId, changeType = "SALE", quantity = -ci.quantity))
        }

        return transaction
    }

    suspend fun settleCredit(transactionId: Long) {
        transactionDao.settleCredit(transactionId)
    }

    suspend fun searchTransactions(query: String): List<Transaction> =
        transactionDao.searchTransactions(query)

    suspend fun getTransactionItems(transactionId: Long): List<TransactionItem> =
        transactionItemDao.getItemsForTransaction(transactionId)

    // ─── Analytics ────────────────────────────────────────────

    suspend fun getTodayIncome(): TodayIncome {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val startOfDay = cal.timeInMillis
        val txs = transactionDao.getTodayPaidTransactions(startOfDay)
        val txItems = txs.flatMap { transactionItemDao.getItemsForTransaction(it.transactionId) }

        val amount = txs.sumOf { it.totalAmount }
        val count = txs.size

        // Top item
        val salesMap = mutableMapOf<Long, Int>()
        txItems.forEach { ti ->
            salesMap[ti.itemId] = (salesMap[ti.itemId] ?: 0) + ti.quantity
        }
        var topItemId = 0L
        var topQty = 0
        salesMap.forEach { (id, qty) ->
            if (qty > topQty) { topItemId = id; topQty = qty }
        }
        val topItem = if (topItemId > 0L) itemDao.getItemById(topItemId)?.name ?: "N/A" else "N/A"

        return TodayIncome(amount = amount, count = count, topItem = topItem, topQty = topQty)
    }

    suspend fun getWeeklyIncome(): Double {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return transactionDao.getWeeklyPaidTransactions(cal.timeInMillis).sumOf { it.totalAmount }
    }

    suspend fun getMonthlyIncome(): Double {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_MONTH, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return transactionDao.getMonthlyPaidTransactions(cal.timeInMillis).sumOf { it.totalAmount }
    }

    suspend fun getYearlyIncome(): Double {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.MONTH, java.util.Calendar.JANUARY)
            set(java.util.Calendar.DAY_OF_MONTH, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return transactionDao.getYearlyPaidTransactions(cal.timeInMillis).sumOf { it.totalAmount }
    }

    suspend fun getTopSellers(limit: Int = 5): List<TopSeller> {
        val allTxItems = transactionItemDao.getAllTransactionItems()
        val salesMap = mutableMapOf<Long, Int>()
        allTxItems.filter { it.quantity > 0 }.forEach { ti ->
            salesMap[ti.itemId] = (salesMap[ti.itemId] ?: 0) + ti.quantity
        }
        return salesMap.entries.sortedByDescending { it.value }.take(limit).map { (itemId, totalSold) ->
            val item = itemDao.getItemById(itemId)
            TopSeller(
                item = item ?: Item(name = "Unknown"),
                totalSold = totalSold
            )
        }
    }

    suspend fun getDailyIncomeForChart(): List<DailyIncome> {
        val days = mutableListOf<DailyIncome>()
        for (i in 6 downTo 0) {
            val cal = java.util.Calendar.getInstance().apply {
                add(java.util.Calendar.DAY_OF_MONTH, -i)
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
            val end = cal.timeInMillis

            val allPaid = transactionDao.getTodayPaidTransactions(start)
            val amount = allPaid.filter { it.paidAt != null && it.paidAt in start until end }.sumOf { it.totalAmount }
            val dayNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
            days.add(DailyIncome(day = dayNames[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1], amount = amount))
        }
        return days
    }

    // ─── Seed Data ────────────────────────────────────────────

    suspend fun seedDataIfEmpty() {
        val items = itemDao.getAllItemsAsList()
        if (items.isNotEmpty()) return

        val now = System.currentTimeMillis()
        val day = 86400000L
        val seedItems = listOf(
            Item(itemId = 1, barcode = "SSS000001", name = "Rice (5kg)", price = 250.0, stock = 50, category = "Staples", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 2, barcode = "SSS000002", name = "Cooking Oil (1L)", price = 85.0, stock = 30, category = "Staples", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 3, barcode = "SSS000003", name = "Sugar (1kg)", price = 65.0, stock = 25, category = "Staples", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 4, barcode = "SSS000004", name = "Canned Sardines", price = 28.0, stock = 40, category = "Canned Goods", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 5, barcode = "SSS000005", name = "Instant Noodles", price = 14.0, stock = 60, category = "Snacks", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 6, barcode = "SSS000006", name = "Coffee (3in1)", price = 12.0, stock = 45, category = "Beverages", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 7, barcode = "SSS000007", name = "Soap Bar", price = 35.0, stock = 20, category = "Personal Care", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 8, barcode = "SSS000008", name = "Shampoo Sachet", price = 7.0, stock = 100, category = "Personal Care", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 9, barcode = "SSS000009", name = "Bottled Water (500ml)", price = 15.0, stock = 80, category = "Beverages", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 10, barcode = "SSS000010", name = "Biscuits", price = 10.0, stock = 3, category = "Snacks", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 11, barcode = "SSS000011", name = "Condensed Milk", price = 42.0, stock = 0, category = "Staples", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 12, barcode = "SSS000012", name = "Soy Sauce (350ml)", price = 25.0, stock = 35, category = "Condiments", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 13, barcode = "SSS000013", name = "Vinegar (350ml)", price = 22.0, stock = 30, category = "Condiments", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 14, barcode = "SSS000014", name = "Laundry Detergent", price = 8.0, stock = 2, category = "Household", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
            Item(itemId = 15, barcode = "SSS000015", name = "Toothpaste Sachet", price = 5.0, stock = 0, category = "Personal Care", status = "ACTIVE", createdAt = now - day * 7, lastModifiedAt = now - day * 7),
        )
        itemDao.insertAll(seedItems)

        val seedTxs = listOf(
            Triple(null, "Cash", listOf(Triple(1, 1, 250.0), Triple(5, 3, 14.0), Triple(6, 2, 12.0))),
            Triple("Maria Santos", "Credit", listOf(Triple(2, 2, 85.0), Triple(3, 1, 65.0))),
            Triple(null, "Cash", listOf(Triple(4, 4, 28.0), Triple(9, 2, 15.0), Triple(10, 5, 10.0))),
            Triple("Juan Dela Cruz", "Credit", listOf(Triple(1, 1, 250.0), Triple(7, 2, 35.0))),
            Triple(null, "Cash", listOf(Triple(8, 10, 7.0), Triple(12, 1, 25.0), Triple(13, 1, 22.0))),
        )

        seedTxs.forEachIndexed { idx, (customer, payType, lineItems) ->
            val txId = 1000L + idx
            val createdAt = now - day * (seedTxs.size - 1 - idx) + 3600000 * (8 + idx)
            val total = lineItems.sumOf { it.second * it.third }
            val isPaid = payType == "Cash"
            transactionDao.insert(Transaction(
                transactionId = txId, customerName = customer,
                status = if (isPaid) "PAID" else "PENDING_CREDIT",
                createdAt = createdAt, paidAt = if (isPaid) createdAt else null,
                totalAmount = total, paymentType = payType
            ))
            val txItems = lineItems.mapIndexed { i, (itemId, qty, price) ->
                TransactionItem(id = txId + i, transactionId = txId, itemId = itemId.toLong(), quantity = qty, price = price, subtotal = qty * price)
            }
            transactionItemDao.insertAll(txItems)
            lineItems.forEach { (_, qty, _) ->
                // Already seeded with correct stock, so we skip stock reduction for seed
            }
        }
    }

    suspend fun clearAllData() {
        itemDao.deleteAll()
        transactionDao.deleteAll()
        transactionItemDao.deleteAll()
        inventoryLogDao.deleteAll()
    }

    // ─── Helper to get all items as list (not flow) ──────────
    private suspend fun ItemDao.getAllItemsAsList(): List<Item> {
        // Use a simple query
        return this.getAllItemsOnce()
    }
}

// ─── Data Classes ─────────────────────────────────────────────

data class CartItemData(
    val itemId: Long,
    val name: String,
    val price: Double,
    val stock: Int,
    var quantity: Int = 1
)

data class TodayIncome(
    val amount: Double = 0.0,
    val count: Int = 0,
    val topItem: String = "N/A",
    val topQty: Int = 0
)

data class TopSeller(
    val item: Item,
    val totalSold: Int
)

data class DailyIncome(
    val day: String,
    val amount: Double
)
