package com.smartsarisari.pos

import android.app.Application
import com.smartsarisari.pos.data.database.AppDatabase
import com.smartsarisari.pos.data.dao.*
import com.smartsarisari.pos.data.repository.PosRepository
import com.smartsarisari.pos.util.PreferencesManager

class SmartSariSariApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val repository: PosRepository by lazy {
        PosRepository(
            database.itemDao(),
            database.transactionDao(),
            database.transactionItemDao(),
            database.inventoryLogDao()
        )
    }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(this) }
}
