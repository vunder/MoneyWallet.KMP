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
            migrateBudgetProject(database);
            migrateBudgetReceiver(database);
            migrateAccount(database);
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
                database.execSQL("DROP TRIGGER IF EXISTS `delete_transaction`");
                database.execSQL("DROP TRIGGER IF EXISTS `delete_project`");
                database.execSQL("DROP TRIGGER IF EXISTS `delete_budget`");
                database.execSQL("DROP TABLE `BudgetProject`");
                database.execSQL("ALTER TABLE `BudgetProject_tmp` RENAME TO `BudgetProject`");
                //re-creating triggers
                Triggers.CreateTriggers(database);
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
                database.execSQL("DROP TRIGGER IF EXISTS `delete_transaction`");
                database.execSQL("DROP TRIGGER IF EXISTS `delete_receiver`");
                database.execSQL("DROP TRIGGER IF EXISTS `delete_budget`");
                database.execSQL("DROP TABLE `BudgetReceiver`");
                database.execSQL("ALTER TABLE `BudgetReceiver_tmp` RENAME TO `BudgetReceiver`");
                //re-creating triggers
                Triggers.CreateTriggers(database);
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
                database.execSQL("CREATE TABLE `Account_tmp`(`AccountID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`Name` TEXT NOT NULL ,`Type` INTEGER NOT NULL ,`CurrencyCurrencyID` INTEGER NOT NULL ,`Description` TEXT NULL ,`IsOpen` INTEGER NOT NULL ,`Image` BLOB NULL ,`AdditionalInfo` TEXT NULL ,`Balance` FLOAT NULL ,`ConsiderBalance` INTEGER NOT NULL )");
                database.execSQL("INSERT INTO `Account_tmp` SELECT * FROM `Account`");
                database.execSQL("DROP TRIGGER IF EXISTS `delete_account`");
                database.execSQL("DROP TRIGGER IF EXISTS `delete_budget`");
                database.execSQL("DROP TRIGGER IF EXISTS `delete_accountsgroup`");
                database.execSQL("DROP TABLE `Account`");
                database.execSQL("ALTER TABLE `Account_tmp` RENAME TO `Account`");
                //re-creating triggers
                Triggers.CreateTriggers(database);
            }
        }
    };
}
