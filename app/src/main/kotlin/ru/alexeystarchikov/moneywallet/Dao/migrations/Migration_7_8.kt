package ru.alexeystarchikov.moneywallet.Dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migration_7_8 {
    @JvmStatic
    val MIGRATION: Migration = object : Migration(6, 7) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("UPDATE `Budget` SET BalanceLastUpdate=strftime('%Y-%m-%d %H:%M:%S', BalanceLastUpdate) WHERE BalanceLastUpdate IS NOT NULL");
            database.execSQL("UPDATE `CurrencyRate` SET Date=strftime('%Y-%m-%d %H:%M:%S', Date)");
            database.execSQL("UPDATE `HistoryScheduledTransaction` SET Date=strftime('%Y-%m-%d %H:%M:%S', Date), NextPayDate=strftime('%Y-%m-%d %H:%M:%S', NextPayDate), ProcessingDate=strftime('%Y-%m-%d %H:%M:%S', ProcessingDate)");
            database.execSQL("UPDATE `ScheduledTransaction` SET Date=strftime('%Y-%m-%d %H:%M:%S', Date), NextPayDate=strftime('%Y-%m-%d %H:%M:%S', NextPayDate)");
            database.execSQL("UPDATE `Transaction` SET Date=strftime('%Y-%m-%d %H:%M:%S', Date)");
            database.execSQL("UPDATE `Version` SET Date=strftime('%Y-%m-%d %H:%M:%S', Date)");


            database.updateDb(2, 25, 8)
        }
    }
}