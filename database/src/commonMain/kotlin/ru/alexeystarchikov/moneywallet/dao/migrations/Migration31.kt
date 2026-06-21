package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Added FTS5 virtual tables for full-text search on Transaction.
 * Uses the unicode61 tokenizer for case-insensitive Cyrillic search.
 */
object Migration31 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(30, 31) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL(
                "CREATE VIRTUAL TABLE IF NOT EXISTS TransactionFts USING fts5(id, text, tokenize='unicode61 remove_diacritics 2')"
            )
            connection.execSQL(
                """
                INSERT INTO TransactionFts(id, text)
                SELECT t.TransactionID,
                  COALESCE(t.Memo,'') || ' ' || COALESCE(t.Contact,'') || ' ' || COALESCE(t.Number,'') ||
                  ' ' || COALESCE(r.Name,'') ||
                  ' ' || COALESCE(c.FullName,'') ||
                  ' ' || COALESCE(p.FullName,'') ||
                  ' ' || COALESCE(a.Name,'') ||
                  ' ' || COALESCE(oa.Name,'') ||
                  ' ' || COALESCE((SELECT group_concat(tg.Name,' ') FROM Tags tg JOIN TagTransaction tt ON tt.TagId=tg.Id WHERE tt.TransactionId=t.TransactionID),'')
                FROM `Transaction` t
                LEFT JOIN Receiver r ON r.ReceiverID=t.ReceiverReceiverID
                LEFT JOIN Category c ON c.CategoryID=t.CategoryCategoryID
                LEFT JOIN Project p ON p.ProjectID=t.ProjectProjectID
                LEFT JOIN Account a ON a.AccountID=t.AccountAccountID
                LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID
                LEFT JOIN Account oa ON oa.AccountID=ot.AccountAccountID
                """.trimIndent()
            )
            Triggers.createTransactionFtsTriggers(connection)
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 19, 31)
        }
    }
}
