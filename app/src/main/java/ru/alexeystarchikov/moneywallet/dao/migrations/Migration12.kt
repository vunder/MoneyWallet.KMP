package ru.alexeystarchikov.moneywallet.dao.migrations

import android.util.Log
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.*

/**
 * Change integer ids to uuid
 * Need to remove "primary id" column and replace it with "SyncId"
 */
object Migration12 {
    @JvmStatic
    val MIGRATION: Migration = object : Migration(11, 12) {
        override fun migrate(database: SupportSQLiteDatabase) {
            val masterInfo = database.getSqlInfo()
            //Removing triggers and indexes
            for (info in masterInfo) {
                database.execSQL("DROP ${info.type} IF EXISTS `${info.name}`")
            }

            //Step 1. Updating foreign keys
            updateForeignKeys(database)

            //Step 2. Updating primary keys
            updatePrimaryKeys(database)

            //Restoring indices and triggers
            for (info in masterInfo) {
                database.execSQL(info.sql)
            }
            Indices.createIndices(database)
            Triggers.createTriggers(database)

            database.updateDb(3, 0, 12)
        }
    }

    private fun updateForeignKeys(database: SupportSQLiteDatabase) {
        foreignKeyMigration(database, "Account", "CurrencyCurrencyID", "Currency", "CurrencyID")
        foreignKeyMigration(
            database,
            "AccountGroupPair",
            "ParentGroupAccountsGroupID",
            "AccountsGroup",
            "AccountsGroupID"
        )
        foreignKeyMigration(
            database,
            "AccountGroupPair",
            "AccountAccountID",
            "Account",
            "AccountID"
        )
        foreignKeyMigration(
            database,
            "BudgetAccount",
            "ParentBudgetBudgetID",
            "Budget",
            "BudgetID"
        )
        foreignKeyMigration(
            database,
            "BudgetAccount",
            "AccountAccountID",
            "Account",
            "AccountID"
        )
        foreignKeyMigration(
            database,
            "BudgetCategory",
            "ParentBudgetBudgetID",
            "Budget",
            "BudgetID"
        )
        foreignKeyMigration(
            database,
            "BudgetCategory",
            "CategoryCategoryID",
            "Category",
            "CategoryID"
        )
        foreignKeyMigration(
            database,
            "BudgetProject",
            "ParentBudgetBudgetID",
            "Budget",
            "BudgetID"
        )
        foreignKeyMigration(
            database,
            "BudgetProject",
            "ProjectProjectID",
            "Project",
            "ProjectID"
        )
        foreignKeyMigration(
            database,
            "BudgetReceiver",
            "ParentBudgetBudgetID",
            "Budget",
            "BudgetID"
        )
        foreignKeyMigration(
            database,
            "BudgetReceiver",
            "ReceiverReceiverID",
            "Receiver",
            "ReceiverID"
        )
        foreignKeyMigration(
            database,
            "Category",
            "ParentCategoryCategoryID",
            "Category",
            "CategoryID"
        )
        foreignKeyMigration(
            database,
            "CurrencyRate",
            "ParentCurrencyCurrencyID",
            "Currency",
            "CurrencyID"
        )
        // removing splits without transaction
        database.execSQL(
            "DELETE FROM HistoryScheduledSplit WHERE HistorySplitID IN (\n" +
                    "SELECT HistorySplitID FROM HistoryScheduledSplit \n" +
                    "LEFT JOIN `HistoryScheduledTransaction` ON `HistoryScheduledTransaction`.HistoryScheduleID=HistoryScheduledSplit.ParentTransactionHistoryScheduleID\n" +
                    "WHERE HistoryScheduledTransaction.HistoryScheduleID IS NULL)"
        )
        foreignKeyMigration(
            database,
            "HistoryScheduledSplit",
            "ParentTransactionHistoryScheduleID",
            "HistoryScheduledTransaction",
            "HistoryScheduleID"
        )
        foreignKeyMigration(
            database,
            "HistoryScheduledSplit",
            "CategoryCategoryID",
            "Category",
            "CategoryID"
        )
        foreignKeyMigration(
            database,
            "HistoryScheduledSplit",
            "ProjectProjectID",
            "Project",
            "ProjectID"
        )
        foreignKeyMigration(
            database,
            "HistoryScheduledTransaction",
            "ParentScheduledTransactionID",
            "ScheduledTransaction",
            "ScheduleID",
            true
        )
        foreignKeyMigration(
            database,
            "HistoryScheduledTransaction",
            "ReceiverReceiverID",
            "Receiver",
            "ReceiverID"
        )
        foreignKeyMigration(
            database,
            "HistoryScheduledTransaction",
            "AccountAccountID",
            "Account",
            "AccountID"
        )
        foreignKeyMigration(
            database,
            "HistoryScheduledTransaction",
            "CategoryCategoryID",
            "Category",
            "CategoryID"
        )
        foreignKeyMigration(
            database,
            "HistoryScheduledTransaction",
            "ProjectProjectID",
            "Project",
            "ProjectID"
        )
        foreignKeyMigration(
            database,
            "HistoryScheduledTransaction",
            "OtherTransactionHistoryScheduleID",
            "HistoryScheduledTransaction",
            "HistoryScheduleID"
        )
        foreignKeyMigration(
            database,
            "Project",
            "ParentProjectProjectID",
            "Project",
            "ProjectID"
        )
        // removing splits without transaction
        database.execSQL(
            "DELETE FROM ScheduledSplit WHERE SplitID IN (\n" +
                    "SELECT SplitID FROM ScheduledSplit \n" +
                    "LEFT JOIN ScheduledTransaction ON ScheduledTransaction.ScheduleID=ScheduledSplit.ParentTransactionScheduleID\n" +
                    "WHERE ScheduledTransaction.ScheduleID IS NULL)"
        )
        foreignKeyMigration(
            database,
            "ScheduledSplit",
            "ParentTransactionScheduleID",
            "ScheduledTransaction",
            "ScheduleID"
        )
        foreignKeyMigration(
            database,
            "ScheduledSplit",
            "CategoryCategoryID",
            "Category",
            "CategoryID"
        )
        foreignKeyMigration(
            database,
            "ScheduledSplit",
            "ProjectProjectID",
            "Project",
            "ProjectID"
        )
        foreignKeyMigration(
            database,
            "ScheduledTransaction",
            "ReceiverReceiverID",
            "Receiver",
            "ReceiverID"
        )
        foreignKeyMigration(
            database,
            "ScheduledTransaction",
            "AccountAccountID",
            "Account",
            "AccountID"
        )
        foreignKeyMigration(
            database,
            "ScheduledTransaction",
            "CategoryCategoryID",
            "Category",
            "CategoryID"
        )
        foreignKeyMigration(
            database,
            "ScheduledTransaction",
            "ProjectProjectID",
            "Project",
            "ProjectID"
        )
        foreignKeyMigration(
            database,
            "ScheduledTransaction",
            "OtherTransactionScheduleID",
            "ScheduledTransaction",
            "ScheduleID"
        )
        // removing splits without transaction
        database.execSQL(
            "DELETE FROM Split WHERE SplitID IN (\n" +
                    "SELECT SplitID FROM Split \n" +
                    "LEFT JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID\n" +
                    "WHERE `Transaction`.TransactionID IS NULL)"
        )
        foreignKeyMigration(
            database,
            "Split",
            "ParentTransactionTransactionID",
            "Transaction",
            "TransactionID"
        )
        foreignKeyMigration(
            database,
            "Split",
            "CategoryCategoryID",
            "Category",
            "CategoryID"
        )
        foreignKeyMigration(
            database,
            "Split",
            "ProjectProjectID",
            "Project",
            "ProjectID"
        )
        foreignKeyMigration(
            database,
            "TagTransaction",
            "TagId",
            "Tags",
            "Id"
        )
        foreignKeyMigration(
            database,
            "TagTransaction",
            "TransactionId",
            "Transaction",
            "TransactionID"
        )
        foreignKeyMigration(
            database,
            "Transaction",
            "ReceiverReceiverID",
            "Receiver",
            "ReceiverID"
        )
        foreignKeyMigration(
            database,
            "Transaction",
            "AccountAccountID",
            "Account",
            "AccountID"
        )
        foreignKeyMigration(
            database,
            "Transaction",
            "CategoryCategoryID",
            "Category",
            "CategoryID"
        )
        foreignKeyMigration(
            database,
            "Transaction",
            "ProjectProjectID",
            "Project",
            "ProjectID"
        )
        foreignKeyMigration(
            database,
            "Transaction",
            "OtherTransactionTransactionID",
            "Transaction",
            "TransactionID"
        )
        foreignKeyMigration(
            database,
            "TransactionImage",
            "ParentTransactionTransactionID",
            "Transaction",
            "TransactionID"
        )
        foreignKeyMigration(
            database,
            "TransactionLocation",
            "ParentTransactionTransactionID",
            "Transaction",
            "TransactionID"
        )

        //Removing temporary indices
        database.getSqlInfo()
            .forEach { info -> database.execSQL("DROP ${info.type} IF EXISTS `${info.name}`") }
    }

    private fun updatePrimaryKeys(database: SupportSQLiteDatabase) {
        primaryKeyMigration(database, "Account", "AccountID")
        primaryKeyMigration(database, "AccountGroupPair", "AccountGroupPairID")
        primaryKeyMigration(database, "AccountsGroup", "AccountsGroupID")
        primaryKeyMigration(database, "Budget", "BudgetID")
        primaryKeyMigration(database, "BudgetAccount", "BudgetAccountID")
        primaryKeyMigration(database, "BudgetCategory", "BudgetCategoryID")
        primaryKeyMigration(database, "BudgetProject", "BudgetProjectID")
        primaryKeyMigration(database, "BudgetReceiver", "BudgetReceiverID")
        primaryKeyMigration(database, "Category", "CategoryID")
        primaryKeyMigration(database, "Currency", "CurrencyID")
        primaryKeyMigration(database, "CurrencyRate", "RateID")
        primaryKeyMigration(database, "HistoryScheduledSplit", "HistorySplitID")
        primaryKeyMigration(database, "HistoryScheduledTransaction", "HistoryScheduleID")
        primaryKeyMigration(database, "Option", "OptionID")
        primaryKeyMigration(database, "Project", "ProjectID")
        primaryKeyMigration(database, "Receiver", "ReceiverID")
        primaryKeyMigration(database, "ScheduledSplit", "SplitID")
        primaryKeyMigration(database, "ScheduledTransaction", "ScheduleID")
        primaryKeyMigration(database, "Split", "SplitID")
        primaryKeyMigration(database, "Tags", "Id")
        primaryKeyMigration(database, "TagTransaction", "Id")
        primaryKeyMigration(database, "Transaction", "TransactionID")
        primaryKeyMigration(database, "TransactionImage", "TransactionImageID")
        primaryKeyMigration(database, "TransactionLocation", "TransactionLocationID")
    }

    private fun foreignKeyMigration(
        database: SupportSQLiteDatabase,
        secondaryTableName: String,
        secondaryColumn: String,
        primaryTableName: String,
        primaryColumn: String,
        setNullValues: Boolean = false
    ) {
        val timestamp = Date().time
        database.execSQL("CREATE INDEX IF NOT EXISTS `${primaryTableName}_${primaryColumn}` ON `$primaryTableName` ($primaryColumn)")
        database.execSQL("ALTER TABLE `$secondaryTableName` ADD COLUMN `ForeignId` TEXT")
        database.execSQL("UPDATE `$secondaryTableName` SET ForeignId=(SELECT SyncID FROM `$primaryTableName` WHERE `$primaryColumn`=`$secondaryColumn`)")
        if (setNullValues)
            database.execSQL("UPDATE `$secondaryTableName` SET ForeignId='00000000-0000-0000-0000-000000000000' WHERE ForeignId IS NULL")
        Log.d(
            "MIGRATION12",
            "Foreign key $secondaryTableName.$secondaryColumn [ForeignId] done in ${Date().time - timestamp}ms"
        )

        var createSQLQuery = database.getCreateSql(secondaryTableName)
        // updated type with string uuid
        createSQLQuery = createSQLQuery
            .replace("`$secondaryColumn` INTEGER", "`$secondaryColumn` TEXT")
            .replace("\"$secondaryColumn\" INTEGER", "`$secondaryColumn` TEXT")
            .replace("`ForeignId` TEXT,", "")

        val tableColumns = database.tableColumns(secondaryTableName)
            .filter { it.name != secondaryColumn }
            .map { it.name }
        val insertColumns = tableColumns
            .map { if (it == "ForeignId") secondaryColumn else it }
            .joinToString(",") { "`${it}`" }
        val selectColumns = tableColumns.joinToString(",") { "`${it}`" }
        database.execSQL("DROP TABLE IF EXISTS `${secondaryTableName}_tmp`")
        database.execSQL("ALTER TABLE `$secondaryTableName` RENAME TO `${secondaryTableName}_tmp`")
        database.execSQL(createSQLQuery)
        database.execSQL("INSERT INTO `$secondaryTableName` ($insertColumns) SELECT $selectColumns FROM `${secondaryTableName}_tmp`")
        database.execSQL("DROP TABLE IF EXISTS `${secondaryTableName}_tmp`")
        val duration = Date().time - timestamp
        Log.d(
            "MIGRATION12",
            "Foreign key $secondaryTableName.$secondaryColumn done in ${duration}ms"
        )
    }

    private fun primaryKeyMigration(
        database: SupportSQLiteDatabase,
        tableName: String,
        idColumn: String
    ) {
        val timestamp = Date().time
        var createSQLQuery = database.getCreateSql(tableName)
        createSQLQuery = createSQLQuery
            .replace("`$idColumn` INTEGER NOT NULL", "`$idColumn` TEXT NOT NULL")
            .replace("\"$idColumn\" INTEGER NOT NULL", "`$idColumn` TEXT NOT NULL")
            .replace("PRIMARY KEY(\"SyncId\")", "PRIMARY KEY(`$idColumn`)")

        val tableColumns =
            database.tableColumns(tableName).filter { it.name != idColumn }.map { it.name }
        val insertColumns = tableColumns
            .map { if (it == "SyncId") idColumn else it }
            .joinToString(",") { "`${it}`" }
        val selectColumns = tableColumns.joinToString(",") { "`${it}`" }
        database.execSQL("DROP TABLE IF EXISTS `${tableName}_tmp`")
        database.execSQL("ALTER TABLE `$tableName` RENAME TO `${tableName}_tmp`")
        database.execSQL(createSQLQuery)
        database.execSQL("INSERT INTO `$tableName` ($insertColumns) SELECT $selectColumns FROM `${tableName}_tmp`")
        database.execSQL("DROP TABLE IF EXISTS `${tableName}_tmp`")
        val duration = Date().time - timestamp
        Log.d("MIGRATION12", "Primary key $tableName.$idColumn done in ${duration}ms")
    }
}
