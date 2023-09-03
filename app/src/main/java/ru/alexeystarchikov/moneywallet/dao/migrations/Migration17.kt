package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Fix error in Category.ParentCategoryCategoryID values
 * After database population it will get values in lower-case, but should be in upper-case
 */
object Migration17 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(16, 17) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE `AccountGroupPair` ADD COLUMN `Order` INTEGER NOT NULL DEFAULT 0")
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(3, 5, 17)
        }
    }
}
