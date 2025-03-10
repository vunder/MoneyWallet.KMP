package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection

/**
 * Empty migration to update schema version after migration to KMP
 * Default null columns got explicit property "notNull": false
 */
object Migration28 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(27, 28) {
        override fun doMigrate(connection: SQLiteConnection) {
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 16, 28)
        }
    }
}