package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.db.SupportSQLiteDatabase

object Indices {
    @JvmStatic
    fun createIndices(db: SupportSQLiteDatabase) {
        //CurrencyRate
        db.execSQL("CREATE INDEX IF NOT EXISTS `CurrencyRateIndex` ON `CurrencyRate` (ParentCurrencyCurrencyID)")
        //Account
        db.execSQL("CREATE INDEX IF NOT EXISTS `AccountCurrencyIndex` ON `Account` (CurrencyCurrencyID)")
        //AccountGroupPair
        db.execSQL("CREATE INDEX IF NOT EXISTS `AccountGroupPairGroupIndex` ON `AccountGroupPair` (ParentGroupAccountsGroupID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `AccountGroupPairAccountIndex` ON `AccountGroupPair` (AccountAccountID)")
        //Category
        db.execSQL("CREATE INDEX IF NOT EXISTS `CategoryIndex` ON `Category` (ParentCategoryCategoryID)")
        //Project
        db.execSQL("CREATE INDEX IF NOT EXISTS `ProjectIndex` ON `Project` (ParentProjectProjectID)")
        //ScheduledTransaction
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionReceiverIndex` ON `ScheduledTransaction` (ReceiverReceiverID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionAccountIndex` ON `ScheduledTransaction` (AccountAccountID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionCategoryIndex` ON `ScheduledTransaction` (CategoryCategoryID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionProjectIndex` ON `ScheduledTransaction` (ProjectProjectID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionOtherTransactionIndex` ON `ScheduledTransaction` (OtherTransactionScheduleID)")
        //ScheduledSplit
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitTransactionIndex` ON `ScheduledSplit` (ParentTransactionScheduleID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitCategoryIndex` ON `ScheduledSplit` (CategoryCategoryID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitProjectIndex` ON `ScheduledSplit` (ProjectProjectID)")
        //Transaction
        db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionReceiverIndex` ON `Transaction` (ReceiverReceiverID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionAccountIndex` ON `Transaction` (AccountAccountID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionCategoryIndex` ON `Transaction` (CategoryCategoryID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionProjectIndex` ON `Transaction` (ProjectProjectID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionOtherTransactionIndex` ON `Transaction` (OtherTransactionTransactionID)")
        //Split
        db.execSQL("CREATE INDEX IF NOT EXISTS `SplitTransactionIndex` ON `Split` (ParentTransactionTransactionID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `SplitCategoryIndex` ON `Split` (CategoryCategoryID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `SplitProjectIndex` ON `Split` (ProjectProjectID)")
        //TransactionImage
        db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionImageTransactionIndex` ON `TransactionImage` (ParentTransactionTransactionID)")
        //BudgetCategory
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetCategoryBudgetIndex` ON `BudgetCategory` (ParentBudgetBudgetID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetCategoryCategoryIndex` ON `BudgetCategory` (CategoryCategoryID)")
        //BudgetAccount
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetAccountBudgetIndex` ON `BudgetAccount` (ParentBudgetBudgetID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetAccountAccountIndex` ON `BudgetAccount` (AccountAccountID)")
        //BudgetProject
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetProjectBudgetIndex` ON `BudgetProject` (ParentBudgetBudgetID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetProjectProjectIndex` ON `BudgetProject` (ProjectProjectID)")
        //TagTransaction
        db.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionTagIndex` ON `TagTransaction` (TagId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionTransactionIndex` ON `TagTransaction` (TransactionId)")
        // TagScheduledTransaction
        safe { db.execSQL("CREATE INDEX IF NOT EXISTS `TagScheduledTransactionTagIndex` ON `TagScheduledTransaction` (TagId)") }
        safe { db.execSQL("CREATE INDEX IF NOT EXISTS `TagScheduledTransactionTransactionIndex` ON `TagScheduledTransaction` (TransactionId)") }
        //Indices for "local ids"
        db.execSQL("CREATE INDEX IF NOT EXISTS `AccountIdIndex` ON `Account` (AccountID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `AccountGroupPairIdIndex` ON `AccountGroupPair` (AccountGroupPairID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `AccountsGroupIdIndex` ON `AccountsGroup` (AccountsGroupID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetIdIndex` ON `Budget` (BudgetID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetAccountIdIndex` ON `BudgetAccount` (BudgetAccountID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetCategoryIdIndex` ON `BudgetCategory` (BudgetCategoryID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetProjectIdIndex` ON `BudgetProject` (BudgetProjectID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetReceiverIdIndex` ON `BudgetReceiver` (BudgetReceiverID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `CategoryIdIndex` ON `Category` (CategoryID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `CurrencyIdIndex` ON `Currency` (CurrencyID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `CurrencyRateIdIndex` ON `CurrencyRate` (RateID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `HistoryScheduledSplitIdIndex` ON `HistoryScheduledSplit` (HistorySplitID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `HistoryScheduledTransactionIdIndex` ON `HistoryScheduledTransaction` (HistoryScheduleID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `OptionIdIndex` ON `Option` (OptionID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `ProjectIdIndex` ON `Project` (ProjectID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `ReceiverIdIndex` ON `Receiver` (ReceiverID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitIdIndex` ON `ScheduledSplit` (SplitID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionIdIndex` ON `ScheduledTransaction` (ScheduleID)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `SplitIdIndex` ON `Split` (SplitID)")
        safe { db.execSQL("CREATE INDEX IF NOT EXISTS `TagsIdIndex` ON `Tags` (Id)") }
        safe { db.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionIdIndex` ON `TagTransaction` (Id)") }
        safe { db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionIdIndex` ON `Transaction` (TransactionID)") }
        safe { db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionImageIdIndex` ON `TransactionImage` (TransactionImageID)") }
        safe { db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionLocationIdIndex` ON `TransactionLocation` (TransactionLocationID)") }
    }

    private fun safe(action: () -> Unit) = try {
        action()
    } catch (_: Throwable) {
    }

    fun deleteAllIndices(db: SupportSQLiteDatabase) {
        db.query("SELECT name FROM sqlite_master WHERE type == 'index'").use { cursor ->
            val numIndexes = cursor.count
            if (numIndexes > 0) {
                val indexNames = arrayOfNulls<String>(numIndexes)
                var i = 0
                while (cursor.moveToNext()) {
                    indexNames[i++] = cursor.getString(cursor.getColumnIndexOrThrow("name"))
                }
                i = 0
                while (i < indexNames.size) {
                    db.execSQL("DROP INDEX `${indexNames[i]}`")
                    i++
                }
            }
        }
    }
}
