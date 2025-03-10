package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Update trigger on ScheduledTransaction delete: wrong column name on tags for schedules
 */
object Migration23 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(22, 23) {
        override fun doMigrate(connection: SQLiteConnection) {
            // Triggers
            connection.execSQL("DROP TRIGGER IF EXISTS `delete_scheduledtransaction`")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS delete_scheduledtransaction BEFORE DELETE ON ScheduledTransaction FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM ScheduledSplit WHERE ParentTransactionScheduleID=Old.ScheduleID;" +
                    "  DELETE FROM TagScheduledTransaction WHERE TransactionId=Old.ScheduleID;" +
                    "END;")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 11, 23)
        }
    }
}