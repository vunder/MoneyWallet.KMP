package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Added `Order` to `AccountGroupPair` to support accounts ordering in group of accounts
 */
object Migration17 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(16, 17) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE `AccountGroupPair` ADD COLUMN `Order` INTEGER NOT NULL DEFAULT 0")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 5, 17)
        }
    }
}
