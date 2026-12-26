package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object Indices {
    fun createIndices(connection: SQLiteConnection) {
        //CurrencyRate
        connection.execSQL("CREATE INDEX IF NOT EXISTS `CurrencyRateIndex` ON `CurrencyRate` (ParentCurrencyCurrencyID)")
        //Account
        connection.execSQL("CREATE INDEX IF NOT EXISTS `AccountCurrencyIndex` ON `Account` (CurrencyCurrencyID)")
        //AccountGroupPair
        connection.execSQL("CREATE INDEX IF NOT EXISTS `AccountGroupPairGroupIndex` ON `AccountGroupPair` (ParentGroupAccountsGroupID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `AccountGroupPairAccountIndex` ON `AccountGroupPair` (AccountAccountID)")
        //Category
        connection.execSQL("CREATE INDEX IF NOT EXISTS `CategoryIndex` ON `Category` (ParentCategoryCategoryID)")
        //Project
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ProjectIndex` ON `Project` (ParentProjectProjectID)")
        //ScheduledTransaction
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionReceiverIndex` ON `ScheduledTransaction` (ReceiverReceiverID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionAccountIndex` ON `ScheduledTransaction` (AccountAccountID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionCategoryIndex` ON `ScheduledTransaction` (CategoryCategoryID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionProjectIndex` ON `ScheduledTransaction` (ProjectProjectID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionOtherTransactionIndex` ON `ScheduledTransaction` (OtherTransactionScheduleID)")
        //ScheduledSplit
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitTransactionIndex` ON `ScheduledSplit` (ParentTransactionScheduleID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitCategoryIndex` ON `ScheduledSplit` (CategoryCategoryID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitProjectIndex` ON `ScheduledSplit` (ProjectProjectID)")
        //Transaction
        connection.execSQL("CREATE INDEX IF NOT EXISTS `TransactionReceiverIndex` ON `Transaction` (ReceiverReceiverID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `TransactionAccountIndex` ON `Transaction` (AccountAccountID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `TransactionCategoryIndex` ON `Transaction` (CategoryCategoryID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `TransactionProjectIndex` ON `Transaction` (ProjectProjectID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `TransactionOtherTransactionIndex` ON `Transaction` (OtherTransactionTransactionID)")
        //Split
        connection.execSQL("CREATE INDEX IF NOT EXISTS `SplitTransactionIndex` ON `Split` (ParentTransactionTransactionID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `SplitCategoryIndex` ON `Split` (CategoryCategoryID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `SplitProjectIndex` ON `Split` (ProjectProjectID)")
        //TransactionImage
        connection.execSQL("CREATE INDEX IF NOT EXISTS `TransactionImageTransactionIndex` ON `TransactionImage` (ParentTransactionTransactionID)")
        //BudgetCategory
        connection.execSQL("CREATE INDEX IF NOT EXISTS `BudgetCategoryBudgetIndex` ON `BudgetCategory` (ParentBudgetBudgetID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `BudgetCategoryCategoryIndex` ON `BudgetCategory` (CategoryCategoryID)")
        //BudgetAccount
        connection.execSQL("CREATE INDEX IF NOT EXISTS `BudgetAccountBudgetIndex` ON `BudgetAccount` (ParentBudgetBudgetID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `BudgetAccountAccountIndex` ON `BudgetAccount` (AccountAccountID)")
        //BudgetProject
        connection.execSQL("CREATE INDEX IF NOT EXISTS `BudgetProjectBudgetIndex` ON `BudgetProject` (ParentBudgetBudgetID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `BudgetProjectProjectIndex` ON `BudgetProject` (ProjectProjectID)")
        //TagTransaction
        connection.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionTagIndex` ON `TagTransaction` (TagId)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionTransactionIndex` ON `TagTransaction` (TransactionId)")
        // TagScheduledTransaction
        safe { connection.execSQL("CREATE INDEX IF NOT EXISTS `TagScheduledTransactionTagIndex` ON `TagScheduledTransaction` (TagId)") }
        safe { connection.execSQL("CREATE INDEX IF NOT EXISTS `TagScheduledTransactionTransactionIndex` ON `TagScheduledTransaction` (TransactionId)") }
        //Indices for "local ids"
        connection.execSQL("CREATE INDEX IF NOT EXISTS `AccountIdIndex` ON `Account` (AccountID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `AccountGroupPairIdIndex` ON `AccountGroupPair` (AccountGroupPairID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `AccountsGroupIdIndex` ON `AccountsGroup` (AccountsGroupID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `BudgetIdIndex` ON `Budget` (BudgetID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `BudgetAccountIdIndex` ON `BudgetAccount` (BudgetAccountID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `BudgetCategoryIdIndex` ON `BudgetCategory` (BudgetCategoryID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `BudgetProjectIdIndex` ON `BudgetProject` (BudgetProjectID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `BudgetReceiverIdIndex` ON `BudgetReceiver` (BudgetReceiverID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `CategoryIdIndex` ON `Category` (CategoryID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `CurrencyIdIndex` ON `Currency` (CurrencyID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `CurrencyRateIdIndex` ON `CurrencyRate` (RateID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `HistoryScheduledSplitIdIndex` ON `HistoryScheduledSplit` (HistorySplitID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `HistoryScheduledTransactionIdIndex` ON `HistoryScheduledTransaction` (HistoryScheduleID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `OptionIdIndex` ON `Option` (OptionID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ProjectIdIndex` ON `Project` (ProjectID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ReceiverIdIndex` ON `Receiver` (ReceiverID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ReceiverIndex` ON `Receiver` (ParentReceiverReceiverID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitIdIndex` ON `ScheduledSplit` (SplitID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionIdIndex` ON `ScheduledTransaction` (ScheduleID)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `SplitIdIndex` ON `Split` (SplitID)")
        safe { connection.execSQL("CREATE INDEX IF NOT EXISTS `TagsIdIndex` ON `Tags` (Id)") }
        safe { connection.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionIdIndex` ON `TagTransaction` (Id)") }
        safe { connection.execSQL("CREATE INDEX IF NOT EXISTS `TransactionIdIndex` ON `Transaction` (TransactionID)") }
        safe { connection.execSQL("CREATE INDEX IF NOT EXISTS `TransactionImageIdIndex` ON `TransactionImage` (TransactionImageID)") }
        safe { connection.execSQL("CREATE INDEX IF NOT EXISTS `TransactionLocationIdIndex` ON `TransactionLocation` (TransactionLocationID)") }
    }

    private fun safe(action: () -> Unit) = try {
        action()
    } catch (_: Throwable) {
    }

    fun deleteAllIndices(connection: SQLiteConnection) {
        val indexNames = mutableListOf<String>()
        connection.prepare("SELECT name FROM sqlite_master WHERE type == 'index'").use { cursor ->
            val columnIndex = cursor.getColumnNames().indexOf("name")
            while (cursor.step()) {
                indexNames.add(cursor.getText(columnIndex))
            }
        }
        indexNames.forEach { connection.execSQL("DROP INDEX IF EXISTS `$it`") }
    }
}
