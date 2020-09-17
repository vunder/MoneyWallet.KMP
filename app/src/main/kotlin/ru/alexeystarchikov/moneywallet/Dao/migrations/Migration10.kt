package ru.alexeystarchikov.moneywallet.Dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Again fixing problem like in version 6 and 9
 * (fixed error is ScheduledTransaction table declaration: column RepeatCount had a error "INTEGER ull" instead of "INTEGER null")
 * because in version 6 should be UserId and SyncId
 */
object Migration10 {
    @JvmStatic
    val MIGRATION: Migration = object : Migration(9, 10) {
        override fun migrate(database: SupportSQLiteDatabase) {
            var hasUserIdColumn = false
            database.query("pragma table_info('ScheduledTransaction')").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    hasUserIdColumn = hasUserIdColumn || cursor.getString(nameIndex) == "UserId"
                }
            }
            if (!hasUserIdColumn) {
                database.execSQL("ALTER TABLE `ScheduledTransaction` ADD COLUMN `UserId` TEXT NULL")
            }

            database.updateDb(2, 27, 10)
        }
    }
}