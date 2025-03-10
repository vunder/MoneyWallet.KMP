package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Fix error in Category.ParentCategoryCategoryID values
 * After database population it will get values in lower-case, but should be in upper-case
 */
object Migration16 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(15, 16) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL("UPDATE Category SET ParentCategoryCategoryID=upper(ParentCategoryCategoryID) WHERE ParentCategoryCategoryID IS NOT NULL")
            connection.execSQL("UPDATE Version SET VersionMinor=2 WHERE AndroidVersion=14")
            connection.execSQL("UPDATE Version SET VersionMinor=3 WHERE AndroidVersion=15")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 4, 16)
        }
    }
}
