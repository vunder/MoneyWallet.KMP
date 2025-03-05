package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Update trigger on ScheduledTransaction delete: wrong column name on tags for schedules
 */
object Migration23 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(22, 23) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            // Triggers
            database.execSQL("DROP TRIGGER IF EXISTS `delete_scheduledtransaction`")
            database.execSQL("CREATE TRIGGER IF NOT EXISTS delete_scheduledtransaction BEFORE DELETE ON ScheduledTransaction FOR EACH ROW " +
                    "BEGIN " +
                    "  DELETE FROM ScheduledSplit WHERE ParentTransactionScheduleID=Old.ScheduleID;" +
                    "  DELETE FROM TagScheduledTransaction WHERE TransactionId=Old.ScheduleID;" +
                    "END;")
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(3, 11, 23)
        }
    }
}