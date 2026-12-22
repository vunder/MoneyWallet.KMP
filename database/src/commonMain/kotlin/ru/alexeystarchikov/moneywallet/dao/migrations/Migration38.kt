package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Receiver hierarchy: adds `ParentReceiverReceiverID` and `FullName` to `Receiver`. Existing receivers become
 * roots with `FullName` equal to `Name`; triggers and `ReceiverFts` are switched to `FullName`.
 */
object Migration38 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(37, 38) {
        override fun doMigrate(connection: SQLiteConnection) {
            // CREATE TRIGGER IF NOT EXISTS keeps the old body, so all changed triggers are dropped first
            CHANGED_TRIGGERS.forEach { connection.execSQL("DROP TRIGGER IF EXISTS `$it`") }

            if (connection.hasNotColumn("Receiver", "FullName"))
                connection.execSQL("ALTER TABLE `Receiver` ADD COLUMN `FullName` TEXT")
            if (connection.hasNotColumn("Receiver", "ParentReceiverReceiverID"))
                connection.execSQL("ALTER TABLE `Receiver` ADD COLUMN `ParentReceiverReceiverID` BLOB")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `ReceiverIndex` ON `Receiver` (ParentReceiverReceiverID)")
            connection.execSQL("UPDATE Receiver SET FullName = Name WHERE FullName IS NULL")

            // TransactionFts keeps its content: FullName equals Name for every receiver here
            connection.execSQL("DROP TABLE IF EXISTS ReceiverFts")
            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS ReceiverFts USING fts5(id, FullName, tokenize='unicode61 remove_diacritics 2')")
            connection.execSQL("INSERT INTO ReceiverFts(id, FullName) SELECT ReceiverID, COALESCE(FullName, Name) FROM Receiver")

            createReceiverTriggers(connection)
            createTransactionFtsTriggers(connection)
            addColumnsToSyncTrigger(connection, "Receiver", listOf("FullName", "ParentReceiverReceiverID"))
            // Migration36 columns: Budget triggers provisioned before it miss them (#168)
            addColumnsToSyncTrigger(connection, "Budget", listOf("PeriodStart", "PeriodEnd"))
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 24, 38)
        }
    }

    private val CHANGED_TRIGGERS = listOf(
        "delete_receiver", "receiver_fts_insert", "receiver_fts_update", "receiver_fts_delete",
        "transaction_fts_insert", "transaction_fts_update", "receiver_name_tx_fts_update",
        "account_name_tx_fts_update", "category_name_tx_fts_update", "project_name_tx_fts_update",
        "tag_name_tx_fts_update", "tag_transaction_tx_fts_insert", "tag_transaction_tx_fts_delete",
        "split_tx_fts_insert", "split_tx_fts_update", "split_tx_fts_delete"
    )

    /**
     * The sync library tracks an update only when one of the columns listed in its trigger has changed, and it does not
     * recreate an existing trigger. Runs after the prefill: every client fills the same values, no need to upload them.
     */
    private fun addColumnsToSyncTrigger(connection: SQLiteConnection, table: String, columns: List<String>) {
        val trigger = "${table}_update_trigger"
        val sql = connection.prepare("SELECT sql FROM sqlite_master WHERE type='trigger' AND name='$trigger'")
            .use { if (it.step()) it.getText(0) else return }
        val missing = columns.filterNot { sql.contains("[new].[$it]") }
        if (missing.isEmpty()) return
        val newColumns = missing.joinToString("") {
            "IFNULL(NULLIF([old].[$it], [new].[$it]), NULLIF([new].[$it], [old].[$it])) IS NOT NULL\n\t OR "
        }
        connection.execSQL("DROP TRIGGER `$trigger`")
        // If the trigger looks different, leave it dropped: the library creates a missing one on the next sync
        if (FIRST_CONDITION.containsMatchIn(sql))
            connection.execSQL(FIRST_CONDITION.replace(sql) { it.groupValues[1] + newColumns + it.groupValues[2] })
    }

    private val FIRST_CONDITION = Regex("(AND \\(\\s*)(IFNULL\\()")

    private fun createReceiverTriggers(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TRIGGER IF NOT EXISTS delete_receiver BEFORE DELETE ON Receiver FOR EACH ROW " +
                    "BEGIN " +
                    "  UPDATE Receiver SET ParentReceiverReceiverID=Old.ParentReceiverReceiverID WHERE ParentReceiverReceiverID=Old.ReceiverID;" +
                    "  UPDATE `Transaction` SET ReceiverReceiverID=Old.ParentReceiverReceiverID WHERE ReceiverReceiverID=Old.ReceiverID;" +
                    "  UPDATE ScheduledTransaction SET ReceiverReceiverID=Old.ParentReceiverReceiverID WHERE ReceiverReceiverID=Old.ReceiverID;" +
                    "  UPDATE HistoryScheduledTransaction SET ReceiverReceiverID=Old.ParentReceiverReceiverID WHERE ReceiverReceiverID=Old.ReceiverID;" +
                    "  DELETE FROM BudgetReceiver WHERE ReceiverReceiverID=Old.ReceiverID;" +
                    "END;"
        )
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_fts_insert AFTER INSERT ON Receiver BEGIN INSERT INTO ReceiverFts(id, FullName) VALUES(new.ReceiverID, COALESCE(new.FullName, new.Name)); END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_fts_update AFTER UPDATE ON Receiver BEGIN DELETE FROM ReceiverFts WHERE id = old.ReceiverID; INSERT INTO ReceiverFts(id, FullName) VALUES(new.ReceiverID, COALESCE(new.FullName, new.Name)); END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_fts_delete AFTER DELETE ON Receiver BEGIN DELETE FROM ReceiverFts WHERE id = old.ReceiverID; END")
    }

    private fun createTransactionFtsTriggers(connection: SQLiteConnection) {
        val fromNew = txFtsTextFromNew()
        val fromT = txFtsTextFromT()

        // Transaction own row changes
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS transaction_fts_insert AFTER INSERT ON `Transaction` BEGIN DELETE FROM TransactionFts WHERE id=new.TransactionID; INSERT INTO TransactionFts(id,text) VALUES(new.TransactionID,$fromNew); END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS transaction_fts_update AFTER UPDATE ON `Transaction` BEGIN DELETE FROM TransactionFts WHERE id=old.TransactionID; INSERT INTO TransactionFts(id,text) VALUES(new.TransactionID,$fromNew); END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS transaction_fts_delete AFTER DELETE ON `Transaction` BEGIN DELETE FROM TransactionFts WHERE id=old.TransactionID; END")

        // Receiver FullName change → update all affected transactions
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_name_tx_fts_update AFTER UPDATE ON Receiver BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionID FROM `Transaction` WHERE ReceiverReceiverID=new.ReceiverID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.ReceiverReceiverID=new.ReceiverID; END")

        // Account name change → update transactions using it as main or other account
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS account_name_tx_fts_update AFTER UPDATE ON Account BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionID FROM `Transaction` WHERE AccountAccountID=new.AccountID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.AccountAccountID=new.AccountID; END")

        // Category FullName change → update all affected transactions
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS category_name_tx_fts_update AFTER UPDATE ON Category BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionID FROM `Transaction` WHERE CategoryCategoryID=new.CategoryID UNION SELECT ParentTransactionTransactionID FROM Split WHERE CategoryCategoryID=new.CategoryID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.CategoryCategoryID=new.CategoryID OR t.TransactionID IN (SELECT ParentTransactionTransactionID FROM Split WHERE CategoryCategoryID=new.CategoryID); END")

        // Project FullName change → update all affected transactions
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS project_name_tx_fts_update AFTER UPDATE ON Project BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionID FROM `Transaction` WHERE ProjectProjectID=new.ProjectID UNION SELECT ParentTransactionTransactionID FROM Split WHERE ProjectProjectID=new.ProjectID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.ProjectProjectID=new.ProjectID OR t.TransactionID IN (SELECT ParentTransactionTransactionID FROM Split WHERE ProjectProjectID=new.ProjectID); END")

        // Tag name change → update all transactions that have the tag
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_name_tx_fts_update AFTER UPDATE ON Tags BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionId FROM TagTransaction WHERE TagId=new.Id); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t JOIN TagTransaction tt ON tt.TransactionId=t.TransactionID WHERE tt.TagId=new.Id; END")

        // Tag added to transaction
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_transaction_tx_fts_insert AFTER INSERT ON TagTransaction BEGIN DELETE FROM TransactionFts WHERE id=new.TransactionId; INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.TransactionID=new.TransactionId; END")

        // Tag removed from transaction
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_transaction_tx_fts_delete AFTER DELETE ON TagTransaction BEGIN DELETE FROM TransactionFts WHERE id=old.TransactionId; INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.TransactionID=old.TransactionId; END")

        // Split changes on transaction
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS split_tx_fts_insert AFTER INSERT ON Split BEGIN DELETE FROM TransactionFts WHERE id=new.ParentTransactionTransactionID; INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.TransactionID=new.ParentTransactionTransactionID; END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS split_tx_fts_update AFTER UPDATE ON Split BEGIN DELETE FROM TransactionFts WHERE id IN (old.ParentTransactionTransactionID, new.ParentTransactionTransactionID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.TransactionID IN (old.ParentTransactionTransactionID, new.ParentTransactionTransactionID); END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS split_tx_fts_delete AFTER DELETE ON Split BEGIN DELETE FROM TransactionFts WHERE id=old.ParentTransactionTransactionID; INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.TransactionID=old.ParentTransactionTransactionID; END")
    }

    private fun txFtsTextFromNew(): String =
        "COALESCE(new.Memo,'') || ' ' || COALESCE(new.Contact,'') || ' ' || COALESCE(new.Number,'') || " +
        "' ' || COALESCE((SELECT COALESCE(r.FullName, r.Name) FROM Receiver r WHERE r.ReceiverID=new.ReceiverReceiverID),'') || " +
        "' ' || COALESCE((SELECT c.FullName FROM Category c WHERE c.CategoryID=new.CategoryCategoryID),'') || " +
        "' ' || COALESCE((SELECT p.FullName FROM Project p WHERE p.ProjectID=new.ProjectProjectID),'') || " +
        "' ' || COALESCE((SELECT a.Name FROM Account a WHERE a.AccountID=new.AccountAccountID),'') || " +
        "' ' || COALESCE((SELECT oa.Name FROM Account oa JOIN `Transaction` ot ON oa.AccountID=ot.AccountAccountID WHERE ot.TransactionID=new.OtherTransactionTransactionID),'') || " +
        "' ' || COALESCE((SELECT group_concat(tg.Name,' ') FROM Tags tg JOIN TagTransaction tt ON tt.TagId=tg.Id WHERE tt.TransactionId=new.TransactionID),'') || " +
        "' ' || COALESCE((SELECT group_concat(COALESCE(s.Memo,'') || ' ' || COALESCE(sc.FullName,'') || ' ' || COALESCE(sp.FullName,''),' ') FROM Split s LEFT JOIN Category sc ON sc.CategoryID=s.CategoryCategoryID LEFT JOIN Project sp ON sp.ProjectID=s.ProjectProjectID WHERE s.ParentTransactionTransactionID=new.TransactionID),'')"

    private fun txFtsTextFromT(): String =
        "COALESCE(t.Memo,'') || ' ' || COALESCE(t.Contact,'') || ' ' || COALESCE(t.Number,'') || " +
        "' ' || COALESCE((SELECT COALESCE(r.FullName, r.Name) FROM Receiver r WHERE r.ReceiverID=t.ReceiverReceiverID),'') || " +
        "' ' || COALESCE((SELECT c.FullName FROM Category c WHERE c.CategoryID=t.CategoryCategoryID),'') || " +
        "' ' || COALESCE((SELECT p.FullName FROM Project p WHERE p.ProjectID=t.ProjectProjectID),'') || " +
        "' ' || COALESCE((SELECT a.Name FROM Account a WHERE a.AccountID=t.AccountAccountID),'') || " +
        "' ' || COALESCE((SELECT oa.Name FROM Account oa JOIN `Transaction` ot2 ON oa.AccountID=ot2.AccountAccountID WHERE ot2.TransactionID=t.OtherTransactionTransactionID),'') || " +
        "' ' || COALESCE((SELECT group_concat(tg.Name,' ') FROM Tags tg JOIN TagTransaction tt2 ON tt2.TagId=tg.Id WHERE tt2.TransactionId=t.TransactionID),'') || " +
        "' ' || COALESCE((SELECT group_concat(COALESCE(s.Memo,'') || ' ' || COALESCE(sc.FullName,'') || ' ' || COALESCE(sp.FullName,''),' ') FROM Split s LEFT JOIN Category sc ON sc.CategoryID=s.CategoryCategoryID LEFT JOIN Project sp ON sp.ProjectID=s.ProjectProjectID WHERE s.ParentTransactionTransactionID=t.TransactionID),'')"
}
