package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object Triggers {
    fun createTriggers(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TRIGGER IF NOT EXISTS delete_transaction BEFORE DELETE ON `Transaction` FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM Split WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                    "  DELETE FROM TransactionImage WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                    "  DELETE FROM TransactionLocation WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                    "  DELETE FROM TagTransaction WHERE TransactionId=Old.TransactionID;" +
                    "END;"
        )
        safe {
            connection.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_scheduledtransaction BEFORE DELETE ON ScheduledTransaction FOR EACH ROW " +
                        "BEGIN " +
                        "  DELETE FROM ScheduledSplit WHERE ParentTransactionScheduleID=Old.ScheduleID;" +
                        "  DELETE FROM TagScheduledTransaction WHERE TransactionId=Old.ScheduleID;" +
                        "END;"
            )
        }
        connection.execSQL(
            "CREATE TRIGGER IF NOT EXISTS delete_budget BEFORE DELETE ON Budget FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM BudgetCategory WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                    "  DELETE FROM BudgetAccount WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                    "  DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                    "  DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                    "  DELETE FROM BudgetTag WHERE ParentBudgetId=Old.BudgetID;" +
                    "END;"
        )
        connection.execSQL(
            "CREATE TRIGGER IF NOT EXISTS delete_account BEFORE DELETE ON Account FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM AccountGroupPair WHERE AccountAccountID=Old.AccountID;" +  //TODO: Reset accounts group balance update it
                    "  DELETE FROM BudgetAccount WHERE AccountAccountID=Old.AccountID;" +  //TODO: Reset budget balance to update it
                    //Delete transactions
                    "  DELETE FROM `Transaction` WHERE OtherTransactionTransactionID IN (SELECT TransactionID FROM `Transaction` as source WHERE source.AccountAccountID=Old.AccountID);" +
                    "  DELETE FROM `Transaction` WHERE AccountAccountID=Old.AccountID;" +  //Delete scheduled transactions
                    "  DELETE FROM ScheduledTransaction WHERE OtherTransactionScheduleID IN (SELECT ScheduleID FROM ScheduledTransaction as source WHERE source.AccountAccountID=Old.AccountID);" +
                    "  DELETE FROM ScheduledTransaction WHERE AccountAccountID=Old.AccountID;" +  //Delete history scheduled transactions
                    "  DELETE FROM HistoryScheduledTransaction WHERE OtherTransactionHistoryScheduleID IN (SELECT HistoryScheduleID FROM ScheduledTransaction as source WHERE source.AccountAccountID=Old.AccountID);" +
                    "  DELETE FROM HistoryScheduledTransaction WHERE AccountAccountID=Old.AccountID;" +
                    "END;"
        )
        connection.execSQL(
            "CREATE TRIGGER IF NOT EXISTS delete_accountsgroup BEFORE DELETE ON AccountsGroup FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM AccountGroupPair WHERE ParentGroupAccountsGroupID=Old.AccountsGroupID;" +
                    "END;"
        )
        connection.execSQL(
            "CREATE TRIGGER IF NOT EXISTS delete_category BEFORE DELETE ON Category FOR EACH ROW " +
                    "BEGIN " +
                    "  UPDATE Category SET ParentCategoryCategoryID=Old.ParentCategoryCategoryID WHERE ParentCategoryCategoryID=Old.CategoryID;" +
                    "  DELETE FROM BudgetCategory WHERE CategoryCategoryID=Old.CategoryID;" +  //TODO: Reset budget balance to update it
                    "  UPDATE `Transaction` SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                    "  UPDATE Split SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                    "  UPDATE ScheduledTransaction SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                    "  UPDATE ScheduledSplit SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                    "  UPDATE HistoryScheduledTransaction SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                    "  UPDATE HistoryScheduledSplit SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                    "END;"
        )
        connection.execSQL(
            "CREATE TRIGGER IF NOT EXISTS delete_project BEFORE DELETE ON Project FOR EACH ROW " +
                    "BEGIN " +
                    "  UPDATE Project SET ParentProjectProjectID=Old.ParentProjectProjectID WHERE ParentProjectProjectID=Old.ProjectID;" +
                    "  DELETE FROM BudgetProject WHERE ProjectProjectID=Old.ProjectID;" +  //TODO: Reset budget balance to update it
                    "  UPDATE `Transaction` SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                    "  UPDATE Split SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                    "  UPDATE ScheduledTransaction SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                    "  UPDATE ScheduledSplit SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                    "  UPDATE HistoryScheduledTransaction SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                    "  UPDATE HistoryScheduledSplit SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                    "END;"
        )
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
        safe {
            connection.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_tag BEFORE DELETE ON Tags FOR EACH ROW " +
                        "BEGIN " +
                        "  DELETE FROM TagTransaction WHERE TagId=Old.Id;" +
                        "  DELETE FROM BudgetTag WHERE TagId=Old.Id;" +
                        "  DELETE FROM TagScheduledTransaction WHERE TagId=Old.Id;" +
                        "END;"
            )
        }
        createFtsTriggers(connection)
        createTransactionFtsTriggers(connection)
    }

    private fun safe(action: () -> Unit) = try {
        action()
    } catch (_: Throwable) {
    }

    fun deleteAllTriggers(connection: SQLiteConnection) {
        val triggerNames = buildList {
            connection.prepare("SELECT name FROM sqlite_master WHERE type == 'trigger'")
                .use { cursor ->
                    while (cursor.step()) {
                        add(cursor.getText(0))
                    }
                }
        }
        triggerNames.forEach {
            connection.execSQL("DROP TRIGGER IF EXISTS `$it`")
        }
    }

    fun createFtsTriggers(connection: SQLiteConnection) {
        // Account
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS account_fts_insert AFTER INSERT ON Account BEGIN INSERT INTO AccountFts(id, Name) VALUES(new.AccountID, new.Name); END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS account_fts_update AFTER UPDATE ON Account BEGIN DELETE FROM AccountFts WHERE id = old.AccountID; INSERT INTO AccountFts(id, Name) VALUES(new.AccountID, new.Name); END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS account_fts_delete AFTER DELETE ON Account BEGIN DELETE FROM AccountFts WHERE id = old.AccountID; END")
        // Receiver
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_fts_insert AFTER INSERT ON Receiver BEGIN INSERT INTO ReceiverFts(id, FullName) VALUES(new.ReceiverID, COALESCE(new.FullName, new.Name)); END")
        connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_fts_update AFTER UPDATE ON Receiver BEGIN DELETE FROM ReceiverFts WHERE id = old.ReceiverID; INSERT INTO ReceiverFts(id, FullName) VALUES(new.ReceiverID, COALESCE(new.FullName, new.Name)); END")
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

    fun createTransactionFtsTriggers(connection: SQLiteConnection) {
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
