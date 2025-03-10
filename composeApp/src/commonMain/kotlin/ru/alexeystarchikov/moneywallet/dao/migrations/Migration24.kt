package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Update trigger on ScheduledTransaction delete: wrong column name on tags for schedules
 */
object Migration24 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(23, 24) {
        override fun doMigrate(connection: SQLiteConnection) {
            // Triggers
            connection.execSQL("CREATE INDEX IF NOT EXISTS `TransactionDateIndex` ON `Transaction` (`Date`)")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 12, 24)
        }
    }
}