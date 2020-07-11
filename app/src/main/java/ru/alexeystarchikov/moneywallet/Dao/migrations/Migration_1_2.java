package ru.alexeystarchikov.moneywallet.Dao.migrations;

import android.database.Cursor;
import android.text.TextUtils;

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
            List<SqlInfo> masterInfo = getSqlInfo(database);
            //Removing triggers and indexes
            for (SqlInfo info : masterInfo) {
                database.execSQL("DROP " + info.type.toUpperCase() + " IF EXISTS `" + info.name + "`");
            }

            recreateTable(database, "BudgetProject", "CREATE TABLE `BudgetProject` (`BudgetProjectID` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `ParentBudgetBudgetID` INTEGER NOT NULL, `ProjectProjectID` INTEGER NULL )");
            recreateTable(database, "BudgetReceiver", "CREATE TABLE `BudgetReceiver`(`BudgetReceiverID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentBudgetBudgetID` INTEGER NOT NULL ,`ReceiverReceiverID` INTEGER NULL )");
            recreateTable(database, "Budget", "CREATE TABLE `Budget`(`BudgetID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Type` INTEGER NOT NULL ,`AmountLimit` REAL NOT NULL ,`Balance` REAL NULL ,`BalanceLastUpdate` TEXT NULL ,`StartDate` INTEGER NULL ,`EndDate` INTEGER NULL )");
            recreateTable(database, "Account", "CREATE TABLE `Account`(`AccountID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Type` INTEGER NOT NULL ,`CurrencyCurrencyID` INTEGER NOT NULL ,`Description` TEXT NULL ,`IsOpen` INTEGER NOT NULL ,`Image` BLOB NULL ,`AdditionalInfo` TEXT NULL ,`Balance` REAL NULL ,`ConsiderBalance` INTEGER NOT NULL )");
            recreateTable(database, "AccountsGroup", "CREATE TABLE `AccountsGroup`(`AccountsGroupID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL )");
            recreateTable(database, "Category", "CREATE TABLE `Category`(`ParentCategoryCategoryID` INTEGER NULL ,`CategoryID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`FullName` TEXT NULL ,`IsIncome` INTEGER NOT NULL ,`Description` TEXT NULL )");
            recreateTable(database, "Currency", "CREATE TABLE `Currency`(`CurrencyID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`ISOCode` TEXT NOT NULL ,`Suffix` TEXT NULL ,`IsPrefix` INTEGER NOT NULL ,`Digits` INTEGER NOT NULL ,`IsMain` INTEGER NOT NULL )");
            recreateTable(database, "CurrencyRate", "CREATE TABLE `CurrencyRate`(`RateID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentCurrencyCurrencyID` INTEGER ,`Date` TEXT ,`Rate` REAL )");
            recreateTable(database, "HistoryScheduledSplit", "CREATE TABLE `HistoryScheduledSplit`(`HistorySplitID` INTEGER PRIMARY KEY ASC AUTOINCREMENT NOT NULL ,`ParentTransactionHistoryScheduleID` INTEGER NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`Memo` TEXT NULL ,`Amount` REAL NOT NULL )");
            database.execSQL("UPDATE HistoryScheduledTransaction SET IsConfirmed=0 WHERE IsConfirmed IS NULL");
            recreateTable(database, "HistoryScheduledTransaction", "CREATE TABLE `HistoryScheduledTransaction`(`HistoryScheduleID` INTEGER PRIMARY KEY ASC AUTOINCREMENT NOT NULL ,`EditMode` INTEGER NOT NULL ,`ParentScheduledTransactionID` INTEGER NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT NULL ,`Memo` TEXT NULL ,`Contact` TEXT NULL ,`OtherTransactionHistoryScheduleID` INTEGER NULL ,`Type` INTEGER NOT NULL ,`RepeatPeriod` INTEGER NULL ,`RepeatCount` INTEGER NULL ,`NextPayDate` TEXT NOT NULL ,`PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL ,`ExecuteAutomatically` INTEGER NOT NULL , `ProcessingDate` TEXT, `GenerateNumber` INTEGER NOT NULL DEFAULT(0))");
            recreateTable(database, "Option", "CREATE TABLE `Option`(`OptionID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Value` TEXT NULL )");
            recreateTable(database, "Project", "CREATE TABLE `Project`(`ParentProjectProjectID` INTEGER NULL ,`ProjectID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`FullName` TEXT NULL ,`Description` TEXT NULL )");
            recreateTable(database, "Receiver", "CREATE TABLE `Receiver`(`ReceiverID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Description` TEXT NULL )");
            recreateTable(database, "ScheduledSplit", "CREATE TABLE `ScheduledSplit`(`ParentTransactionScheduleID` INTEGER NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`SplitID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Memo` TEXT NULL ,`Amount` REAL NOT NULL )");
            recreateTable(database, "ScheduledTransaction", "CREATE TABLE `ScheduledTransaction`(`ScheduleID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT NULL ,`Memo` TEXT NULL ,`Contact` TEXT NULL ,`OtherTransactionScheduleID` INTEGER NULL ,`Type` INTEGER NOT NULL ,`RepeatPeriod` INTEGER NULL ,`RepeatCount` INTEGER ull ,`NextPayDate` TEXT NOT NULL ,`PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL , `ExecuteAutomatically` INTEGER NOT NULL DEFAULT(0), `GenerateNumber` INTEGER NOT NULL DEFAULT(0))");
            recreateTable(database, "Split", "CREATE TABLE `Split`(`SplitID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentTransactionTransactionID` INTEGER NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`Memo` TEXT NULL ,`Amount` REAL NOT NULL )");
            recreateTable(database, "Transaction", "CREATE TABLE `Transaction`(`TransactionID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT NULL ,`Memo` TEXT NULL ,`Contact` TEXT NULL ,`OtherTransactionTransactionID` INTEGER NULL )");
            recreateTable(database, "TransactionLocation", "CREATE TABLE `TransactionLocation`(`TransactionLocationID` INTEGER PRIMARY KEY ASC AUTOINCREMENT NOT NULL ,`ParentTransactionTransactionID` INTEGER NOT NULL ,`Latitude` REAL NOT NULL ,`Longitude` REAL NOT NULL ,`Altitude` REAL NULL ,`Accuracy` REAL NOT NULL ,`AltitudeAccuracy` REAL NULL , `Source` INTEGER DEFAULT(0))");
            recreateTable(database, "TransactionImage", "CREATE TABLE `TransactionImage`(`TransactionImageID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentTransactionTransactionID` INTEGER NOT NULL ,`Image` BLOB NULL , `Note` TEXT NULL)");
            recreateTable(database, "Version", "CREATE TABLE `Version`(`VersionID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Date` TEXT NOT NULL ,`VersionMajor` INTEGER NOT NULL ,`VersionMinor` INTEGER NOT NULL )");

            //Restoring sequences
            for (Sequence seq : seqs) {
                try (Cursor cursor = database.query("SELECT * FROM sqlite_sequence WHERE name=?", new Object[]{seq.name})) {
                    if (cursor.moveToNext())
                        database.execSQL("UPDATE sqlite_sequence SET seq=? WHERE name=?", new Object[]{seq.seq, seq.name});
                    else
                        database.execSQL("INSERT INTO sqlite_sequence (name, seq) VALUES (?, ?)", new Object[]{seq.name, seq.seq});
                }
            }
            //Restoring indices and triggers
            for (SqlInfo info : masterInfo) {
                database.execSQL(info.sql);
            }
        }

        private void recreateTable(@NonNull SupportSQLiteDatabase database, String tableName, String createSql) {
            if (!createSql.contains(tableName)) {
//                throw new Exception("\"" + tableName + "\" does not exist in SQL statement \"" + createSql + "\"");
                return;
            }
            database.execSQL(createSql.replace("`" + tableName + "`", "`" + tableName + "_tmp`"));

            List<String> cols = new ArrayList<>();
            Cursor cursor = database.query("pragma table_info('" + tableName + "')");
            while (cursor.moveToNext()) {
                cols.add(cursor.getString(1));
            }
            cursor.close();
            String columns = TextUtils.join(",", cols);

            database.execSQL(String.format("INSERT INTO `%s_tmp` (%s) SELECT %s FROM `%s`", tableName, columns, columns, tableName));
            database.execSQL(String.format("DROP TABLE `%s`", tableName));
            database.execSQL(String.format("ALTER TABLE `%s_tmp` RENAME TO `%s`", tableName, tableName));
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

        private List<SqlInfo> getSqlInfo(@NonNull SupportSQLiteDatabase database) {
            List<SqlInfo> result = new ArrayList<>();
            try (Cursor cursor = database.query("SELECT type, name, tbl_name, sql FROM sqlite_master WHERE type='trigger' OR type='index'")) {
                while (cursor.moveToNext()) {
                    SqlInfo s = new SqlInfo();
                    s.type = cursor.getString(0);
                    s.name = cursor.getString(1);
                    s.tableName = cursor.getString(2);
                    s.sql = cursor.getString(3);
                    result.add(s);
                }
            }
            return result;
        }

        class Sequence {
            String name;
            int seq;
        }

        class SqlInfo {
            String type;
            String name;
            String tableName;
            String sql;
        }
    };
}
