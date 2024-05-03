package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Add index over TransactionLocation.ParentTransactionTransactionID to speedup transactions queries
 */
object Migration19 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(18, 19) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            database.execSQL("CREATE INDEX IF NOT EXISTS `TransactionLocationParentIdIndex` ON `TransactionLocation` (`ParentTransactionTransactionID`)")
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(3, 7, 19)
        }
    }
}
