package com.smartsarisari.pos.data.dao

import androidx.room.*
import com.smartsarisari.pos.data.entity.Item
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    @Query("SELECT * FROM items ORDER BY name ASC")
    fun getAllItems(): Flow<List<Item>>

    @Query("SELECT * FROM items WHERE status = 'ACTIVE' ORDER BY name ASC")
    fun getActiveItems(): Flow<List<Item>>

    @Query("SELECT * FROM items WHERE itemId = :itemId")
    suspend fun getItemById(itemId: Long): Item?

    @Query("SELECT * FROM items WHERE barcode = :barcode")
    suspend fun getItemByBarcode(barcode: String): Item?

    @Query("SELECT * FROM items WHERE status = 'ACTIVE' AND (name LIKE '%' || :query || '%' OR barcode LIKE '%' || :query || '%') ORDER BY name ASC")
    suspend fun searchItems(query: String): List<Item>

    @Query("SELECT * FROM items WHERE status = 'ACTIVE' AND stock <= 5 AND stock > 0")
    suspend fun getLowStockItems(): List<Item>

    @Query("SELECT * FROM items WHERE status = 'ACTIVE' AND stock = 0")
    suspend fun getOutOfStockItems(): List<Item>

    @Query("SELECT COUNT(*) FROM items WHERE status = 'ACTIVE'")
    suspend fun getActiveItemCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: Item): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<Item>)

    @Update
    suspend fun update(item: Item)

    @Query("UPDATE items SET status = 'INACTIVE', lastModifiedAt = :now WHERE itemId = :itemId")
    suspend fun deactivateItem(itemId: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE items SET stock = stock + :quantity, lastModifiedAt = :now WHERE itemId = :itemId")
    suspend fun addStock(itemId: Long, quantity: Int, now: Long = System.currentTimeMillis())

    @Query("UPDATE items SET stock = MAX(0, stock - :quantity), lastModifiedAt = :now WHERE itemId = :itemId")
    suspend fun reduceStock(itemId: Long, quantity: Int, now: Long = System.currentTimeMillis())

    @Query("SELECT * FROM items ORDER BY name ASC")
    suspend fun getAllItemsOnce(): List<Item>

    @Query("DELETE FROM items")
    suspend fun deleteAll()
}
