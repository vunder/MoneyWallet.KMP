package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object Migration8 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(7, 8) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL("UPDATE `Budget` SET BalanceLastUpdate=datetime(BalanceLastUpdate) WHERE BalanceLastUpdate IS NOT NULL")
            connection.execSQL("UPDATE `CurrencyRate` SET Date=datetime(Date)")
            connection.execSQL("UPDATE `HistoryScheduledTransaction` SET Date=datetime(Date), NextPayDate=datetime(NextPayDate), ProcessingDate=datetime(ProcessingDate)")
            connection.execSQL("UPDATE `ScheduledTransaction` SET Date=datetime(Date), NextPayDate=datetime(NextPayDate)")
            connection.execSQL("UPDATE `Transaction` SET Date=datetime(Date)")
            connection.execSQL("UPDATE `Version` SET Date=datetime(Date)")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(2, 25, 8)
        }
    }
}
