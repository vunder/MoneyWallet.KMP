package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Again fixing problem like in version 6
 * (fixed error is ScheduledTransaction table declaration: column RepeatCount had a error "INTEGER ull" instead of "INTEGER null")
 * because in some cases fix was not applied
 */
object Migration9 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(8, 9) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            var hasError = false
            database.query("pragma table_info('ScheduledTransaction')").use { cursor ->
                val index = cursor.getColumnIndex("type")
                while (cursor.moveToNext())
                    hasError = hasError || cursor.getString(index) == "INTEGER ull"
            }
            if (hasError) {
                val seq =
                    database.query("select seq from sqlite_sequence where name='ScheduledTransaction'")
                        .use { cursor ->
                            if (cursor.moveToNext()) cursor.getInt(0) else 0
                        }
                val masterInfo = database.getSqlInfo()
                for (info in masterInfo) {
                    database.execSQL("DROP ${info.type} IF EXISTS `${info.name}`")
                }
                database.recreateTable(
                    "ScheduledTransaction",
                    "CREATE TABLE `ScheduledTransaction`(`ScheduleID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL ,`ReceiverReceiverID` INTEGER NULL ,`Date` TEXT NOT NULL ,`AccountAccountID` INTEGER NOT NULL ,`Amount` REAL NOT NULL ,`CategoryCategoryID` INTEGER NULL ,`ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT ,`Memo` TEXT ,`Contact` TEXT ,`OtherTransactionScheduleID` INTEGER NULL ,`Type` INTEGER NOT NULL ,`RepeatPeriod` INTEGER NULL ,`RepeatCount` INTEGER ull ,`NextPayDate` TEXT NOT NULL ,`PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL , `ExecuteAutomatically` INTEGER NOT NULL DEFAULT(0), `GenerateNumber` INTEGER NOT NULL DEFAULT(0), `SyncId` TEXT NOT NULL DEFAULT '00000000-0000-0000-0000-000000000000')"
                )
                database.execSQL("update sqlite_sequence set seq=${seq} where name='ScheduledTransaction'")
                for (info in masterInfo) {
                    database.execSQL(info.sql)
                }
            }
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(2, 26, 9)
        }
    }
}
