package ru.alexeystarchikov.moneywallet.Dao.migrations;

import android.database.Cursor;

import androidx.annotation.NonNull;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * Migration to make database has the same structure as on Windows because of some NULLABLE columns
 * mismatch
 */
public final class Migration_1_2 {
    public static final Migration MIGRATION = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            //Getting sequences
            List<Sequence> seqs = getSequences(database);
            //Removing triggers and indexes
            Triggers.deleteAllTriggers(database);
            Indices.deleteAllIndices(database);

            migrateBudgetProject(database);
            migrateBudgetReceiver(database);
            migrateBudget(database);
            migrateAccount(database);
            migrateAccountGroup(database);
            migrateCategory(database);
            migrateCurrency(database);
            migrateCurrencyRate(database);
            migrateHistoryScheduledSplit(database);
            migrateHistoryScheduledTransaction(database);
            migrateOption(database);
            migrateProject(database);
            migrateReceiver(database);
            migrateScheduledSplit(database);
            migrateScheduledTransaction(database);
            migrateSplit(database);
            migrateTransaction(database);
            migrateTransactionImage(database);
            migrateTransactionLocation(database);
            migrateVersion(database);
            //Restoring sequences
            for (Sequence seq: seqs) {
                database.execSQL("update sqlite_sequence set seq=" + seq.seq + " where name='" + seq.name + "'");
            }

            Triggers.createTriggers(database);
            Indices.createIndices(database);
        }

        private void migrateBudgetProject(@NonNull SupportSQLiteDatabase database) {
            //Getting current type for BudgetProject
            String sql = getTableSql(database, "BudgetProject");
            if (sql.contains("`ProjectProjectID` INTEGER NOT NULL")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `BudgetProject_tmp` (`BudgetProjectID` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `ParentBudgetBudgetID` INTEGER NOT NULL, `ProjectProjectID` INTEGER NULL )");
                database.execSQL("INSERT INTO `BudgetProject_tmp` SELECT * FROM `BudgetProject`");
                database.execSQL("DROP TABLE `BudgetProject`");
                database.execSQL("ALTER TABLE `BudgetProject_tmp` RENAME TO `BudgetProject`");
            }
        }

        private void migrateBudgetReceiver(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "BudgetReceiver");
            if (sql.contains("`ReceiverReceiverID` INTEGER NOT NULL")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `BudgetReceiver_tmp`(`BudgetReceiverID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentBudgetBudgetID` INTEGER NOT NULL ,`ReceiverReceiverID` INTEGER NULL )");
                database.execSQL("INSERT INTO `BudgetReceiver_tmp` SELECT * FROM `BudgetReceiver`");
                database.execSQL("DROP TABLE `BudgetReceiver`");
                database.execSQL("ALTER TABLE `BudgetReceiver_tmp` RENAME TO `BudgetReceiver`");
            }
        }

        private void migrateBudget(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "Budget");
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Budget_tmp`(`BudgetID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Type` INTEGER NOT NULL ,`AmountLimit` REAL NOT NULL ,`Balance` REAL NULL ,`BalanceLastUpdate` TEXT NULL ,`StartDate` INTEGER NULL ,`EndDate` INTEGER NULL )");
                database.execSQL("INSERT INTO `Budget_tmp` SELECT * FROM `Budget`");
                database.execSQL("DROP TABLE `Budget`");
                database.execSQL("ALTER TABLE `Budget_tmp` RENAME TO `Budget`");
            }
        }

        private void migrateAccount(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "Account");
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Account_tmp`(`AccountID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Type` INTEGER NOT NULL ,`CurrencyCurrencyID` INTEGER NOT NULL ,`Description` TEXT NULL ,`IsOpen` INTEGER NOT NULL ,`Image` BLOB NULL ,`AdditionalInfo` TEXT NULL ,`Balance` REAL NULL ,`ConsiderBalance` INTEGER NOT NULL )");
                database.execSQL("INSERT INTO `Account_tmp` SELECT * FROM `Account`");
                database.execSQL("DROP TABLE `Account`");
                database.execSQL("ALTER TABLE `Account_tmp` RENAME TO `Account`");
            }
        }

        private void migrateAccountGroup(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "AccountsGroup");
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `AccountsGroup_tmp`(`AccountsGroupID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL )");
                database.execSQL("INSERT INTO `AccountsGroup_tmp` SELECT * FROM `AccountsGroup`");
                database.execSQL("DROP TABLE `AccountsGroup`");
                database.execSQL("ALTER TABLE `AccountsGroup_tmp` RENAME TO `AccountsGroup`");
            }
        }

        private void migrateCategory(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "Category");
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Category_tmp`(`ParentCategoryCategoryID` INTEGER NULL ,`CategoryID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`FullName` TEXT NULL ,`IsIncome` INTEGER NOT NULL ,`Description` TEXT NULL )");
                database.execSQL("INSERT INTO `Category_tmp` SELECT * FROM `Category`");
                database.execSQL("DROP TABLE `Category`");
                database.execSQL("ALTER TABLE `Category_tmp` RENAME TO `Category`");
            }
        }

        private void migrateCurrency(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "Currency");
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Currency_tmp`(`CurrencyID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`ISOCode` TEXT NOT NULL ,`Suffix` TEXT NULL ,`IsPrefix` INTEGER NOT NULL ,`Digits` INTEGER NOT NULL ,`IsMain` INTEGER NOT NULL )");
                database.execSQL("INSERT INTO `Currency_tmp` SELECT * FROM `Currency`");
                database.execSQL("DROP TABLE `Currency`");
                database.execSQL("ALTER TABLE `Currency_tmp` RENAME TO `Currency`");
            }
        }

        private void migrateCurrencyRate(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "CurrencyRate");
            if (sql.contains(" DATETIME")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `CurrencyRate_tmp`(`RateID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentCurrencyCurrencyID` INTEGER ,`Date` TEXT ,`Rate` REAL )");
                database.execSQL("INSERT INTO `CurrencyRate_tmp` SELECT * FROM `CurrencyRate`");
                database.execSQL("DROP TABLE `CurrencyRate`");
                database.execSQL("ALTER TABLE `CurrencyRate_tmp` RENAME TO `CurrencyRate`");
            }
        }

        private void migrateHistoryScheduledSplit(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "HistoryScheduledSplit");
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `HistoryScheduledSplit_tmp`(`HistorySplitID` INTEGER PRIMARY KEY ASC AUTOINCREMENT NOT NULL ,`ParentTransactionHistoryScheduleID` INTEGER NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`Memo` TEXT NULL ,`Amount` REAL NOT NULL )");
                database.execSQL("INSERT INTO `HistoryScheduledSplit_tmp` SELECT * FROM `HistoryScheduledSplit`");
                database.execSQL("DROP TABLE `HistoryScheduledSplit`");
                database.execSQL("ALTER TABLE `HistoryScheduledSplit_tmp` RENAME TO `HistoryScheduledSplit`");
            }
        }

        private void migrateHistoryScheduledTransaction(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "HistoryScheduledTransaction");
            if (sql.contains(" DATETIME")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `HistoryScheduledTransaction_tmp`(`HistoryScheduleID` INTEGER PRIMARY KEY ASC AUTOINCREMENT NOT NULL ,`EditMode` INTEGER NOT NULL ,`ParentScheduledTransactionID` INTEGER NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT NULL ,`Memo` TEXT NULL ,`Contact` TEXT NULL ,`OtherTransactionHistoryScheduleID` INTEGER NULL ,`Type` INTEGER NOT NULL ,`RepeatPeriod` INTEGER NULL ,`RepeatCount` INTEGER NULL ,`NextPayDate` TEXT NOT NULL ,`PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL ,`ExecuteAutomatically` INTEGER NOT NULL , `ProcessingDate` TEXT, `GenerateNumber` INTEGER NOT NULL DEFAULT(0))");
                database.execSQL("INSERT INTO `HistoryScheduledTransaction_tmp` SELECT * FROM `HistoryScheduledTransaction`");
                database.execSQL("DROP TABLE `HistoryScheduledTransaction`");
                database.execSQL("ALTER TABLE `HistoryScheduledTransaction_tmp` RENAME TO `HistoryScheduledTransaction`");
            }
        }

        private void migrateOption(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "Option");
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Option_tmp`(`OptionID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Value` TEXT NULL )");
                database.execSQL("INSERT INTO `Option_tmp` SELECT * FROM `Option`");
                database.execSQL("DROP TABLE `Option`");
                database.execSQL("ALTER TABLE `Option_tmp` RENAME TO `Option`");
            }
        }

        private void migrateProject(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "Project");
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Project_tmp`(`ParentProjectProjectID` INTEGER NULL ,`ProjectID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`FullName` TEXT NULL ,`Description` TEXT NULL )");
                database.execSQL("INSERT INTO `Project_tmp` SELECT * FROM `Project`");
                database.execSQL("DROP TABLE `Project`");
                database.execSQL("ALTER TABLE `Project_tmp` RENAME TO `Project`");
            }
        }

        private void migrateReceiver(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "Receiver");
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Receiver_tmp`(`ReceiverID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Description` TEXT NULL )");
                database.execSQL("INSERT INTO `Receiver_tmp` SELECT * FROM `Receiver`");
                database.execSQL("DROP TABLE `Receiver`");
                database.execSQL("ALTER TABLE `Receiver_tmp` RENAME TO `Receiver`");
            }
        }

        private void migrateScheduledSplit(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "ScheduledSplit");
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `ScheduledSplit_tmp`(`ParentTransactionScheduleID` INTEGER NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`SplitID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Memo` TEXT NULL ,`Amount` REAL NOT NULL )");
                database.execSQL("INSERT INTO `ScheduledSplit_tmp` SELECT * FROM `ScheduledSplit`");
                database.execSQL("DROP TABLE `ScheduledSplit`");
                database.execSQL("ALTER TABLE `ScheduledSplit_tmp` RENAME TO `ScheduledSplit`");
            }
        }

        private void migrateScheduledTransaction(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "ScheduledTransaction");
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `ScheduledTransaction_tmp`(`ScheduleID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT NULL ,`Memo` TEXT NULL ,`Contact` TEXT NULL ,`OtherTransactionScheduleID` INTEGER NULL ,`Type` INTEGER NOT NULL ,`RepeatPeriod` INTEGER NULL ,`RepeatCount` INTEGER ull ,`NextPayDate` TEXT NOT NULL ,`PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL , `ExecuteAutomatically` INTEGER NOT NULL DEFAULT(0), `GenerateNumber` INTEGER NOT NULL DEFAULT(0))");
                database.execSQL("INSERT INTO `ScheduledTransaction_tmp` SELECT * FROM `ScheduledTransaction`");
                database.execSQL("DROP TABLE `ScheduledTransaction`");
                database.execSQL("ALTER TABLE `ScheduledTransaction_tmp` RENAME TO `ScheduledTransaction`");
            }
        }

        private void migrateSplit(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "Split");
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Split_tmp`(`SplitID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentTransactionTransactionID` INTEGER NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`Memo` TEXT NULL ,`Amount` REAL NOT NULL )");
                database.execSQL("INSERT INTO `Split_tmp` SELECT * FROM `Split`");
                database.execSQL("DROP TABLE `Split`");
                database.execSQL("ALTER TABLE `Split_tmp` RENAME TO `Split`");
            }
        }

        private void migrateTransaction(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "Transaction");
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Transaction_tmp`(`TransactionID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT NULL ,`Memo` TEXT NULL ,`Contact` TEXT NULL ,`OtherTransactionTransactionID` INTEGER NULL )");
                database.execSQL("INSERT INTO `Transaction_tmp` SELECT * FROM `Transaction`");
                database.execSQL("DROP TABLE `Transaction`");
                database.execSQL("ALTER TABLE `Transaction_tmp` RENAME TO `Transaction`");
            }
        }

        private void migrateTransactionImage(@NonNull SupportSQLiteDatabase database) {
            //Need to copy all data to change column type
            database.execSQL("CREATE TABLE `TransactionImage_tmp`(`TransactionImageID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentTransactionTransactionID` INTEGER NOT NULL ,`Image` BLOB NULL , `Note` TEXT NULL)");
            database.execSQL("INSERT INTO `TransactionImage_tmp` SELECT * FROM `TransactionImage`");
            database.execSQL("DROP TABLE `TransactionImage`");
            database.execSQL("ALTER TABLE `TransactionImage_tmp` RENAME TO `TransactionImage`");
        }

        private void migrateTransactionLocation(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "TransactionLocation");
            if (sql.contains(" FLOAT")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `TransactionLocation_tmp`(`TransactionLocationID` INTEGER PRIMARY KEY ASC AUTOINCREMENT NOT NULL ,`ParentTransactionTransactionID` INTEGER NOT NULL ,`Latitude` REAL NOT NULL ,`Longitude` REAL NOT NULL ,`Altitude` REAL NULL ,`Accuracy` REAL NOT NULL ,`AltitudeAccuracy` REAL NULL , `Source` INTEGER DEFAULT(0))");
                database.execSQL("INSERT INTO `TransactionLocation_tmp` SELECT * FROM `TransactionLocation`");
                database.execSQL("DROP TABLE `TransactionLocation`");
                database.execSQL("ALTER TABLE `TransactionLocation_tmp` RENAME TO `TransactionLocation`");
            }
        }

        private void migrateVersion(@NonNull SupportSQLiteDatabase database) {
            //Getting current type
            String sql = getTableSql(database, "Version");
            if (sql.contains(" DATETIME")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Version_tmp`(`VersionID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Date` TEXT NOT NULL ,`VersionMajor` INTEGER NOT NULL ,`VersionMinor` INTEGER NOT NULL )");
                database.execSQL("INSERT INTO `Version_tmp` SELECT * FROM `Version`");
                database.execSQL("DROP TABLE `Version`");
                database.execSQL("ALTER TABLE `Version_tmp` RENAME TO `Version`");
            }
        }


        private String getTableSql(@NonNull SupportSQLiteDatabase database, String tableName) {
            Cursor cursor = database.query("select sql from sqlite_master where name='" + tableName + "'");
            cursor.moveToNext();
            String sql = cursor.getString(0);
            cursor.close();

            return sql;
        }

        private List<Sequence> getSequences(@NonNull SupportSQLiteDatabase database) {
            List<Sequence> result = new ArrayList<>();
            Cursor cursor = database.query("select * from sqlite_sequence");
            while (cursor.moveToNext()) {
                Sequence s = new Sequence();
                s.name = cursor.getString(0);
                s.seq = cursor.getInt(1);
                result.add(s);
            }
            cursor.close();

            return result;
        }

        class Sequence {
            String name;
            int seq;
        }
    };
}
