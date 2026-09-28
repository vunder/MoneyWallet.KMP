package ru.alexeystarchikov.moneywallet.dao.worklog.migrations

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import kotlin.uuid.Uuid

object Migration2 {
    val MIGRATION: Migration = object : Migration(1, 2) {
        override suspend fun migrate(connection: SQLiteConnection) {
            connection.execSQL("CREATE TABLE IF NOT EXISTS `WorkNew` (`Id` BLOB NOT NULL, `Name` TEXT, `StartDate` TEXT NOT NULL, `FinishDate` TEXT, `LaunchType` INTEGER NOT NULL, `Status` INTEGER NOT NULL, PRIMARY KEY(`Id`))")
            connection.prepare("INSERT INTO `WorkNew` (Id, Name, StartDate, FinishDate, LaunchType, Status) VALUES (?,?,?,?,?,?)")
                .use { insertStatement ->
                    connection.prepare("SELECT * FROM `Work`").use { selectStatement ->
                        while (selectStatement.step()) {
                            insertStatement.reset()
                            val uuidString = selectStatement.getText(0)
                            val uuid = Uuid.parse(uuidString)
                            insertStatement.bindBlob(1, uuid.toByteArray())
                            insertStatement.bindText(2, selectStatement.getText(1))
                            insertStatement.bindText(3, selectStatement.getText(2))
                            insertStatement.bindText(4, selectStatement.getText(3))
                            insertStatement.bindInt(5, selectStatement.getInt(4))
                            insertStatement.bindInt(6, selectStatement.getInt(5))
                            insertStatement.step()
                        }
                    }
                }
            connection.execSQL("DROP TABLE `Work`")
            connection.execSQL("ALTER TABLE `WorkNew` RENAME TO `Work`")

            connection.execSQL("CREATE TABLE IF NOT EXISTS `WorklogNew` (`Id` BLOB NOT NULL, `parentId` BLOB NOT NULL, `Name` TEXT, `Value` TEXT, `Type` TEXT, PRIMARY KEY(`Id`))")
            connection.prepare("INSERT INTO `WorklogNew` (Id, parentId, Name, Value, Type) VALUES (?,?,?,?,?)")
                .use { insertStatement ->
                    connection.prepare("SELECT * FROM `Worklog`")
                        .use { selectStatement ->
                            while (selectStatement.step()) {
                                insertStatement.reset()
                                val uuidIdString = selectStatement.getText(0)
                                val uuidParentIdString = selectStatement.getText(1)
                                val uuidId = Uuid.parse(uuidIdString)
                                val uuidParentId = Uuid.parse(uuidParentIdString)
                                insertStatement.bindBlob(1, uuidId.toByteArray())
                                insertStatement.bindBlob(2, uuidParentId.toByteArray())
                                insertStatement.bindText(3, selectStatement.getText(2))
                                insertStatement.bindText(4, selectStatement.getText(3))
                                insertStatement.bindInt(5, selectStatement.getInt(4))
                                insertStatement.step()
                            }
                        }
                }
            connection.execSQL("DROP TABLE `Worklog`")
            connection.execSQL("ALTER TABLE `WorklogNew` RENAME TO `Worklog`")
        }
    }
}
