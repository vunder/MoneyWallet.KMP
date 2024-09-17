package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Two new tables: TagScheduledTransaction, HistoryScheduledTransactionTag
 * to support tags in scheduled transaction
= */
object Migration22 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(21, 22) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `TagScheduledTransaction` (`Id` TEXT NOT NULL, `TagId` TEXT NOT NULL, `TransactionId` TEXT NOT NULL, `UserId` TEXT, PRIMARY KEY(`Id`))")
            database.execSQL("CREATE INDEX IF NOT EXISTS `TagScheduledTransactionTagIndex` ON `TagScheduledTransaction` (TagId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS `TagScheduledTransactionTransactionIndex` ON `TagScheduledTransaction` (TransactionId)")
            database.execSQL("CREATE TABLE IF NOT EXISTS `HistoryScheduledTag` (`Id` TEXT NOT NULL, `TransactionId` TEXT NOT NULL, `Tag` TEXT NOT NULL, `UserId` TEXT, PRIMARY KEY(`Id`))")
            database.execSQL("ALTER TABLE `HistoryScheduledTransaction` ADD COLUMN `ExecutedTransactionId` TEXT")
            // Triggers
            database.execSQL("DROP TRIGGER IF EXISTS `delete_scheduledtransaction`")
            database.execSQL("CREATE TRIGGER IF NOT EXISTS delete_scheduledtransaction BEFORE DELETE ON ScheduledTransaction FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM ScheduledSplit WHERE ParentTransactionScheduleID=Old.ScheduleID;" +
                    "  DELETE FROM TagScheduledTransaction WHERE TransactionId=Old.ScheduleID;" +
                    "END;")
            database.execSQL("DROP TRIGGER IF EXISTS `delete_tag`")
            database.execSQL("CREATE TRIGGER IF NOT EXISTS delete_tag BEFORE DELETE ON Tags FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM TagTransaction WHERE TagId=Old.Id;" +
                    "  DELETE FROM BudgetTag WHERE TagId=Old.Id;" +
                    "  DELETE FROM TagScheduledTransaction WHERE TagId=Old.Id;" +
                    "END;")
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(3, 10, 22)
        }
    }
}