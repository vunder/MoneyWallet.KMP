package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.weekdaysFrom

/**
 * Forcing Receiver.FullName update to trigger synchronization for it.
 */
object Migration41 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(40, 41) {
        override fun doMigrate(connection: SQLiteConnection) {
            connection.execSQL("UPDATE Receiver SET FullName = NULL")
            connection.execSQL("UPDATE Receiver SET FullName = Name")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 27, 41)
        }
    }
}
