package ru.alexeystarchikov.moneywallet.Dao.migrations;

import android.database.Cursor;

import androidx.annotation.NonNull;
import androidx.sqlite.db.SupportSQLiteDatabase;

public class Indices {
    public static void createIndices(@NonNull SupportSQLiteDatabase db) {
        //CurrencyRate
        db.execSQL("CREATE INDEX IF NOT EXISTS `CurrencyRateIndex` ON `CurrencyRate` (ParentCurrencyCurrencyID)");
        //Account
        db.execSQL("CREATE INDEX IF NOT EXISTS `AccountCurrencyIndex` ON `Account` (CurrencyCurrencyID)");
        //AccountGroupPair
        db.execSQL("CREATE INDEX IF NOT EXISTS `AccountGroupPairGroupIndex` ON `AccountGroupPair` (ParentGroupAccountsGroupID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `AccountGroupPairAccountIndex` ON `AccountGroupPair` (AccountAccountID)");
        //Category
        db.execSQL("CREATE INDEX IF NOT EXISTS `CategoryIndex` ON `Category` (ParentCategoryCategoryID)");
        //Project
        db.execSQL("CREATE INDEX IF NOT EXISTS `ProjectIndex` ON `Project` (ParentProjectProjectID)");
        //ScheduledTransaction
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionReceiverIndex` ON `ScheduledTransaction` (ReceiverReceiverID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionAccountIndex` ON `ScheduledTransaction` (AccountAccountID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionCategoryIndex` ON `ScheduledTransaction` (CategoryCategoryID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionProjectIndex` ON `ScheduledTransaction` (ProjectProjectID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionOtherTransactionIndex` ON `ScheduledTransaction` (OtherTransactionScheduleID)");
        //ScheduledSplit
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitTransactionIndex` ON `ScheduledSplit` (ParentTransactionScheduleID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitCategoryIndex` ON `ScheduledSplit` (CategoryCategoryID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitProjectIndex` ON `ScheduledSplit` (ProjectProjectID)");
        //Transaction
        db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionReceiverIndex` ON `Transaction` (ReceiverReceiverID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionAccountIndex` ON `Transaction` (AccountAccountID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionCategoryIndex` ON `Transaction` (CategoryCategoryID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionProjectIndex` ON `Transaction` (ProjectProjectID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionOtherTransactionIndex` ON `Transaction` (OtherTransactionTransactionID)");
        //Split
        db.execSQL("CREATE INDEX IF NOT EXISTS `SplitTransactionIndex` ON `Split` (ParentTransactionTransactionID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `SplitCategoryIndex` ON `Split` (CategoryCategoryID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `SplitProjectIndex` ON `Split` (ProjectProjectID)");
        //TransactionImage
        db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionImageTransactionIndex` ON `TransactionImage` (ParentTransactionTransactionID)");
        //BudgetCategory
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetCategoryBudgetIndex` ON `BudgetCategory` (ParentBudgetBudgetID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetCategoryCategoryIndex` ON `BudgetCategory` (CategoryCategoryID)");
        //BudgetAccount
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetAccountBudgetIndex` ON `BudgetAccount` (ParentBudgetBudgetID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetAccountAccountIndex` ON `BudgetAccount` (AccountAccountID)");
        //BudgetProject
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetProjectBudgetIndex` ON `BudgetProject` (ParentBudgetBudgetID)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetProjectProjectIndex` ON `BudgetProject` (ProjectProjectID)");
        //TagTransaction
        db.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionTagIndex` ON `TagTransaction` (TagId)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionTransactionIndex` ON `TagTransaction` (TransactionId)");
    }

    static void deleteAllIndices(@NonNull SupportSQLiteDatabase db) {
        Cursor cursor = db.query("SELECT name FROM sqlite_master WHERE type == 'index'", null);
        int numIndexes = (cursor == null) ? 0 : cursor.getCount();
        if (numIndexes > 0) {
            String[] indexNames = new String[numIndexes];
            int i = 0;
            while (cursor.moveToNext()) {
                indexNames[i++] = cursor.getString(cursor.getColumnIndexOrThrow("name"));
            }

            for (i = 0; i < indexNames.length; i++) {
                db.execSQL("DROP INDEX `" + indexNames[i] + "`");
            }
        }
        if (cursor != null)
            cursor.close();
    }
}
