package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Remove TagScheduledTransactionTagIndex and TagScheduledTransactionTransactionIndex on TagTransaction table
 * They must be on TagScheduledTransaction table
 */
object Migration27 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(26, 27) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            database.execSQL("DROP INDEX IF EXISTS `TagScheduledTransactionTagIndex`")
            database.execSQL("DROP INDEX IF EXISTS `TagScheduledTransactionTransactionIndex`")
            database.execSQL("CREATE INDEX IF NOT EXISTS `TagScheduledTransactionTagIndex` ON `TagScheduledTransaction` (`TagId`)")
            database.execSQL("CREATE INDEX IF NOT EXISTS `TagScheduledTransactionTransactionIndex` ON `TagScheduledTransaction` (`TransactionId`)")
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(3, 15, 27)
        }
    }
}