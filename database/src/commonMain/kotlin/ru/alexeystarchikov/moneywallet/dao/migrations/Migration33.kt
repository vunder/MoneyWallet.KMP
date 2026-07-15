package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Recreate FTS tables to clean up them
 * During one of the update it could get duplicated data and as a result - doubling results during the search
 */
object Migration33 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(32, 33) {
        override fun doMigrate(connection: SQLiteConnection) {
            Fts.initialize(connection)
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 21, 33)
        }
    }
}
