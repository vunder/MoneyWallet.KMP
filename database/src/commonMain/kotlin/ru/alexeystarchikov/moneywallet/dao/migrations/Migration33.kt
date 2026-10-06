package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Recreate FTS tables to clean up them
 * During one of the update it could get duplicated data and as a result - doubling results during the search
 */
object Migration33 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(32, 33) {

        override fun doMigrate(connection: SQLiteConnection) {
            val tokenizer = "tokenize='unicode61 remove_diacritics 2'"
            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS AccountFts USING fts5(id, Name, $tokenizer)")
            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS ReceiverFts USING fts5(id, Name, $tokenizer)")
            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS TagFts USING fts5(id, Name, $tokenizer)")
            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS CategoryFts USING fts5(id, FullName, $tokenizer)")
            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS ProjectFts USING fts5(id, FullName, $tokenizer)")

            connection.execSQL("DELETE FROM AccountFts")
            connection.execSQL("DELETE FROM ReceiverFts")
            connection.execSQL("DELETE FROM TagFts")
            connection.execSQL("DELETE FROM CategoryFts")
            connection.execSQL("DELETE FROM ProjectFts")

            connection.execSQL("INSERT INTO AccountFts(id, Name) SELECT AccountID, Name FROM Account")
            connection.execSQL("INSERT INTO ReceiverFts(id, Name) SELECT ReceiverID, Name FROM Receiver")
            connection.execSQL("INSERT INTO TagFts(id, Name) SELECT Id, Name FROM Tags")
            connection.execSQL("INSERT INTO CategoryFts(id, FullName) SELECT CategoryID, COALESCE(FullName, Name) FROM Category")
            connection.execSQL("INSERT INTO ProjectFts(id, FullName) SELECT ProjectID, COALESCE(FullName, Name) FROM Project")

            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS TransactionFts USING fts5(id, text, ${tokenizer})")

            connection.execSQL("DELETE FROM TransactionFts")
            connection.execSQL(
                """
                DROP TABLE IF EXISTS _tag_txt;

                CREATE TEMP TABLE _split_txt AS
                SELECT s.ParentTransactionTransactionID AS tid,
                       group_concat(COALESCE(s.Memo,'') || ' ' || COALESCE(sc.FullName,'') || ' ' || COALESCE(sp.FullName,''), ' ') AS txt
                FROM Split s
                LEFT JOIN Category sc ON sc.CategoryID = s.CategoryCategoryID
                LEFT JOIN Project  sp ON sp.ProjectID  = s.ProjectProjectID
                GROUP BY s.ParentTransactionTransactionID;

                CREATE TEMP TABLE _tag_txt AS
                SELECT tt.TransactionId AS tid, group_concat(tg.Name, ' ') AS txt
                FROM TagTransaction tt JOIN Tags tg ON tg.Id = tt.TagId
                GROUP BY tt.TransactionId;

                CREATE UNIQUE INDEX _split_txt_i ON _split_txt(tid);
                CREATE UNIQUE INDEX _tag_txt_i   ON _tag_txt(tid);

                INSERT INTO TransactionFts(id, text)
                SELECT t.TransactionID,
                  COALESCE(t.Memo,'') || ' ' || COALESCE(t.Contact,'') || ' ' || COALESCE(t.Number,'') ||
                  ' ' || COALESCE(r.Name,'') || ' ' || COALESCE(c.FullName,'') || ' ' || COALESCE(p.FullName,'') ||
                  ' ' || COALESCE(a.Name,'') || ' ' || COALESCE(oa.Name,'') ||
                  ' ' || COALESCE(tg.txt,'') || ' ' || COALESCE(st.txt,'')
                FROM `Transaction` t
                LEFT JOIN Receiver r     ON r.ReceiverID     = t.ReceiverReceiverID
                LEFT JOIN Category c     ON c.CategoryID     = t.CategoryCategoryID
                LEFT JOIN Project p      ON p.ProjectID      = t.ProjectProjectID
                LEFT JOIN Account a      ON a.AccountID      = t.AccountAccountID
                LEFT JOIN `Transaction` ot ON ot.TransactionID = t.OtherTransactionTransactionID
                LEFT JOIN Account oa     ON oa.AccountID     = ot.AccountAccountID
                LEFT JOIN _tag_txt tg    ON tg.tid = t.TransactionID
                LEFT JOIN _split_txt st  ON st.tid = t.TransactionID;

                DROP TABLE _split_txt;
                DROP TABLE _tag_txt;
                """.trimIndent()
            )
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 21, 33)
        }
    }
}
