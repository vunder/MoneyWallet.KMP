package ru.alexeystarchikov.moneywallet.Dao.migrations;

import android.database.Cursor;

import androidx.annotation.NonNull;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

public final class Migration_1_2 {
    public static final Migration MIGRATION = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            //Getting current type for BudgetProject
            Cursor cursor = database.query("select sql from sqlite_master where name='BudgetProject'");
            cursor.moveToNext();
            String sql = cursor.getString(0);
            if (sql.contains("`ProjectProjectID` INTEGER NOT NULL")) {
                //Need to copy all data to change column type
                database.execSQL("CREATE TABLE `BudgetProject_tmp` (`BudgetProjectID` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `ParentBudgetBudgetID` INTEGER NOT NULL, `ProjectProjectID` INTEGER)");
                database.execSQL("INSERT INTO `BudgetProject_tmp` SELECT * FROM `BudgetProject`");
                database.execSQL("DROP TABLE `BudgetProject`");
                database.execSQL("DROP TRIGGER `delete_transaction`");
                database.execSQL("DROP TRIGGER `delete_project`");
                database.execSQL("DROP TRIGGER `delete_budget`");
                database.execSQL("ALTER TABLE `BudgetProject_tmp` RENAME TO `BudgetProject`");
                //re-creating triggers
                Triggers.CreateTriggers(database);
            }
        }
    };
}
