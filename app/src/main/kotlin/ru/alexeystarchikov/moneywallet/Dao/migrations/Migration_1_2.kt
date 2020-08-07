package ru.alexeystarchikov.moneywallet.Dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.*

/**
 * Migration to make database has the same structure as on Windows because of some NULLABLE columns
 * mismatch
 */
object Migration_1_2 {
    @JvmStatic
    val MIGRATION: Migration = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            //Getting sequences
            val seqs = getSequences(database)
            val masterInfo = getSqlInfo(database)
            //Removing triggers and indexes
            for (info in masterInfo) {
                database.execSQL("DROP " + info.type + " IF EXISTS `" + info.name + "`")
            }
            recreateTable(database, "BudgetProject", "CREATE TABLE `BudgetProject` (`BudgetProjectID` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `ParentBudgetBudgetID` INTEGER NOT NULL, `ProjectProjectID` INTEGER NULL )")
            recreateTable(database, "BudgetReceiver", "CREATE TABLE `BudgetReceiver`(`BudgetReceiverID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentBudgetBudgetID` INTEGER NOT NULL ,`ReceiverReceiverID` INTEGER NULL )")
            recreateTable(database, "Budget", "CREATE TABLE `Budget`(`BudgetID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Type` INTEGER NOT NULL ,`AmountLimit` REAL NOT NULL ,`Balance` REAL NULL ,`BalanceLastUpdate` TEXT NULL ,`StartDate` INTEGER NULL ,`EndDate` INTEGER NULL )")
            recreateTable(database, "Account", "CREATE TABLE `Account`(`AccountID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Type` INTEGER NOT NULL ,`CurrencyCurrencyID` INTEGER NOT NULL ,`Description` TEXT NULL ,`IsOpen` INTEGER NOT NULL ,`Image` BLOB NULL ,`AdditionalInfo` TEXT NULL ,`Balance` REAL NULL ,`ConsiderBalance` INTEGER NOT NULL )")
            recreateTable(database, "AccountsGroup", "CREATE TABLE `AccountsGroup`(`AccountsGroupID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL )")
            recreateTable(database, "Category", "CREATE TABLE `Category`(`ParentCategoryCategoryID` INTEGER NULL ,`CategoryID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`FullName` TEXT NULL ,`IsIncome` INTEGER NOT NULL ,`Description` TEXT NULL )")
            recreateTable(database, "Currency", "CREATE TABLE `Currency`(`CurrencyID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`ISOCode` TEXT NOT NULL ,`Suffix` TEXT NULL ,`IsPrefix` INTEGER NOT NULL ,`Digits` INTEGER NOT NULL ,`IsMain` INTEGER NOT NULL )")
            recreateTable(database, "CurrencyRate", "CREATE TABLE `CurrencyRate`(`RateID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentCurrencyCurrencyID` INTEGER ,`Date` TEXT ,`Rate` REAL )")
            recreateTable(database, "HistoryScheduledSplit", "CREATE TABLE `HistoryScheduledSplit`(`HistorySplitID` INTEGER PRIMARY KEY ASC AUTOINCREMENT NOT NULL ,`ParentTransactionHistoryScheduleID` INTEGER NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`Memo` TEXT NULL ,`Amount` REAL NOT NULL )")
            database.execSQL("UPDATE HistoryScheduledTransaction SET IsConfirmed=0 WHERE IsConfirmed IS NULL")
            recreateTable(database, "HistoryScheduledTransaction", "CREATE TABLE `HistoryScheduledTransaction`(`HistoryScheduleID` INTEGER PRIMARY KEY ASC AUTOINCREMENT NOT NULL ,`EditMode` INTEGER NOT NULL ,`ParentScheduledTransactionID` INTEGER NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT NULL ,`Memo` TEXT NULL ,`Contact` TEXT NULL ,`OtherTransactionHistoryScheduleID` INTEGER NULL ,`Type` INTEGER NOT NULL ,`RepeatPeriod` INTEGER NULL ,`RepeatCount` INTEGER NULL ,`NextPayDate` TEXT NOT NULL ,`PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL ,`ExecuteAutomatically` INTEGER NOT NULL , `ProcessingDate` TEXT, `GenerateNumber` INTEGER NOT NULL DEFAULT(0))")
            recreateTable(database, "Option", "CREATE TABLE `Option`(`OptionID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Value` TEXT NULL )")
            recreateTable(database, "Project", "CREATE TABLE `Project`(`ParentProjectProjectID` INTEGER NULL ,`ProjectID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`FullName` TEXT NULL ,`Description` TEXT NULL )")
            recreateTable(database, "Receiver", "CREATE TABLE `Receiver`(`ReceiverID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Description` TEXT NULL )")
            recreateTable(database, "ScheduledSplit", "CREATE TABLE `ScheduledSplit`(`ParentTransactionScheduleID` INTEGER NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`SplitID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Memo` TEXT NULL ,`Amount` REAL NOT NULL )")
            recreateTable(database, "ScheduledTransaction", "CREATE TABLE `ScheduledTransaction`(`ScheduleID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT NULL ,`Memo` TEXT NULL ,`Contact` TEXT NULL ,`OtherTransactionScheduleID` INTEGER NULL ,`Type` INTEGER NOT NULL ,`RepeatPeriod` INTEGER NULL ,`RepeatCount` INTEGER ull ,`NextPayDate` TEXT NOT NULL ,`PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL , `ExecuteAutomatically` INTEGER NOT NULL DEFAULT(0), `GenerateNumber` INTEGER NOT NULL DEFAULT(0))")
            recreateTable(database, "Split", "CREATE TABLE `Split`(`SplitID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentTransactionTransactionID` INTEGER NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`Memo` TEXT NULL ,`Amount` REAL NOT NULL )")
            recreateTable(database, "Transaction", "CREATE TABLE `Transaction`(`TransactionID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT NULL ,`Memo` TEXT NULL ,`Contact` TEXT NULL ,`OtherTransactionTransactionID` INTEGER NULL )")
            recreateTable(database, "TransactionLocation", "CREATE TABLE `TransactionLocation`(`TransactionLocationID` INTEGER PRIMARY KEY ASC AUTOINCREMENT NOT NULL ,`ParentTransactionTransactionID` INTEGER NOT NULL ,`Latitude` REAL NOT NULL ,`Longitude` REAL NOT NULL ,`Altitude` REAL NULL ,`Accuracy` REAL NOT NULL ,`AltitudeAccuracy` REAL NULL , `Source` INTEGER DEFAULT(0))")
            recreateTable(database, "TransactionImage", "CREATE TABLE `TransactionImage`(`TransactionImageID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentTransactionTransactionID` INTEGER NOT NULL ,`Image` BLOB NULL , `Note` TEXT NULL)")
            recreateTable(database, "Version", "CREATE TABLE `Version`(`VersionID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Date` TEXT NOT NULL ,`VersionMajor` INTEGER NOT NULL ,`VersionMinor` INTEGER NOT NULL )")

            //Restoring sequences
            for (seq in seqs) {
                database.query("SELECT * FROM sqlite_sequence WHERE name=?", arrayOf<Any?>(seq.name)).use { cursor -> if (cursor.moveToNext()) database.execSQL("UPDATE sqlite_sequence SET seq=? WHERE name=?", arrayOf(seq.seq, seq.name)) else database.execSQL("INSERT INTO sqlite_sequence (name, seq) VALUES (?, ?)", arrayOf(seq.name, seq.seq)) }
            }
            //Restoring indices and triggers
            for (info in masterInfo) {
                database.execSQL(info.sql)
            }
        }

        private fun recreateTable(database: SupportSQLiteDatabase, tableName: String, createSql: String) {
            if (!createSql.contains(tableName)) {
//                throw new Exception("\"" + tableName + "\" does not exist in SQL statement \"" + createSql + "\"");
                return
            }
            database.execSQL(createSql.replace("`$tableName`", "`${tableName}_tmp`"))
            val cols = ArrayList<String>()
            database.query("pragma table_info('$tableName')").use { cursor ->
                while (cursor.moveToNext()) {
                    cols.add(cursor.getString(1))
                }
            }
            val columns: String = cols.joinToString(",")
            database.execSQL(String.format("INSERT INTO `%s_tmp` (%s) SELECT %s FROM `%s`", tableName, columns, columns, tableName))
            database.execSQL(String.format("DROP TABLE `%s`", tableName))
            database.execSQL(String.format("ALTER TABLE `%s_tmp` RENAME TO `%s`", tableName, tableName))
        }

        private fun getSequences(database: SupportSQLiteDatabase): List<Sequence> {
            val result = ArrayList<Sequence>()
            database.query("select * from sqlite_sequence").use { cursor ->
                while (cursor.moveToNext()) {
                    val s = Sequence(
                            name = cursor.getString(0),
                            seq = cursor.getInt(1)
                    )
                    result.add(s)
                }
            }
            return result
        }

        private fun getSqlInfo(database: SupportSQLiteDatabase): List<SqlInfo> {
            val result = ArrayList<SqlInfo>()
            database.query("SELECT type, name, tbl_name, sql FROM sqlite_master WHERE type='trigger' OR type='index'").use { cursor ->
                while (cursor.moveToNext()) {
                    val s = SqlInfo(
                            type = cursor.getString(0),
                            name = cursor.getString(1),
                            tableName = cursor.getString(2),
                            sql = cursor.getString(3)
                    )
                    result.add(s)
                }
            }
            return result
        }

        inner class Sequence(
                var name: String,
                var seq: Int
        )

        inner class SqlInfo(
                var type: String,
                var name: String,
                var tableName: String,
                var sql: String
        )
    }
}