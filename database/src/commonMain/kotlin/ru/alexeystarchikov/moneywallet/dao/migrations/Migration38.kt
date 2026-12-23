package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Resets saved budget balances: yearly budgets crossing New Year could have a balance calculated for a wrong
 * period (#182). Balances are recalculated when budgets are shown or a transaction changes.
 */
object Migration38 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(37, 38) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL("UPDATE Budget SET Balance=NULL, BalanceLastUpdate=NULL")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 24, 38)
        }
    }
}
