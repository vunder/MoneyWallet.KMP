package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Update trigger on ScheduledTransaction delete: wrong column name on tags for schedules
 */
object Migration24 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(23, 24) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            // Triggers
            database.execSQL("CREATE INDEX IF NOT EXISTS `TransactionDateIndex` ON `Transaction` (`Date`)")
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(3, 12, 24)
        }
    }
}