package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Fix error in Category.ParentCategoryCategoryID values
 * After database population it will get values in lower-case, but should be in upper-case
 */
object Migration16 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(15, 16) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            database.execSQL("UPDATE Category SET ParentCategoryCategoryID=upper(ParentCategoryCategoryID) WHERE ParentCategoryCategoryID IS NOT NULL")
            database.execSQL("UPDATE Version SET VersionMinor=2 WHERE AndroidVersion=14")
            database.execSQL("UPDATE Version SET VersionMinor=3 WHERE AndroidVersion=15")
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(3, 4, 16)
        }
    }
}
