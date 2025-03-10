package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Remove TagScheduledTransactionTagIndex and TagScheduledTransactionTransactionIndex on TagTransaction table
 * They must be on TagScheduledTransaction table
 */
object Migration27 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(26, 27) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL("DROP INDEX IF EXISTS `TagScheduledTransactionTagIndex`")
            connection.execSQL("DROP INDEX IF EXISTS `TagScheduledTransactionTransactionIndex`")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `TagScheduledTransactionTagIndex` ON `TagScheduledTransaction` (`TagId`)")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `TagScheduledTransactionTransactionIndex` ON `TagScheduledTransaction` (`TransactionId`)")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 15, 27)
        }
    }
}