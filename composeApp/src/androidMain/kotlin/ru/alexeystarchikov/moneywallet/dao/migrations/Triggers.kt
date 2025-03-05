package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.db.SupportSQLiteDatabase

object Triggers {
    @JvmStatic
    fun createTriggers(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS delete_transaction BEFORE DELETE ON `Transaction` FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM Split WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                    "  DELETE FROM TransactionImage WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                    "  DELETE FROM TransactionLocation WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                    "  DELETE FROM TagTransaction WHERE TransactionId=Old.TransactionID;" +
                    "END;"
        )
        safe {
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_scheduledtransaction BEFORE DELETE ON ScheduledTransaction FOR EACH ROW " +
                        "BEGIN " +
                        "  DELETE FROM ScheduledSplit WHERE ParentTransactionScheduleID=Old.ScheduleID;" +
                        "  DELETE FROM TagScheduledTransaction WHERE TransactionId=Old.ScheduleID;" +
                        "END;"
            )
        }
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS delete_budget BEFORE DELETE ON Budget FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM BudgetCategory WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                    "  DELETE FROM BudgetAccount WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                    "  DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                    "  DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                    "  DELETE FROM BudgetTag WHERE ParentBudgetId=Old.BudgetID;" +
                    "END;"
        )
        db.execSQL(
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
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS delete_accountsgroup BEFORE DELETE ON AccountsGroup FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM AccountGroupPair WHERE ParentGroupAccountsGroupID=Old.AccountsGroupID;" +
                    "END;"
        )
        db.execSQL(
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
        db.execSQL(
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
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS delete_receiver BEFORE DELETE ON Receiver FOR EACH ROW " +
                    "BEGIN " +
                    "  UPDATE `Transaction` SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=Old.ReceiverID;" +
                    "  UPDATE ScheduledTransaction SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=Old.ReceiverID;" +
                    "  UPDATE HistoryScheduledTransaction SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=Old.ReceiverID;" +
                    "  DELETE FROM BudgetReceiver WHERE ReceiverReceiverID=Old.ReceiverID;" +
                    "END;"
        )
        safe {
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_tag BEFORE DELETE ON Tags FOR EACH ROW " +
                        "BEGIN " +
                        "  DELETE FROM TagTransaction WHERE TagId=Old.Id;" +
                        "  DELETE FROM BudgetTag WHERE TagId=Old.Id;" +
                        "  DELETE FROM TagScheduledTransaction WHERE TagId=Old.Id;" +
                        "END;"
            )
        }
    }

    private fun safe(action: () -> Unit) = try {
        action()
    } catch (_: Throwable) {
    }

    fun deleteAllTriggers(db: SupportSQLiteDatabase) {
        db.query("SELECT name FROM sqlite_master WHERE type == 'index'").use { cursor ->
            val numTriggers = cursor.count
            if (numTriggers > 0) {
                val triggerNames = arrayOfNulls<String>(numTriggers)
                var i = 0
                while (cursor.moveToNext()) {
                    triggerNames[i++] = cursor.getString(cursor.getColumnIndexOrThrow("name"))
                }
                i = 0
                while (i < triggerNames.size) {
                    db.execSQL("DROP INDEX `${triggerNames[i]}`")
                    i++
                }
            }
        }
    }
}
