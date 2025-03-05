package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Fix error in Category.ParentCategoryCategoryID type to change it from INTEGER to TEXT
 * Windows has an error in initial database creation: wrong column type on
 * Category.ParentCategoryCategoryID: INTEGER instead of TEXT
 */
object Migration15 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(14, 15) {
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
                    "Category",
                    "CREATE TABLE `Category`(`ParentCategoryCategoryID` TEXT NULL ,`CategoryID` TEXT NOT NULL ,`Name` TEXT NOT NULL ,`FullName` TEXT,`IsIncome` INTEGER NOT NULL ,`Description` TEXT,`UserId` TEXT,PRIMARY KEY(`CategoryID`))"
                )
                masterInfo.forEach { info -> database.execSQL(info.sql) }
            }

            Indices.createIndices(database)
            Triggers.createTriggers(database)
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(3, 3, 15)
        }
    }
}