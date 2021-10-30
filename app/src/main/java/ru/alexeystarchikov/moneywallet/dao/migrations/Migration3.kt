package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migration3 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(2, 3) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `Tags` (`Id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `Name` TEXT NOT NULL)")
            database.execSQL("CREATE TABLE IF NOT EXISTS `TagTransaction` (`Id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `TagId` INTEGER NOT NULL, `TransactionId` INTEGER NOT NULL)")
            //Triggers
            database.execSQL("DROP TRIGGER IF EXISTS `delete_transaction`")
            database.execSQL("CREATE TRIGGER IF NOT EXISTS delete_transaction BEFORE DELETE ON `Transaction` FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM Split WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                    "  DELETE FROM TransactionImage WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                    "  DELETE FROM TransactionLocation WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                    "  DELETE FROM TagTransaction WHERE TransactionId=Old.TransactionID;" +
                    "END;")
            database.execSQL("CREATE TRIGGER IF NOT EXISTS delete_tag BEFORE DELETE ON Tags FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM TagTransaction WHERE TagId=Old.Id;" +
                    "END;")
            //Indices
            database.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionTagIndex` ON `TagTransaction` (TagId)")
            database.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionTransactionIndex` ON `TagTransaction` (TransactionId)")
        }
    }
}
