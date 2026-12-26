package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object Fts {
    /**
     * Create and populate FTS5 virtual tables
     */
    fun initialize(connection: SQLiteConnection) {
        createFtsTables(connection)
        populateFtsTables(connection)
        createTransactionFtsTable(connection)
        populateTransactionFtsTable(connection)
    }

    private const val tokenizer = "tokenize='unicode61 remove_diacritics 2'"

    private fun createFtsTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS AccountFts USING fts5(id, Name, $tokenizer)")
        connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS ReceiverFts USING fts5(id, FullName, $tokenizer)")
        connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS TagFts USING fts5(id, Name, $tokenizer)")
        connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS CategoryFts USING fts5(id, FullName, $tokenizer)")
        connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS ProjectFts USING fts5(id, FullName, $tokenizer)")
    }

    private fun populateFtsTables(connection: SQLiteConnection) {
        connection.execSQL("DELETE FROM AccountFts")
        connection.execSQL("DELETE FROM ReceiverFts")
        connection.execSQL("DELETE FROM TagFts")
        connection.execSQL("DELETE FROM CategoryFts")
        connection.execSQL("DELETE FROM ProjectFts")

        connection.execSQL("INSERT INTO AccountFts(id, Name) SELECT AccountID, Name FROM Account")
        connection.execSQL("INSERT INTO ReceiverFts(id, FullName) SELECT ReceiverID, COALESCE(FullName, Name) FROM Receiver")
        connection.execSQL("INSERT INTO TagFts(id, Name) SELECT Id, Name FROM Tags")
        connection.execSQL("INSERT INTO CategoryFts(id, FullName) SELECT CategoryID, COALESCE(FullName, Name) FROM Category")
        connection.execSQL("INSERT INTO ProjectFts(id, FullName) SELECT ProjectID, COALESCE(FullName, Name) FROM Project")
    }

    private fun createTransactionFtsTable(connection: SQLiteConnection) {
        connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS TransactionFts USING fts5(id, text, $tokenizer)")
    }

    private fun populateTransactionFtsTable(connection: SQLiteConnection) {
        connection.execSQL("DELETE FROM TransactionFts")
        connection.execSQL(
            """
            INSERT INTO TransactionFts(id, text)
            SELECT t.TransactionID,
              COALESCE(t.Memo,'') || ' ' || COALESCE(t.Contact,'') || ' ' || COALESCE(t.Number,'') ||
              ' ' || COALESCE(r.FullName, r.Name, '') ||
              ' ' || COALESCE(c.FullName,'') ||
              ' ' || COALESCE(p.FullName,'') ||
              ' ' || COALESCE(a.Name,'') ||
              ' ' || COALESCE(oa.Name,'') ||
              ' ' || COALESCE((SELECT group_concat(tg.Name,' ') FROM Tags tg JOIN TagTransaction tt ON tt.TagId=tg.Id WHERE tt.TransactionId=t.TransactionID),'') ||
              ' ' || COALESCE((
                SELECT group_concat(
                    COALESCE(s.Memo,'') || ' ' || COALESCE(sc.FullName,'') || ' ' || COALESCE(sp.FullName,''),
                    ' '
                )
                FROM Split s
                LEFT JOIN Category sc ON sc.CategoryID=s.CategoryCategoryID
                LEFT JOIN Project sp ON sp.ProjectID=s.ProjectProjectID
                WHERE s.ParentTransactionTransactionID=t.TransactionID
              ),'')
            FROM `Transaction` t
            LEFT JOIN Receiver r ON r.ReceiverID=t.ReceiverReceiverID
            LEFT JOIN Category c ON c.CategoryID=t.CategoryCategoryID
            LEFT JOIN Project p ON p.ProjectID=t.ProjectProjectID
            LEFT JOIN Account a ON a.AccountID=t.AccountAccountID
            LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID
            LEFT JOIN Account oa ON oa.AccountID=ot.AccountAccountID
            """.trimIndent()
        )
    }
}
