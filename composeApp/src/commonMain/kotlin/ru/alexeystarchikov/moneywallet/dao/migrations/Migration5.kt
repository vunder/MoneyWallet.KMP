package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object Migration5 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(4, 5) {
        override fun doMigrate(connection: SQLiteConnection) {
            listOf(
                "Account", "AccountGroupPair", "AccountsGroup", "Budget", "BudgetAccount",
                "BudgetCategory", "BudgetProject", "BudgetReceiver", "Category", "Currency",
                "CurrencyRate", "HistoryScheduledSplit", "HistoryScheduledTransaction",
                "Option", "Project", "Receiver", "ScheduledSplit", "ScheduledTransaction",
                "Split", "Tags", "TagTransaction", "Transaction", "TransactionImage",
                "TransactionLocation"
            )
                .filter { tableName -> connection.hasNotColumn(tableName, "SyncId") }
                .forEach { tableName ->
                    connection.execSQL("ALTER TABLE `${tableName}` ADD COLUMN `SyncId` TEXT NOT NULL DEFAULT '00000000-0000-0000-0000-000000000000'")
                    connection.execSQL("UPDATE `${tableName}` SET SyncId=(select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID))")
                }
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(2, 22, 5)
        }
    }
}
