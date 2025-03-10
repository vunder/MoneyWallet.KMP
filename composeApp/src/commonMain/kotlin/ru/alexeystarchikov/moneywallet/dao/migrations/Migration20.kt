package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object Migration20 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(19, 20) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL("CREATE TABLE IF NOT EXISTS `BudgetTag` (`Id` TEXT NOT NULL, `ParentBudgetId` TEXT NOT NULL, `TagId` TEXT NOT NULL, `UserId` TEXT, PRIMARY KEY(`Id`))")
            // Triggers
            connection.execSQL("DROP TRIGGER IF EXISTS `delete_budget`")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS delete_budget BEFORE DELETE ON Budget FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM BudgetCategory WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                    "  DELETE FROM BudgetAccount WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                    "  DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                    "  DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                    "  DELETE FROM BudgetTag WHERE ParentBudgetId=Old.BudgetID;" +
                    "END;")
            connection.execSQL("DROP TRIGGER IF EXISTS `delete_tag`")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS delete_tag BEFORE DELETE ON Tags FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM TagTransaction WHERE TagId=Old.Id;" +
                    "  DELETE FROM BudgetTag WHERE TagId=Old.Id;" +
                    "END;")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 8, 20)
        }
    }
}