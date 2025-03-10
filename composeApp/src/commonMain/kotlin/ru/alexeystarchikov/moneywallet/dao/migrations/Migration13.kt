package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * - Again fixing problem like in version 6 and 9: fixed error is ScheduledTransaction table
 * declaration: column RepeatCount had a error "INTEGER ull" instead of "INTEGER null" which was
 * not actually fixed in version 10
 * - drop indices index_ScheduledTransaction_Date, index_Transaction_Date from version 1
 */
object Migration13 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(12, 13) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL("DROP INDEX IF EXISTS `index_ScheduledTransaction_Date`")
            connection.execSQL("DROP INDEX IF EXISTS `index_Transaction_Date`")
            var hasError = false
            connection.prepare("pragma table_info('ScheduledTransaction')").use { cursor ->
                val index = cursor.getColumnNames().indexOf("type")
                while (cursor.step())
                    hasError = hasError || cursor.getText(index) == "INTEGER ull"
            }
            if (hasError) {
                val masterInfo = connection.getSqlInfo()
                masterInfo.forEach { info -> connection.execSQL("DROP ${info.type} IF EXISTS `${info.name}`") }
                connection.recreateTable(
                    "ScheduledTransaction",
                    "CREATE TABLE `ScheduledTransaction` (`ScheduleID` TEXT NOT NULL, `ReceiverReceiverID` TEXT, `Date` TEXT NOT NULL, `AccountAccountID` TEXT NOT NULL, `Amount` REAL NOT NULL, `CategoryCategoryID` TEXT, `ProjectProjectID` TEXT, `IsConfirmed` INTEGER NOT NULL, `Number` TEXT, `Memo` TEXT, `Contact` TEXT, `OtherTransactionScheduleID` TEXT, `Type` INTEGER NOT NULL, `RepeatPeriod` INTEGER, `RepeatCount` INTEGER, `NextPayDate` TEXT NOT NULL, `PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL, `ExecuteAutomatically` INTEGER NOT NULL DEFAULT 0, `GenerateNumber` INTEGER NOT NULL DEFAULT 0, `UserId` TEXT, PRIMARY KEY(`ScheduleID`))"
                )
                masterInfo.forEach { info -> connection.execSQL(info.sql) }
            }

            Indices.createIndices(connection)
            Triggers.createTriggers(connection)
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 1, 13)
        }
    }
}
