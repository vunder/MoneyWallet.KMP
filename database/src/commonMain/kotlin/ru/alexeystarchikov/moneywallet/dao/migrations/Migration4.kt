package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object Migration4 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(3, 4) {
        override fun doMigrate(connection: SQLiteConnection) {
            var hasAndroidVersion = false
            connection.prepare("pragma table_info('Version')").use { cursor ->
                val columnIndex = cursor.getColumnNames().indexOf("name")
                while (cursor.step()) {
                    hasAndroidVersion = hasAndroidVersion || cursor.getText(columnIndex) == "AndroidVersion"
                }
            }
            if (!hasAndroidVersion)
                connection.execSQL("ALTER TABLE Version ADD COLUMN `AndroidVersion` INTEGER NOT NULL DEFAULT(0)")
            connection.execSQL("DROP TRIGGER IF EXISTS `delete_transaction`")
            connection.recreateTable(
                "TransactionLocation",
                "CREATE TABLE IF NOT EXISTS `TransactionLocation` (`TransactionLocationID` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `ParentTransactionTransactionID` INTEGER NOT NULL, `Latitude` REAL NOT NULL, `Longitude` REAL NOT NULL, `Altitude` REAL, `Accuracy` REAL NOT NULL, `AltitudeAccuracy` REAL, `Source` INTEGER DEFAULT 0)"
            )
            connection.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_transaction BEFORE DELETE ON `Transaction` FOR EACH ROW " +
                        "BEGIN " +
                        "  DELETE FROM Split WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                        "  DELETE FROM TransactionImage WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                        "  DELETE FROM TransactionLocation WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                        "  DELETE FROM TagTransaction WHERE TransactionId=Old.TransactionID;" +
                        "END;"
            )
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(2, 21, 4)
        }
    }
}
