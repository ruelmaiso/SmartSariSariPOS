package com.smartsarisari.pos.database

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update

@Dao
interface PosDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertItem(item: ItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosItem(item: PosItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventoryLog(log: InventoryLogEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransactionItems(items: List<TransactionItemEntity>)

    @Query("SELECT * FROM items WHERE status = 'ACTIVE' ORDER BY name")
    fun observeActiveItems(): LiveData<List<ItemEntity>>

    @Query("SELECT * FROM items ORDER BY name")
    suspend fun getItems(): List<ItemEntity>

    @Query("SELECT * FROM items WHERE status = 'ACTIVE' ORDER BY name")
    suspend fun getActiveItems(): List<ItemEntity>

    @Query("SELECT * FROM items WHERE item_id = :itemId")
    suspend fun getItem(itemId: Int): ItemEntity?

    @Query("SELECT * FROM items WHERE barcode = :barcode LIMIT 1")
    suspend fun findItemByBarcode(barcode: String): ItemEntity?

    @Query("SELECT * FROM items WHERE barcode = :barcode LIMIT 1")
    suspend fun getItemByBarcode(barcode: String): ItemEntity?

    @Query("SELECT * FROM items WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findItemByName(name: String): ItemEntity?

    @Query("SELECT * FROM items WHERE status = 'ACTIVE' AND stock > 0 AND barcode = :barcode LIMIT 1")
    suspend fun findActiveItemByBarcode(barcode: String): ItemEntity?

    @Query("SELECT * FROM pos_items WHERE barcode = :barcode AND status = 'ACTIVE' LIMIT 1")
    suspend fun findPosItemByBarcode(barcode: String): PosItemEntity?

    @Query(
        """
        SELECT items.* FROM items 
        INNER JOIN pos_items ON items.item_id = pos_items.item_id
        WHERE items.status = 'ACTIVE' AND items.stock > 0 AND pos_items.status = 'ACTIVE'
        AND items.name LIKE '%' || :query || '%'
        ORDER BY items.name
        LIMIT :limit
        """
    )
    suspend fun searchActiveItemsByName(query: String, limit: Int = 20): List<ItemEntity>

    @Query("SELECT * FROM items WHERE status = 'ACTIVE' AND (name LIKE '%' || :query || '%' OR barcode LIKE '%' || :query || '%') ORDER BY name")
    suspend fun searchActiveItemsByNameOrBarcode(query: String): List<ItemEntity>

    @Update
    suspend fun updateItem(item: ItemEntity)

    @Query("UPDATE items SET status = :status, last_modified_at = :modifiedAt WHERE item_id = :itemId")
    suspend fun updateItemStatus(itemId: Int, status: String, modifiedAt: Long)

    @Query("UPDATE pos_items SET status = :status WHERE item_id = :itemId")
    suspend fun updatePosItemStatus(itemId: Int, status: String)

    @Query("SELECT COALESCE(MAX(CAST(SUBSTR(barcode, 4) AS INTEGER)), 0) FROM items WHERE barcode LIKE 'SSS%'")
    suspend fun maxGeneratedBarcode(): Int

    @Query("UPDATE items SET name = :name, price = :price, stock = :stock, category = :category, last_modified_at = :modifiedAt WHERE item_id = :itemId")
    suspend fun updateItemFields(itemId: Int, name: String, price: Double, stock: Int, category: String, modifiedAt: Long)

    @Query("UPDATE items SET stock = stock + :quantity, last_modified_at = :modifiedAt WHERE barcode = :barcode")
    suspend fun incrementStock(barcode: String, quantity: Int, modifiedAt: Long): Int

    @Query("UPDATE items SET status = 'ACTIVE', last_modified_at = :modifiedAt WHERE barcode = :barcode")
    suspend fun reactivateItemByBarcode(barcode: String, modifiedAt: Long): Int

    @Query("UPDATE pos_items SET status = 'ACTIVE' WHERE barcode = :barcode")
    suspend fun reactivatePosItemByBarcode(barcode: String): Int

    @Query("SELECT COUNT(*) FROM items")
    suspend fun itemCount(): Int

    @Query(
        """
        SELECT * FROM transactions
        WHERE status = 'PAID'
        ORDER BY paid_at DESC, transaction_id DESC
        """
    )
    fun observePaidTransactions(): LiveData<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE status = 'PENDING_CREDIT'
        ORDER BY created_at DESC, transaction_id DESC
        """
    )
    fun observeCredits(): LiveData<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE status = 'PAID'
        AND COALESCE(customer_name, '') LIKE '%' || :name || '%'
        ORDER BY paid_at DESC, transaction_id DESC
        """
    )
    fun searchPaidTransactionsByCustomer(name: String): LiveData<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE status = 'PENDING_CREDIT'
        AND COALESCE(customer_name, '') LIKE '%' || :name || '%'
        ORDER BY created_at DESC, transaction_id DESC
        """
    )
    fun searchCreditsByCustomer(name: String): LiveData<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY created_at DESC, transaction_id DESC")
    suspend fun getTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE transaction_id = :transactionId LIMIT 1")
    suspend fun getTransaction(transactionId: Int): TransactionEntity?

    @Query("SELECT * FROM transaction_items WHERE transaction_id = :transactionId")
    suspend fun getTransactionItems(transactionId: Int): List<TransactionItemEntity>

    @Query("UPDATE items SET stock = stock - :quantity, last_modified_at = :modifiedAt WHERE item_id = :itemId AND stock >= :quantity")
    suspend fun deductStock(itemId: Int, quantity: Int, modifiedAt: Long): Int

    @Query(
        """
        UPDATE transactions
        SET status = 'PAID', paid_at = :paidAt
        WHERE transaction_id = :transactionId
        AND status = 'PENDING_CREDIT'
        """
    )
    suspend fun updateTransactionPaidState(transactionId: Int, paidAt: Long): Int

    @Query(
        """
        SELECT COALESCE(SUM(total_amount), 0) FROM transactions
        WHERE status = 'PAID'
        AND (
            CASE
                WHEN payment_type = 'Credit' THEN paid_at
                ELSE created_at
            END
        ) BETWEEN :startAt AND :endAt
        """
    )
    suspend fun getIncomeForRange(startAt: Long, endAt: Long): Double

    @Query(
        """
        SELECT
            items.item_id AS item_id,
            items.name AS item_name,
            COALESCE(SUM(transaction_items.quantity), 0) AS total_quantity,
            COALESCE(SUM(transaction_items.subtotal), 0) AS total_revenue
        FROM transaction_items
        INNER JOIN transactions ON transactions.transaction_id = transaction_items.transaction_id
        INNER JOIN items ON items.item_id = transaction_items.item_id
        WHERE transactions.status = 'PAID'
        GROUP BY items.item_id, items.name
        ORDER BY total_quantity DESC, total_revenue DESC, items.name ASC
        LIMIT :limit
        """
    )
    suspend fun getBestSellingItemsLimited(limit: Int): List<BestSellingItemSummary>

    @Query("SELECT * FROM items WHERE status = 'ACTIVE' AND stock BETWEEN 1 AND :threshold ORDER BY stock ASC, name ASC")
    suspend fun getLowStockItems(threshold: Int): List<ItemEntity>

    @Query("SELECT * FROM items WHERE status = 'ACTIVE' AND stock = 0 ORDER BY name")
    suspend fun getOutOfStockItems(): List<ItemEntity>

    @Transaction
    suspend fun insertItemIntoMasterAndPos(item: ItemEntity): Int {
        val id = insertItem(item).toInt()
        insertPosItem(PosItemEntity(itemId = id, barcode = item.barcode, status = item.status))
        insertInventoryLog(InventoryLogEntity(itemId = id, changeType = "ADD", quantity = item.stock))
        return id
    }

    @Transaction
    suspend fun softDeleteItem(itemId: Int) {
        updateItemStatus(itemId, "INACTIVE", System.currentTimeMillis())
        updatePosItemStatus(itemId, "INACTIVE")
    }

    @Transaction
    suspend fun stockInByBarcode(barcode: String, quantity: Int): ItemEntity {
        require(quantity > 0) { "Quantity must be greater than 0." }
        val item = getItemByBarcode(barcode) ?: throw IllegalStateException("Item not found.")
        if (item.status != "ACTIVE") throw IllegalStateException("Item is inactive.")
        val modifiedAt = System.currentTimeMillis()

        check(incrementStock(barcode, quantity, modifiedAt) > 0) { "Failed to update stock." }
        insertInventoryLog(
            InventoryLogEntity(
                itemId = item.itemId,
                changeType = "STOCK_IN",
                quantity = quantity
            )
        )

        return getItemByBarcode(barcode) ?: item.copy(stock = item.stock + quantity)
    }

    @Transaction
    suspend fun reactivateAndStockInByBarcode(barcode: String, quantity: Int): ItemEntity {
        require(quantity > 0) { "Quantity must be greater than 0." }
        val item = getItemByBarcode(barcode) ?: throw IllegalStateException("Item not found.")
        val modifiedAt = System.currentTimeMillis()

        reactivateItemByBarcode(barcode, modifiedAt)
        reactivatePosItemByBarcode(barcode)
        check(incrementStock(barcode, quantity, modifiedAt) > 0) { "Failed to update stock." }
        insertInventoryLog(
            InventoryLogEntity(
                itemId = item.itemId,
                changeType = "STOCK_IN",
                quantity = quantity
            )
        )

        return getItemByBarcode(barcode)?.copy(status = "ACTIVE") ?: item.copy(
            stock = item.stock + quantity,
            status = "ACTIVE"
        )
    }

    @Transaction
    suspend fun createPaidTransaction(
        customerName: String?,
        paymentType: String,
        createdAt: Long,
        totalAmount: Double,
        items: List<CheckoutLine>
    ): Int {
        require(items.isNotEmpty()) { "Cart is empty." }
        val transactionId = insertTransaction(
            TransactionEntity(
                customerName = customerName,
                status = TransactionStatus.PAID,
                createdAt = createdAt,
                paidAt = createdAt,
                totalAmount = totalAmount,
                paymentType = paymentType
            )
        ).toInt()
        insertTransactionItems(
            items.map { line ->
                TransactionItemEntity(
                    transactionId = transactionId,
                    itemId = line.itemId,
                    quantity = line.quantity,
                    price = line.price,
                    subtotal = line.subtotal
                )
            }
        )
        items.forEach { line ->
            check(deductStock(line.itemId, line.quantity, createdAt) > 0) {
                "Insufficient stock for item ${line.itemId}."
            }
        }
        return transactionId
    }

    @Transaction
    suspend fun createCreditTransaction(
        customerName: String?,
        createdAt: Long,
        totalAmount: Double,
        items: List<CheckoutLine>
    ): Int {
        require(items.isNotEmpty()) { "Cart is empty." }
        val transactionId = insertTransaction(
            TransactionEntity(
                customerName = customerName,
                status = TransactionStatus.PENDING_CREDIT,
                createdAt = createdAt,
                paidAt = null,
                totalAmount = totalAmount,
                paymentType = PaymentType.CREDIT
            )
        ).toInt()
        insertTransactionItems(
            items.map { line ->
                TransactionItemEntity(
                    transactionId = transactionId,
                    itemId = line.itemId,
                    quantity = line.quantity,
                    price = line.price,
                    subtotal = line.subtotal
                )
            }
        )
        items.forEach { line ->
            check(deductStock(line.itemId, line.quantity, createdAt) > 0) {
                "Insufficient stock for item ${line.itemId}."
            }
        }
        return transactionId
    }

    @Transaction
    suspend fun markTransactionAsPaid(transactionId: Int): Boolean =
        updateTransactionPaidState(transactionId, System.currentTimeMillis()) > 0

    suspend fun getDailyIncome(): Double {
        val window = AnalyticsTimeRanges.day()
        return getIncomeForRange(window.startAt, window.endAt)
    }

    suspend fun getWeeklyIncome(): Double {
        val window = AnalyticsTimeRanges.week()
        return getIncomeForRange(window.startAt, window.endAt)
    }

    suspend fun getMonthlyIncome(): Double {
        val window = AnalyticsTimeRanges.month()
        return getIncomeForRange(window.startAt, window.endAt)
    }

    suspend fun getYearlyIncome(): Double {
        val window = AnalyticsTimeRanges.year()
        return getIncomeForRange(window.startAt, window.endAt)
    }

    suspend fun getBestSellingItems(): List<BestSellingItemSummary> = getBestSellingItemsLimited(limit = 5)
}
