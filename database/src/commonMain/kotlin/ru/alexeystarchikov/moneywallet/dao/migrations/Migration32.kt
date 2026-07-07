package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Rebuilds TransactionFts to include Split searchable fields.
 */
object Migration32 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(31, 32) {
        override fun doMigrate(connection: SQLiteConnection) {
            dropTransactionFtsTriggers(connection)
            connection.execSQL("DROP TABLE IF EXISTS TransactionFts")
            Migration31.createTransactionFtsTable(connection)
            Migration31.populateTransactionFtsTable(connection)
            Triggers.createTransactionFtsTriggers(connection)
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 20, 32)
        }
    }

    private fun dropTransactionFtsTriggers(connection: SQLiteConnection) {
        val triggerNames = listOf(
            "transaction_fts_insert",
            "transaction_fts_update",
            "transaction_fts_delete",
            "receiver_name_tx_fts_update",
            "account_name_tx_fts_update",
            "category_name_tx_fts_update",
            "project_name_tx_fts_update",
            "tag_name_tx_fts_update",
            "tag_transaction_tx_fts_insert",
            "tag_transaction_tx_fts_delete",
            "split_tx_fts_insert",
            "split_tx_fts_update",
            "split_tx_fts_delete"
        )
        triggerNames.forEach { triggerName ->
            connection.execSQL("DROP TRIGGER IF EXISTS `$triggerName`")
        }
    }
}
