package ru.alexeystarchikov.moneywallet.dao.worklog.migrations

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object Migration2 {
    val MIGRATION: Migration = object : Migration(1, 2) {
        override suspend fun migrate(connection: SQLiteConnection) {
            connection.execSQL("CREATE TABLE IF NOT EXISTS `WorkNew` (`Id` BLOB NOT NULL, `Name` TEXT, `StartDate` TEXT NOT NULL, `FinishDate` TEXT, `LaunchType` INTEGER NOT NULL, `Status` INTEGER NOT NULL, PRIMARY KEY(`Id`))")
            connection.execSQL("INSERT INTO `WorkNew` (Id, Name, StartDate, FinishDate, LaunchType, Status) SELECT unhex(replace(Id, '-', '')), Name, StartDate, FinishDate, LaunchType, Status FROM `Work`")
            connection.execSQL("DROP TABLE `Work`")
            connection.execSQL("ALTER TABLE `WorkNew` RENAME TO `Work`")

            connection.execSQL("CREATE TABLE IF NOT EXISTS `WorklogNew` (`Id` BLOB NOT NULL, `parentId` BLOB NOT NULL, `Name` TEXT, `Value` TEXT, `Type` TEXT, PRIMARY KEY(`Id`))")
            connection.execSQL("INSERT INTO `WorklogNew` (Id, parentId, Name, Value, Type) SELECT unhex(replace(Id, '-', '')), unhex(replace(parentId, '-', '')), Name, Value, Type FROM `Worklog`")
            connection.execSQL("DROP TABLE `Worklog`")
            connection.execSQL("ALTER TABLE `WorklogNew` RENAME TO `Worklog`")
        }
    }
}
