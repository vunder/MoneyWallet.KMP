package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Added FTS5 virtual tables for full-text search on Account, Receiver, Tag, Category, Project.
 * Uses the unicode61 tokenizer for case-insensitive Cyrillic search.
 */
object Migration30 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(29, 30) {
        override fun doMigrate(connection: SQLiteConnection) {
            createFtsTables(connection)
            populateFtsTables(connection)
            Triggers.createFtsTriggers(connection)
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 18, 30)
        }
    }

    private fun createFtsTables(connection: SQLiteConnection) {
        val tokenizer = "tokenize='unicode61 remove_diacritics 2'"
        connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS AccountFts USING fts5(id, Name, $tokenizer)")
        connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS ReceiverFts USING fts5(id, Name, $tokenizer)")
        connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS TagFts USING fts5(id, Name, $tokenizer)")
        connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS CategoryFts USING fts5(id, FullName, $tokenizer)")
        connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS ProjectFts USING fts5(id, FullName, $tokenizer)")
    }

    private fun populateFtsTables(connection: SQLiteConnection) {
        connection.execSQL("INSERT INTO AccountFts(id, Name) SELECT AccountID, Name FROM Account")
        connection.execSQL("INSERT INTO ReceiverFts(id, Name) SELECT ReceiverID, Name FROM Receiver")
        connection.execSQL("INSERT INTO TagFts(id, Name) SELECT Id, Name FROM Tags")
        connection.execSQL("INSERT INTO CategoryFts(id, FullName) SELECT CategoryID, COALESCE(FullName, Name) FROM Category")
        connection.execSQL("INSERT INTO ProjectFts(id, FullName) SELECT ProjectID, COALESCE(FullName, Name) FROM Project")
    }
}
