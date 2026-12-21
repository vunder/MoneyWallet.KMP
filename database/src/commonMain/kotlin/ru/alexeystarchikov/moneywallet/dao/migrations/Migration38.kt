package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Tiered interest rate: converts legacy fixed `InterestRate` in `Account.AdditionalInfo` into a single
 * `InterestTiers` tier from 0. The legacy key is kept for older synced clients (ADR 0003).
 */
object Migration38 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(37, 38) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE Receiver ADD COLUMN `FullName` TEXT")
            connection.execSQL("ALTER TABLE Receiver ADD COLUMN `ParentReceiverReceiverID` BLOB")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 24, 38)
        }
    }
}
