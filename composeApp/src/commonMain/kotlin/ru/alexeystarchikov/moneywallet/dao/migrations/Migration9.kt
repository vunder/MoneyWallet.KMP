package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Again fixing problem like in version 6
 * (fixed error is ScheduledTransaction table declaration: column RepeatCount had a error "INTEGER ull" instead of "INTEGER null")
 * because in some cases fix was not applied
 */
object Migration9 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(8, 9) {
        override fun doMigrate(connection: SQLiteConnection) {
            var hasError = false
            connection.prepare("pragma table_info('ScheduledTransaction')").use { cursor ->
                val index = cursor.getColumnNames().indexOf("type")
                while (cursor.step())
                    hasError = hasError || cursor.getText(index) == "INTEGER ull"
            }
            if (hasError) {
                val seq =
                    connection.prepare("select seq from sqlite_sequence where name='ScheduledTransaction'")
                        .use { cursor ->
                            if (cursor.step()) cursor.getInt(0) else 0
                        }
                val masterInfo = connection.getSqlInfo()
                for (info in masterInfo) {
                    connection.execSQL("DROP ${info.type} IF EXISTS `${info.name}`")
                }
                connection.recreateTable(
                    "ScheduledTransaction",
                    "CREATE TABLE `ScheduledTransaction`(`ScheduleID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT ,`Memo` TEXT ,`Contact` TEXT ,`OtherTransactionScheduleID` INTEGER NULL ,`Type` INTEGER NOT NULL ,`RepeatPeriod` INTEGER NULL ,`RepeatCount` INTEGER ull ,`NextPayDate` TEXT NOT NULL ,`PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL , `ExecuteAutomatically` INTEGER NOT NULL DEFAULT(0), `GenerateNumber` INTEGER NOT NULL DEFAULT(0), `SyncId` TEXT NOT NULL DEFAULT '00000000-0000-0000-0000-000000000000')"
                )
                connection.execSQL("update sqlite_sequence set seq=${seq} where name='ScheduledTransaction'")
                for (info in masterInfo) {
                    connection.execSQL(info.sql)
                }
            }
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(2, 26, 9)
        }
    }
}
