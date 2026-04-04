package com.smartsarisari.pos.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE items ADD COLUMN status TEXT NOT NULL DEFAULT 'ACTIVE'")
        database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_items_barcode ON items(barcode)")
        database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_items_name ON items(name)")
        database.execSQL("CREATE INDEX IF NOT EXISTS index_items_status ON items(status)")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE items ADD COLUMN last_modified_at INTEGER NOT NULL DEFAULT 0")
        database.execSQL("UPDATE items SET last_modified_at = created_at WHERE last_modified_at = 0")

        database.execSQL("PRAGMA foreign_keys=OFF")
        database.execSQL(
            """
            CREATE TABLE IF NOT EXISTS transactions_new (
                transaction_id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                customer_name TEXT,
                status TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                paid_at INTEGER,
                total_amount REAL NOT NULL,
                payment_type TEXT NOT NULL
            )
            """.trimIndent()
        )
        database.execSQL(
            """
            INSERT INTO transactions_new (
                transaction_id,
                customer_name,
                status,
                created_at,
                paid_at,
                total_amount,
                payment_type
            )
            SELECT
                transaction_id,
                NULL,
                'PAID',
                date,
                date,
                total_amount,
                payment_type
            FROM transactions
            """.trimIndent()
        )
        database.execSQL("DROP TABLE transactions")
        database.execSQL("ALTER TABLE transactions_new RENAME TO transactions")
        database.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_status ON transactions(status)")
        database.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_customer_name ON transactions(customer_name)")
        database.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_status_customer_name ON transactions(status, customer_name)")
        database.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_created_at ON transactions(created_at)")
        database.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_paid_at ON transactions(paid_at)")
        database.execSQL("PRAGMA foreign_keys=ON")
    }
}
