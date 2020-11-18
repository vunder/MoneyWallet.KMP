package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migration7 {
    @JvmStatic
    val MIGRATION: Migration = object : Migration(6, 7) {
        override fun migrate(database: SupportSQLiteDatabase) {
            listOf(
                    "Account", "AccountGroupPair", "AccountsGroup", "Budget", "BudgetAccount",
                    "BudgetCategory", "BudgetProject", "BudgetReceiver", "Category", "Currency",
                    "CurrencyRate", "HistoryScheduledSplit", "HistoryScheduledTransaction",
                    "Option", "Project", "Receiver", "ScheduledSplit", "ScheduledTransaction",
                    "Split", "Tags", "TagTransaction", "Transaction", "TransactionImage",
                    "TransactionLocation"
            )
                    .filter { tableName -> database.hasNotColumn(tableName, "UserId") }
                    .forEach { tableName -> database.execSQL("ALTER TABLE `${tableName}` ADD COLUMN `UserId` TEXT") }

            database.updateDb(2, 24, 7)
        }
    }
}
