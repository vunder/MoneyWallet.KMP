package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Add index over TransactionLocation.ParentTransactionTransactionID to speedup transactions queries
 */
object Migration19 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(18, 19) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL("CREATE INDEX IF NOT EXISTS `TransactionLocationParentIdIndex` ON `TransactionLocation` (`ParentTransactionTransactionID`)")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 7, 19)
        }
    }
}
