package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Again fixing problem like in version 6 and 9
 * (fixed error is ScheduledTransaction table declaration: column RepeatCount had a error "INTEGER ull" instead of "INTEGER null")
 * because in version 6 should be UserId and SyncId
 */
object Migration10 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(9, 10) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            if (database.hasNotColumn("ScheduledTransaction", "UserId")) {
                database.execSQL("ALTER TABLE `ScheduledTransaction` ADD COLUMN `UserId` TEXT")
            }
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(2, 27, 10)
        }
    }
}
