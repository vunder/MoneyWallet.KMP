package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Change tables primary key to "SyncId"
 * Add indices over "legacy Id" columns
 */
object Migration11 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(10, 11) {
        override fun doMigrate(connection: SQLiteConnection) {
            val masterInfo = connection.getSqlInfo()
            //Removing triggers and indexes
            for (info in masterInfo) {
                connection.execSQL("DROP ${info.type} IF EXISTS `${info.name}`")
            }

            action(connection, "Account")
            action(connection, "AccountGroupPair")
            action(connection, "AccountsGroup")
            action(connection, "Budget")
            action(connection, "BudgetAccount")
            action(connection, "BudgetCategory")
            action(connection, "BudgetProject")
            action(connection, "BudgetReceiver")
            action(connection, "Category")
            action(connection, "Currency")
            action(connection, "CurrencyRate")
            action(connection, "HistoryScheduledSplit")
            action(connection, "HistoryScheduledTransaction")
            action(connection, "Option")
            action(connection, "Project")
            action(connection, "Receiver")
            action(connection, "ScheduledSplit")
            action(connection, "ScheduledTransaction")
            action(connection, "Split")
            action(connection, "Tags")
            action(connection, "TagTransaction")
            action(connection, "Transaction")
            action(connection, "TransactionImage")
            action(connection, "TransactionLocation")

            //Restoring indices and triggers
            for (info in masterInfo) {
                val sql = if (info.type == "index" && !info.sql.contains("IF NOT EXISTS"))
                    info.sql.replace("CREATE INDEX", "CREATE INDEX IF NOT EXISTS")
                else
                    info.sql
                connection.execSQL(sql)
            }
            createIndices(connection)
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(2, 28, 11)
        }

        private fun createIndices(db: SQLiteConnection) {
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
            db.execSQL("CREATE INDEX IF NOT EXISTS `TagsIdIndex` ON `Tags` (Id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionIdIndex` ON `TagTransaction` (Id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionIdIndex` ON `Transaction` (TransactionID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionImageIdIndex` ON `TransactionImage` (TransactionImageID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionLocationIdIndex` ON `TransactionLocation` (TransactionLocationID)")
        }
    }

    fun action(database: SQLiteConnection, tableName: String) {
        val primaryKey = database.tableColumns(tableName)
            .firstOrNull { it.isPK }
            ?.name
        var createSQLQuery = database.getCreateSql(tableName)
        createSQLQuery = createSQLQuery
            .replace(" PRIMARY KEY ASC autoincrement", "")
            .replace(" PRIMARY KEY ASC AUTOINCREMENT", "")
            .replace(" PRIMARY KEY AUTOINCREMENT", "")
        if (!createSQLQuery.contains("PRIMARY KEY(\"SyncId\")")) {
            createSQLQuery = createSQLQuery.substring(0, createSQLQuery.lastIndexOf(")")) +
                    ", PRIMARY KEY(\"SyncId\"))"
        }

//        val maxRowId =
//            database.query("SELECT seq FROM sqlite_sequence WHERE name=?", arrayOf(tableName))
//                .use { cursor ->
//                    cursor.moveToNext()
//                    cursor.getInt(0)
//                }
        val columns = database.tableColumns(tableName).joinToString(",") { "`${it.name}`" }
        database.execSQL("DROP TABLE IF EXISTS `${tableName}_tmp`")
        database.execSQL("ALTER TABLE `${tableName}` RENAME TO `${tableName}_tmp`")
        database.execSQL("UPDATE `${tableName}_tmp` SET SyncId=upper(SyncId)")
        database.execSQL("UPDATE `${tableName}_tmp` SET SyncId=(select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID)) WHERE SyncId IN (SELECT SyncId FROM `${tableName}_tmp` GROUP BY SyncId HAVING COUNT(*)>1)")
        database.execSQL(createSQLQuery)
        database.execSQL("INSERT INTO `${tableName}` (${columns}) SELECT $columns FROM `${tableName}_tmp`")
        database.execSQL("DROP TABLE IF EXISTS `${tableName}_tmp`")
//        database.execSQL(
//            "UPDATE sqlite_sequence SET seq=? WHERE name=?",
//            arrayOf(maxRowId, tableName)
//        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `${tableName}IdIndex` ON `$tableName` (`$primaryKey`)")
    }
}
