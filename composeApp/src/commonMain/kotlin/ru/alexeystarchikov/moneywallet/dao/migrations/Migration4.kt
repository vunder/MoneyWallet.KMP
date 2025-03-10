package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object Migration4 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(3, 4) {
        override fun doMigrate(connection: SQLiteConnection) {
            var hasAndroidVersion = false
            connection.prepare("pragma table_info('Version')").use { cursor ->
                val columnIndex = cursor.getColumnNames().indexOf("name")
                while (cursor.step()) {
                    hasAndroidVersion = hasAndroidVersion || cursor.getText(columnIndex) == "AndroidVersion"
                }
            }
            if (!hasAndroidVersion)
                connection.execSQL("ALTER TABLE Version ADD COLUMN `AndroidVersion` INTEGER NOT NULL DEFAULT(0)")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(2, 21, 4)
        }
    }
}
