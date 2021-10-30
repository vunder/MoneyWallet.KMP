package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

abstract class AppMigrationBase(
    startVersion: Int,
    endVersion: Int
) : Migration(startVersion, endVersion) {
    final override fun migrate(database: SupportSQLiteDatabase) {
        doMigrate(database)
        doUpdateVersion(database)
    }

    protected abstract fun doMigrate(database: SupportSQLiteDatabase)
    open fun doUpdateVersion(database: SupportSQLiteDatabase) {}
}
