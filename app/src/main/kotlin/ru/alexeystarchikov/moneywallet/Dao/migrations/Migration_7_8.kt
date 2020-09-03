package ru.alexeystarchikov.moneywallet.Dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migration_7_8 {
    @JvmStatic
    val MIGRATION: Migration = object : Migration(6, 7) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("UPDATE `Budget` SET BalanceLastUpdate=datetime(BalanceLastUpdate) WHERE BalanceLastUpdate IS NOT NULL");
            database.execSQL("UPDATE `CurrencyRate` SET Date=datetime(Date)");
            database.execSQL("UPDATE `HistoryScheduledTransaction` SET Date=datetime(Date), NextPayDate=datetime(NextPayDate), ProcessingDate=datetime(ProcessingDate)");
            database.execSQL("UPDATE `ScheduledTransaction` SET Date=datetime(Date), NextPayDate=datetime(NextPayDate)");
            database.execSQL("UPDATE `Transaction` SET Date=datetime(Date)");
            database.execSQL("UPDATE `Version` SET Date=datetime(Date)");


            database.updateDb(2, 25, 8)
        }
    }
}