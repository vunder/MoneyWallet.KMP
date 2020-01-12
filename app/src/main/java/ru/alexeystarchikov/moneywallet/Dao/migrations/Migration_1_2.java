package ru.alexeystarchikov.moneywallet.Dao.migrations;

import android.database.Cursor;

import androidx.annotation.NonNull;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

/**
 * Migration to make database has the same structure as on Windows because of some NULLABLE columns
 * mismatch
 */
public final class Migration_1_2 {
    public static final Migration MIGRATION = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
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

            Triggers.createTriggers(database);
            Indices.createIndices(database);
        }

        private void migrateBudgetProject(@NonNull SupportSQLiteDatabase database) {
            //Getting current type for BudgetProject
            Cursor cursor = database.query("select sql from sqlite_master where name='BudgetProject'");
            cursor.moveToNext();
            String sql = cursor.getString(0);
            cursor.close();
            if (sql.contains("`ProjectProjectID` INTEGER NOT NULL")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `BudgetProject_tmp` (`BudgetProjectID` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `ParentBudgetBudgetID` INTEGER NOT NULL, `ProjectProjectID` INTEGER NULL )");
                database.execSQL("INSERT INTO `BudgetProject_tmp` SELECT * FROM `BudgetProject`");
                database.execSQL("DROP TABLE `BudgetProject`");
                database.execSQL("ALTER TABLE `BudgetProject_tmp` RENAME TO `BudgetProject`");
                //re-creating triggers
                Triggers.createTriggers(database);
            }
        }

        private void migrateBudgetReceiver(@NonNull SupportSQLiteDatabase database) {
            //Getting current type for BudgetReceiver
            Cursor cursor = database.query("select sql from sqlite_master where name='BudgetReceiver'");
            cursor.moveToNext();
            String sql = cursor.getString(0);
            cursor.close();
            if (sql.contains("`ReceiverReceiverID` INTEGER NOT NULL")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `BudgetReceiver_tmp`(`BudgetReceiverID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentBudgetBudgetID` INTEGER NOT NULL ,`ReceiverReceiverID` INTEGER NULL )");
                database.execSQL("INSERT INTO `BudgetReceiver_tmp` SELECT * FROM `BudgetReceiver`");
                database.execSQL("DROP TABLE `BudgetReceiver`");
                database.execSQL("ALTER TABLE `BudgetReceiver_tmp` RENAME TO `BudgetReceiver`");
                //re-creating triggers
                Triggers.createTriggers(database);
            }
        }

        private void migrateBudget(@NonNull SupportSQLiteDatabase database) {
            //Getting current type for BudgetReceiver
            Cursor cursor = database.query("select sql from sqlite_master where name='Budget'");
            cursor.moveToNext();
            String sql = cursor.getString(0);
            cursor.close();
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Budget_tmp`(`BudgetID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Type` INTEGER NOT NULL ,`AmountLimit` REAL NOT NULL ,`Balance` REAL NULL ,`BalanceLastUpdate` TEXT NULL ,`StartDate` INTEGER NULL ,`EndDate` INTEGER NULL )");
                database.execSQL("INSERT INTO `Budget_tmp` SELECT * FROM `Budget`");
                database.execSQL("DROP TABLE `Budget`");
                database.execSQL("ALTER TABLE `Budget_tmp` RENAME TO `Budget`");
                //re-creating triggers
                Triggers.createTriggers(database);
            }
        }

        private void migrateAccount(@NonNull SupportSQLiteDatabase database) {
            //Getting current type for Account
            Cursor cursor = database.query("select sql from sqlite_master where name='Account'");
            cursor.moveToNext();
            String sql = cursor.getString(0);
            cursor.close();
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Account_tmp`(`AccountID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Type` INTEGER NOT NULL ,`CurrencyCurrencyID` INTEGER NOT NULL ,`Description` TEXT NULL ,`IsOpen` INTEGER NOT NULL ,`Image` BLOB NULL ,`AdditionalInfo` TEXT NULL ,`Balance` REAL NULL ,`ConsiderBalance` INTEGER NOT NULL )");
                database.execSQL("INSERT INTO `Account_tmp` SELECT * FROM `Account`");
                database.execSQL("DROP TABLE `Account`");
                database.execSQL("ALTER TABLE `Account_tmp` RENAME TO `Account`");
                //re-creating triggers
                Triggers.createTriggers(database);
            }
        }

        private void migrateAccountGroup(@NonNull SupportSQLiteDatabase database) {
            //Getting current type for AccountGroup
            Cursor cursor = database.query("select sql from sqlite_master where name='AccountsGroup'");
            cursor.moveToNext();
            String sql = cursor.getString(0);
            cursor.close();
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `AccountsGroup_tmp`(`AccountsGroupID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL )");
                database.execSQL("INSERT INTO `AccountsGroup_tmp` SELECT * FROM `AccountsGroup`");
                database.execSQL("DROP TABLE `AccountsGroup`");
                database.execSQL("ALTER TABLE `AccountsGroup_tmp` RENAME TO `AccountsGroup`");
                //re-creating triggers
                Triggers.createTriggers(database);
            }
        }

        private void migrateCategory(@NonNull SupportSQLiteDatabase database) {
            //Getting current type for Category
            Cursor cursor = database.query("select sql from sqlite_master where name='Category'");
            cursor.moveToNext();
            String sql = cursor.getString(0);
            cursor.close();
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Category_tmp`(`ParentCategoryCategoryID` INTEGER NULL ,`CategoryID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`FullName` TEXT NULL ,`IsIncome` INTEGER NOT NULL ,`Description` TEXT NULL )");
                database.execSQL("INSERT INTO `Category_tmp` SELECT * FROM `Category`");
                database.execSQL("DROP TABLE `Category`");
                database.execSQL("ALTER TABLE `Category_tmp` RENAME TO `Category`");
                //re-creating triggers
                Triggers.createTriggers(database);
            }
        }

        private void migrateCurrency(@NonNull SupportSQLiteDatabase database) {
            //Getting current type for Category
            Cursor cursor = database.query("select sql from sqlite_master where name='Currency'");
            cursor.moveToNext();
            String sql = cursor.getString(0);
            cursor.close();
            if (sql.contains(" VARCHAR")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `Currency_tmp`(`CurrencyID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`ISOCode` TEXT NOT NULL ,`Suffix` TEXT NULL ,`IsPrefix` INTEGER NOT NULL ,`Digits` INTEGER NOT NULL ,`IsMain` INTEGER NOT NULL )");
                database.execSQL("INSERT INTO `Currency_tmp` SELECT * FROM `Currency`");
                database.execSQL("DROP TABLE `Currency`");
                database.execSQL("ALTER TABLE `Currency_tmp` RENAME TO `Currency`");
                //re-creating triggers
                Triggers.createTriggers(database);
            }
        }

        private void migrateCurrencyRate(@NonNull SupportSQLiteDatabase database) {
            //Getting current type for Category
            Cursor cursor = database.query("select sql from sqlite_master where name='CurrencyRate'");
            cursor.moveToNext();
            String sql = cursor.getString(0);
            cursor.close();
            if (sql.contains(" DATETIME")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `CurrencyRate_tmp`(`RateID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ParentCurrencyCurrencyID` INTEGER ,`Date` TEXT ,`Rate` REAL )");
                database.execSQL("INSERT INTO `CurrencyRate_tmp` SELECT * FROM `CurrencyRate`");
                database.execSQL("DROP TABLE `CurrencyRate`");
                database.execSQL("ALTER TABLE `CurrencyRate_tmp` RENAME TO `CurrencyRate`");
                //re-creating triggers
                Triggers.createTriggers(database);
            }
        }
    };
}
