package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Added `PeriodStart` and `PeriodEnd` to `Budget` and `HistoryBudget` to support one-time budgets
 */
object Migration36 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(35, 36) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE `Budget` ADD COLUMN `PeriodStart` TEXT")
            connection.execSQL("ALTER TABLE `Budget` ADD COLUMN `PeriodEnd` TEXT")
            connection.execSQL("ALTER TABLE `HistoryBudget` ADD COLUMN `PeriodStart` TEXT")
            connection.execSQL("ALTER TABLE `HistoryBudget` ADD COLUMN `PeriodEnd` TEXT")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 22, 36)
        }
    }
}
