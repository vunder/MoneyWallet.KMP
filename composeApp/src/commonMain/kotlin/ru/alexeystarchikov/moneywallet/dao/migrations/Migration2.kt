package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Migration to make database has the same structure as on Windows because of some NULLABLE columns
 * mismatch
 */
object Migration2 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(1, 2) {
        override fun doMigrate(connection: SQLiteConnection) {
            //Getting sequences
            val seqs = connection.getSequences()
            val masterInfo = connection.getSqlInfo()
            //Removing triggers and indexes
            for (info in masterInfo) {
                connection.execSQL("DROP ${info.type} IF EXISTS `${info.name}`")
            }
            connection.recreateTable(
                "BudgetProject",
                "CREATE TABLE `BudgetProject` (`BudgetProjectID` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `ParentBudgetBudgetID` INTEGER NOT NULL, `ProjectProjectID` INTEGER NULL )"
            )
            connection.recreateTable(
                "BudgetReceiver",
                "CREATE TABLE `BudgetReceiver`(`BudgetReceiverID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentBudgetBudgetID` INTEGER NOT NULL ,`ReceiverReceiverID` INTEGER NULL )"
            )
            connection.recreateTable(
                "Budget",
                "CREATE TABLE `Budget`(`BudgetID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Type` INTEGER NOT NULL ,`AmountLimit` REAL NOT NULL ,`Balance` REAL NULL ,`BalanceLastUpdate` TEXT ,`StartDate` INTEGER NULL ,`EndDate` INTEGER NULL )"
            )
            connection.recreateTable(
                "Account",
                "CREATE TABLE `Account`(`AccountID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Type` INTEGER NOT NULL ,`CurrencyCurrencyID` INTEGER NOT NULL ,`Description` TEXT ,`IsOpen` INTEGER NOT NULL ,`Image` BLOB NULL ,`AdditionalInfo` TEXT ,`Balance` REAL NULL ,`ConsiderBalance` INTEGER NOT NULL )"
            )
            connection.recreateTable(
                "AccountsGroup",
                "CREATE TABLE `AccountsGroup`(`AccountsGroupID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL )"
            )
            connection.recreateTable(
                "Category",
                "CREATE TABLE `Category`(`ParentCategoryCategoryID` INTEGER NULL ,`CategoryID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`FullName` TEXT ,`IsIncome` INTEGER NOT NULL ,`Description` TEXT )"
            )
            connection.recreateTable(
                "Currency",
                "CREATE TABLE `Currency`(`CurrencyID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`ISOCode` TEXT NOT NULL ,`Suffix` TEXT ,`IsPrefix` INTEGER NOT NULL ,`Digits` INTEGER NOT NULL ,`IsMain` INTEGER NOT NULL )"
            )
            connection.recreateTable(
                "CurrencyRate",
                "CREATE TABLE `CurrencyRate`(`RateID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentCurrencyCurrencyID` INTEGER ,`Date` TEXT ,`Rate` REAL )"
            )
            connection.recreateTable(
                "HistoryScheduledSplit",
                "CREATE TABLE `HistoryScheduledSplit`(`HistorySplitID` INTEGER PRIMARY KEY ASC AUTOINCREMENT NOT NULL ,`ParentTransactionHistoryScheduleID` INTEGER NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`Memo` TEXT ,`Amount` REAL NOT NULL )"
            )
            connection.execSQL("UPDATE HistoryScheduledTransaction SET IsConfirmed=0 WHERE IsConfirmed IS NULL")
            connection.recreateTable(
                "HistoryScheduledTransaction",
                "CREATE TABLE `HistoryScheduledTransaction`(`HistoryScheduleID` INTEGER PRIMARY KEY ASC AUTOINCREMENT NOT NULL ,`EditMode` INTEGER NOT NULL ,`ParentScheduledTransactionID` INTEGER NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT  ,`Memo` TEXT  ,`Contact` TEXT  ,`OtherTransactionHistoryScheduleID` INTEGER NULL ,`Type` INTEGER NOT NULL ,`RepeatPeriod` INTEGER NULL ,`RepeatCount` INTEGER NULL ,`NextPayDate` TEXT NOT NULL ,`PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL ,`ExecuteAutomatically` INTEGER NOT NULL , `ProcessingDate` TEXT, `GenerateNumber` INTEGER NOT NULL DEFAULT(0))"
            )
            connection.recreateTable(
                "Option",
                "CREATE TABLE `Option`(`OptionID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Value` TEXT )"
            )
            connection.recreateTable(
                "Project",
                "CREATE TABLE `Project`(`ParentProjectProjectID` INTEGER NULL ,`ProjectID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`FullName` TEXT  ,`Description` TEXT  )"
            )
            connection.recreateTable(
                "Receiver",
                "CREATE TABLE `Receiver`(`ReceiverID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Description` TEXT  )"
            )
            connection.recreateTable(
                "ScheduledSplit",
                "CREATE TABLE `ScheduledSplit`(`ParentTransactionScheduleID` INTEGER NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`SplitID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Memo` TEXT  ,`Amount` REAL NOT NULL )"
            )
            connection.recreateTable(
                "ScheduledTransaction",
                "CREATE TABLE `ScheduledTransaction`(`ScheduleID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT  ,`Memo` TEXT  ,`Contact` TEXT  ,`OtherTransactionScheduleID` INTEGER NULL ,`Type` INTEGER NOT NULL ,`RepeatPeriod` INTEGER NULL ,`RepeatCount` INTEGER ull ,`NextPayDate` TEXT NOT NULL ,`PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL , `ExecuteAutomatically` INTEGER NOT NULL DEFAULT(0), `GenerateNumber` INTEGER NOT NULL DEFAULT(0))"
            )
            connection.recreateTable(
                "Split",
                "CREATE TABLE `Split`(`SplitID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentTransactionTransactionID` INTEGER NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`Memo` TEXT  ,`Amount` REAL NOT NULL )"
            )
            connection.recreateTable(
                "Transaction",
                "CREATE TABLE `Transaction`(`TransactionID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT  ,`Memo` TEXT  ,`Contact` TEXT  ,`OtherTransactionTransactionID` INTEGER NULL )"
            )
            connection.recreateTable(
                "TransactionLocation",
                "CREATE TABLE `TransactionLocation`(`TransactionLocationID` INTEGER PRIMARY KEY ASC AUTOINCREMENT NOT NULL ,`ParentTransactionTransactionID` INTEGER NOT NULL ,`Latitude` REAL NOT NULL ,`Longitude` REAL NOT NULL ,`Altitude` REAL NULL ,`Accuracy` REAL NOT NULL ,`AltitudeAccuracy` REAL NULL , `Source` INTEGER DEFAULT(0))"
            )
            connection.recreateTable(
                "TransactionImage",
                "CREATE TABLE `TransactionImage`(`TransactionImageID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentTransactionTransactionID` INTEGER NOT NULL ,`Image` BLOB NULL , `Note` TEXT )"
            )
            connection.recreateTable(
                "Version",
                "CREATE TABLE `Version`(`VersionID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Date` TEXT NOT NULL ,`VersionMajor` INTEGER NOT NULL ,`VersionMinor` INTEGER NOT NULL )"
            )

            //Restoring sequences
            for (seq in seqs) {
                connection.prepare("SELECT * FROM sqlite_sequence WHERE name=?").use { cursor ->
                    cursor.bindText(1, seq.name)
                    if (cursor.step())
                        connection.prepare("UPDATE sqlite_sequence SET seq=? WHERE name=?").use {
                            it.bindInt(1, seq.seq)
                            it.bindText(1, seq.name)
                            it.step()
                        }
                    else
                        connection.prepare("INSERT INTO sqlite_sequence (name, seq) VALUES (?, ?)")
                            .use {
                                it.bindText(1, seq.name)
                                it.bindInt(1, seq.seq)
                                it.step()
                            }
                }
            }
            //Restoring indices and triggers
            for (info in masterInfo) {
                connection.execSQL(info.sql)
            }
        }
    }
}
