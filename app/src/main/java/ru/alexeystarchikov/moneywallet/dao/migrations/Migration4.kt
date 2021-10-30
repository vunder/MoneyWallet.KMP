package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migration4 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(3, 4) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            var hasAndroidVersion = false
            database.query("pragma table_info('Version')").use { cursor ->
                while (cursor.moveToNext()) {
                    hasAndroidVersion = hasAndroidVersion || cursor.getString(1) == "AndroidVersion"
                }
            }
            if (!hasAndroidVersion)
                database.execSQL("ALTER TABLE Version ADD COLUMN `AndroidVersion` INTEGER NOT NULL DEFAULT(0)")
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(2, 21, 4)
        }
    }
}
