package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object Migration7 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(6, 7) {
        override fun doMigrate(connection: SQLiteConnection) {
            listOf(
                "Account", "AccountGroupPair", "AccountsGroup", "Budget", "BudgetAccount",
                "BudgetCategory", "BudgetProject", "BudgetReceiver", "Category", "Currency",
                "CurrencyRate", "HistoryScheduledSplit", "HistoryScheduledTransaction",
                "Option", "Project", "Receiver", "ScheduledSplit", "ScheduledTransaction",
                "Split", "Tags", "TagTransaction", "Transaction", "TransactionImage",
                "TransactionLocation"
            )
                .filter { tableName -> connection.hasNotColumn(tableName, "UserId") }
                .forEach { tableName -> connection.execSQL("ALTER TABLE `${tableName}` ADD COLUMN `UserId` TEXT") }
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(2, 24, 7)
        }
    }
}
