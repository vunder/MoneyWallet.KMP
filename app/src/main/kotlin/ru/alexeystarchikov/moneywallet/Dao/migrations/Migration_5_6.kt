package ru.alexeystarchikov.moneywallet.Dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migration_5_6 {
    @JvmStatic
    val MIGRATION: Migration = object : Migration(5, 6) {
        override fun migrate(database: SupportSQLiteDatabase) {

            var hasError: Boolean
            database.query("SELECT * FROM pragma_table_info('ScheduledTransaction') where type='INTEGER ull'").use { cursor ->
                hasError = cursor.moveToNext()
            }
            if (hasError)
                database.recreateTable("ScheduledTransaction", "CREATE TABLE `ScheduledTransaction`(`ScheduleID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT NULL ,`Memo` TEXT NULL ,`Contact` TEXT NULL ,`OtherTransactionScheduleID` INTEGER NULL ,`Type` INTEGER NOT NULL ,`RepeatPeriod` INTEGER NULL ,`RepeatCount` INTEGER ull ,`NextPayDate` TEXT NOT NULL ,`PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL , `ExecuteAutomatically` INTEGER NOT NULL DEFAULT(0), `GenerateNumber` INTEGER NOT NULL DEFAULT(0), `SyncId` TEXT NOT NULL DEFAULT '00000000-0000-0000-0000-000000000000')")

            database.updateDb(2, 23, 6)
        }
    }
}