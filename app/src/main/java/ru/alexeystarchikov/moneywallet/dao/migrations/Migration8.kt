package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migration8 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(7, 8) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            database.execSQL("UPDATE `Budget` SET BalanceLastUpdate=datetime(BalanceLastUpdate) WHERE BalanceLastUpdate IS NOT NULL")
            database.execSQL("UPDATE `CurrencyRate` SET Date=datetime(Date)")
            database.execSQL("UPDATE `HistoryScheduledTransaction` SET Date=datetime(Date), NextPayDate=datetime(NextPayDate), ProcessingDate=datetime(ProcessingDate)")
            database.execSQL("UPDATE `ScheduledTransaction` SET Date=datetime(Date), NextPayDate=datetime(NextPayDate)")
            database.execSQL("UPDATE `Transaction` SET Date=datetime(Date)")
            database.execSQL("UPDATE `Version` SET Date=datetime(Date)")
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(2, 25, 8)
        }
    }
}
