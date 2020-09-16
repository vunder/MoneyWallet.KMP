package ru.alexeystarchikov.moneywallet.Dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Again fixing problem like in version 6 and 9
 * (fixed error is ScheduledTransaction table declaration: column RepeatCount had a error "INTEGER ull" instead of "INTEGER null")
 * because in version 6 should be UserId and SyncId
 */
object Migration10 {
    @JvmStatic
    val MIGRATION: Migration = object : Migration(9, 10) {
        override fun migrate(database: SupportSQLiteDatabase) {
            var hasUserIdColumn = false
            database.query("pragma table_info('ScheduledTransaction')").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    hasUserIdColumn = hasUserIdColumn || cursor.getString(nameIndex) == "UserId"
                }
            }
            if (!hasUserIdColumn) {
                val seq = database.query("select seq from sqlite_sequence where name='ScheduledTransaction'").use { cursor ->
                    if (cursor.moveToNext()) cursor.getInt(0) else 0
                }
                val masterInfo = database.getSqlInfo()
                for (info in masterInfo) {
                    database.execSQL("DROP " + info.type + " IF EXISTS `" + info.name + "`")
                }
                database.execSQL("CREATE TABLE `ScheduledTransaction_tmp` (`ScheduleID` INTEGER PRIMARY KEY ASC autoincrement NOT NULL, `ReceiverReceiverID` INTEGER NULL, `Date` TEXT NOT NULL, `AccountAccountID` INTEGER NOT NULL, `Amount` REAL NOT NULL, `CategoryCategoryID` INTEGER NULL, `ProjectProjectID` INTEGER NULL ,`IsConfirmed` INTEGER NOT NULL ,`Number` TEXT NULL ,`Memo` TEXT NULL ,`Contact` TEXT NULL ,`OtherTransactionScheduleID` INTEGER NULL ,`Type` INTEGER NOT NULL ,`RepeatPeriod` INTEGER NULL ,`RepeatCount` INTEGER ull ,`NextPayDate` TEXT NOT NULL ,`PayedCount` INTEGER NOT NULL, `WorkingDaysOnly` INTEGER NOT NULL , `ExecuteAutomatically` INTEGER NOT NULL DEFAULT(0), `GenerateNumber` INTEGER NOT NULL DEFAULT(0), `SyncId` TEXT NOT NULL DEFAULT '00000000-0000-0000-0000-000000000000', `UserId` TEXT NULL)")
                database.execSQL("INSERT INTO `ScheduledTransaction_tmp` (`ScheduleID`,`ReceiverReceiverID`,`Date`,`AccountAccountID`,`Amount`,`CategoryCategoryID`,`ProjectProjectID`,`IsConfirmed`,`Number`,`Memo`,`Contact`,`OtherTransactionScheduleID`,`Type`,`RepeatPeriod`,`RepeatCount`,`NextPayDate`,`PayedCount`,`WorkingDaysOnly`,`ExecuteAutomatically`,`GenerateNumber`) SELECT `ScheduleID`,`ReceiverReceiverID`,`Date`,`AccountAccountID`,`Amount`,`CategoryCategoryID`,`ProjectProjectID`,`IsConfirmed`,`Number`,`Memo`,`Contact`,`OtherTransactionScheduleID`,`Type`,`RepeatPeriod`,`RepeatCount`,`NextPayDate`,`PayedCount`,`WorkingDaysOnly`,`ExecuteAutomatically`,`GenerateNumber` FROM `ScheduledTransaction`")
                database.execSQL("UPDATE `ScheduledTransaction_tmp` SET SyncId=(select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID))")
                database.execSQL("DROP TABLE `ScheduledTransaction`")
                database.execSQL("ALTER TABLE `ScheduledTransaction_tmp` RENAME TO `ScheduledTransaction`")
                database.execSQL("update sqlite_sequence set seq=${seq} where name='ScheduledTransaction'")
                for (info in masterInfo) {
                    database.execSQL(info.sql)
                }
            }

            database.updateDb(2, 27, 10)
        }
    }
}