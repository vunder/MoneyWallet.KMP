package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Rebuilds TransactionFts to include Split searchable fields.
 */
object Migration32 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(31, 32) {
        override fun doMigrate(connection: SQLiteConnection) {
            val tokenizer = "tokenize='unicode61 remove_diacritics 2'"
            dropTransactionFtsTriggers(connection)
            connection.execSQL("DROP TABLE IF EXISTS TransactionFts")

            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS TransactionFts USING fts5(id, text, $tokenizer)")

            connection.execSQL("DELETE FROM TransactionFts")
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

            val fromNew = txFtsTextFromNew()
            val fromT = txFtsTextFromT()

            // Transaction own row changes
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS transaction_fts_insert AFTER INSERT ON `Transaction` BEGIN DELETE FROM TransactionFts WHERE id=new.TransactionID; INSERT INTO TransactionFts(id,text) VALUES(new.TransactionID,$fromNew); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS transaction_fts_update AFTER UPDATE ON `Transaction` BEGIN DELETE FROM TransactionFts WHERE id=old.TransactionID; INSERT INTO TransactionFts(id,text) VALUES(new.TransactionID,$fromNew); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS transaction_fts_delete AFTER DELETE ON `Transaction` BEGIN DELETE FROM TransactionFts WHERE id=old.TransactionID; END")

            // Receiver name change → update all affected transactions
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_name_tx_fts_update AFTER UPDATE ON Receiver BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionID FROM `Transaction` WHERE ReceiverReceiverID=new.ReceiverID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.ReceiverReceiverID=new.ReceiverID; END")

            // Account name change → update transactions using it as main or other account
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS account_name_tx_fts_update AFTER UPDATE ON Account BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionID FROM `Transaction` WHERE AccountAccountID=new.AccountID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.AccountAccountID=new.AccountID; END")

            // Category FullName change → update all affected transactions
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS category_name_tx_fts_update AFTER UPDATE ON Category BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionID FROM `Transaction` WHERE CategoryCategoryID=new.CategoryID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.CategoryCategoryID=new.CategoryID; END")

            // Project FullName change → update all affected transactions
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS project_name_tx_fts_update AFTER UPDATE ON Project BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionID FROM `Transaction` WHERE ProjectProjectID=new.ProjectID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.ProjectProjectID=new.ProjectID; END")

            // Tag name change → update all transactions that have the tag
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_name_tx_fts_update AFTER UPDATE ON Tags BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionId FROM TagTransaction WHERE TagId=new.Id); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t JOIN TagTransaction tt ON tt.TransactionId=t.TransactionID WHERE tt.TagId=new.Id; END")

            // Tag added to transaction
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_transaction_tx_fts_insert AFTER INSERT ON TagTransaction BEGIN DELETE FROM TransactionFts WHERE id=new.TransactionId; INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.TransactionID=new.TransactionId; END")

            // Tag removed from transaction
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_transaction_tx_fts_delete AFTER DELETE ON TagTransaction BEGIN DELETE FROM TransactionFts WHERE id=old.TransactionId; INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.TransactionID=old.TransactionId; END")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 20, 32)
        }

        private fun txFtsTextFromNew(): String =
            "COALESCE(new.Memo,'') || ' ' || COALESCE(new.Contact,'') || ' ' || COALESCE(new.Number,'') || " +
                    "' ' || COALESCE((SELECT r.Name FROM Receiver r WHERE r.ReceiverID=new.ReceiverReceiverID),'') || " +
                    "' ' || COALESCE((SELECT c.FullName FROM Category c WHERE c.CategoryID=new.CategoryCategoryID),'') || " +
                    "' ' || COALESCE((SELECT p.FullName FROM Project p WHERE p.ProjectID=new.ProjectProjectID),'') || " +
                    "' ' || COALESCE((SELECT a.Name FROM Account a WHERE a.AccountID=new.AccountAccountID),'') || " +
                    "' ' || COALESCE((SELECT oa.Name FROM Account oa JOIN `Transaction` ot ON oa.AccountID=ot.AccountAccountID WHERE ot.TransactionID=new.OtherTransactionTransactionID),'') || " +
                    "' ' || COALESCE((SELECT group_concat(tg.Name,' ') FROM Tags tg JOIN TagTransaction tt ON tt.TagId=tg.Id WHERE tt.TransactionId=new.TransactionID),'')"

        private fun txFtsTextFromT(): String =
            "COALESCE(t.Memo,'') || ' ' || COALESCE(t.Contact,'') || ' ' || COALESCE(t.Number,'') || " +
                    "' ' || COALESCE((SELECT r.Name FROM Receiver r WHERE r.ReceiverID=t.ReceiverReceiverID),'') || " +
                    "' ' || COALESCE((SELECT c.FullName FROM Category c WHERE c.CategoryID=t.CategoryCategoryID),'') || " +
                    "' ' || COALESCE((SELECT p.FullName FROM Project p WHERE p.ProjectID=t.ProjectProjectID),'') || " +
                    "' ' || COALESCE((SELECT a.Name FROM Account a WHERE a.AccountID=t.AccountAccountID),'') || " +
                    "' ' || COALESCE((SELECT oa.Name FROM Account oa JOIN `Transaction` ot2 ON oa.AccountID=ot2.AccountAccountID WHERE ot2.TransactionID=t.OtherTransactionTransactionID),'') || " +
                    "' ' || COALESCE((SELECT group_concat(tg.Name,' ') FROM Tags tg JOIN TagTransaction tt2 ON tt2.TagId=tg.Id WHERE tt2.TransactionId=t.TransactionID),'')"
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
