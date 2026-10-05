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
            // Create FTS triggers
            // Account
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS account_fts_insert AFTER INSERT ON Account BEGIN INSERT INTO AccountFts(id, Name) VALUES(new.AccountID, new.Name); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS account_fts_update AFTER UPDATE ON Account BEGIN DELETE FROM AccountFts WHERE id = old.AccountID; INSERT INTO AccountFts(id, Name) VALUES(new.AccountID, new.Name); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS account_fts_delete AFTER DELETE ON Account BEGIN DELETE FROM AccountFts WHERE id = old.AccountID; END")
            // Receiver
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_fts_insert AFTER INSERT ON Receiver BEGIN INSERT INTO ReceiverFts(id, Name) VALUES(new.ReceiverID, new.Name); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_fts_update AFTER UPDATE ON Receiver BEGIN DELETE FROM ReceiverFts WHERE id = old.ReceiverID; INSERT INTO ReceiverFts(id, Name) VALUES(new.ReceiverID, new.Name); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_fts_delete AFTER DELETE ON Receiver BEGIN DELETE FROM ReceiverFts WHERE id = old.ReceiverID; END")
            // Tag
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_fts_insert AFTER INSERT ON Tags BEGIN INSERT INTO TagFts(id, Name) VALUES(new.Id, new.Name); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_fts_update AFTER UPDATE ON Tags BEGIN DELETE FROM TagFts WHERE id = old.Id; INSERT INTO TagFts(id, Name) VALUES(new.Id, new.Name); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_fts_delete AFTER DELETE ON Tags BEGIN DELETE FROM TagFts WHERE id = old.Id; END")
            // Category
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS category_fts_insert AFTER INSERT ON Category BEGIN INSERT INTO CategoryFts(id, FullName) VALUES(new.CategoryID, COALESCE(new.FullName, new.Name)); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS category_fts_update AFTER UPDATE ON Category BEGIN DELETE FROM CategoryFts WHERE id = old.CategoryID; INSERT INTO CategoryFts(id, FullName) VALUES(new.CategoryID, COALESCE(new.FullName, new.Name)); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS category_fts_delete AFTER DELETE ON Category BEGIN DELETE FROM CategoryFts WHERE id = old.CategoryID; END")
            // Project
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS project_fts_insert AFTER INSERT ON Project BEGIN INSERT INTO ProjectFts(id, FullName) VALUES(new.ProjectID, COALESCE(new.FullName, new.Name)); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS project_fts_update AFTER UPDATE ON Project BEGIN DELETE FROM ProjectFts WHERE id = old.ProjectID; INSERT INTO ProjectFts(id, FullName) VALUES(new.ProjectID, COALESCE(new.FullName, new.Name)); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS project_fts_delete AFTER DELETE ON Project BEGIN DELETE FROM ProjectFts WHERE id = old.ProjectID; END")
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
