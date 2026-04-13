package com.smartsarisari.pos.data.dao

import androidx.room.*
import com.smartsarisari.pos.data.entity.InventoryLog

@Dao
interface InventoryLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: InventoryLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<InventoryLog>)

    @Query("DELETE FROM inventory_logs")
    suspend fun deleteAll()
}
