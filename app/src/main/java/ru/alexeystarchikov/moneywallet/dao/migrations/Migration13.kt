package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * - Again fixing problem like in version 6 and 9: fixed error is ScheduledTransaction table
 * declaration: column RepeatCount had a error "INTEGER ull" instead of "INTEGER null" which was
 * not actually fixed in version 10
 * - drop indices index_ScheduledTransaction_Date, index_Transaction_Date from version 1
 */
object Migration13 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(12, 13) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            database.execSQL("DROP INDEX IF EXISTS `index_ScheduledTransaction_Date`")
            database.execSQL("DROP INDEX IF EXISTS `index_Transaction_Date`")
            var hasError = false
            database.query("pragma table_info('ScheduledTransaction')").use { cursor ->
                val index = cursor.getColumnIndex("type")
                while (cursor.moveToNext())
                    hasError = hasError || cursor.getString(index) == "INTEGER ull"
            }
            if (hasError) {
                val masterInfo = database.getSqlInfo()
                masterInfo.forEach { info -> database.execSQL("DROP ${info.type} IF EXISTS `${info.name}`") }
                database.recreateTable(
                    "ScheduledTransaction",
                    "CREATE TABLE `ScheduledTransaction` (`ScheduleID` TEXT NOT NULL, `ReceiverReceiverID` TEXT, `Date` TEXT NOT NULL, `AccountAccountID` TEXT NOT NULL, `Amount` REAL NOT NULL, `CategoryCategoryID` TEXT, `ProjectProjectID` TEXT, `IsConfirmed` INTEGER NOT NULL, `Number` TEXT, `Memo` TEXT, `Contact` TEXT, `OtherTransactionScheduleID` TEXT, `Type` INTEGER NOT NULL, `RepeatPeriod` INTEGER, `RepeatCount` INTEGER, `NextPayDate` TEXT NOT NULL, `PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL, `ExecuteAutomatically` INTEGER NOT NULL DEFAULT 0, `GenerateNumber` INTEGER NOT NULL DEFAULT 0, `UserId` TEXT, PRIMARY KEY(`ScheduleID`))"
                )
                masterInfo.forEach { info -> database.execSQL(info.sql) }
            }

            Indices.createIndices(database)
            Triggers.createTriggers(database)
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(3, 1, 13)
        }
    }
}
