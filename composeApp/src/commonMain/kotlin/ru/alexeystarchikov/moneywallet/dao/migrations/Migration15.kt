package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Fix error in Category.ParentCategoryCategoryID type to change it from INTEGER to TEXT
 * Windows has an error in initial database creation: wrong column type on
 * Category.ParentCategoryCategoryID: INTEGER instead of TEXT
 */
object Migration15 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(14, 15) {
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
                    "Category",
                    "CREATE TABLE `Category`(`ParentCategoryCategoryID` TEXT NULL ,`CategoryID` TEXT NOT NULL ,`Name` TEXT NOT NULL ,`FullName` TEXT,`IsIncome` INTEGER NOT NULL ,`Description` TEXT,`UserId` TEXT,PRIMARY KEY(`CategoryID`))"
                )
                masterInfo.forEach { info -> connection.execSQL(info.sql) }
            }

            Indices.createIndices(connection)
            Triggers.createTriggers(connection)
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 3, 15)
        }
    }
}