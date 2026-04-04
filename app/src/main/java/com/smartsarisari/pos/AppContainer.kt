package com.smartsarisari.pos

import android.content.Context
import com.smartsarisari.pos.database.AppDatabase
import com.smartsarisari.pos.repository.PosRepository

object AppContainer {
    @Volatile
    private var repository: PosRepository? = null

    fun repository(context: Context): PosRepository = repository ?: synchronized(this) {
        repository ?: PosRepository(AppDatabase.getInstance(context).posDao()).also { repository = it }
    }
}