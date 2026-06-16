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
                    "  UPDATE `Transaction` SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=Old.ReceiverID;" +
                    "  UPDATE ScheduledTransaction SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=Old.ReceiverID;" +
                    "  UPDATE HistoryScheduledTransaction SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=Old.ReceiverID;" +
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
    }

    private fun safe(action: () -> Unit) = try {
        action()
    } catch (_: Throwable) {
    }

    fun deleteAllTriggers(connection: SQLiteConnection) {
        val triggerNames = mutableListOf<String>()
        connection.prepare("SELECT name FROM sqlite_master WHERE type == 'index'").use { cursor ->
            while (cursor.step()) {
                triggerNames.add(cursor.getText(0))
            }
        }
        triggerNames.forEach {
            connection.execSQL("DROP INDEX `$it`")
        }
    }

    fun createFtsTriggers(connection: SQLiteConnection) {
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
}
