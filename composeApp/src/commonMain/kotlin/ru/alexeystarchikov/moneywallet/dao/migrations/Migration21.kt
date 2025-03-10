package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object Migration21 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(20, 21) {
        override fun doMigrate(connection: SQLiteConnection) {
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
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 9, 21)
        }
    }
}