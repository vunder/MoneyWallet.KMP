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

    open fun doUpdateVersion(database: SupportSQLiteDatabase) {}

    protected abstract fun doMigrate(database: SupportSQLiteDatabase)

    private lateinit var masterInfo: List<SqlInfo>

    protected fun removeTriggersAndIndices(database: SupportSQLiteDatabase) {
        //Removing triggers and indexes
        masterInfo = database.getSqlInfo()
        masterInfo.forEach { info -> database.execSQL("DROP ${info.type} IF EXISTS `${info.name}`") }
    }

    protected fun restoreTriggersAndIndices(database: SupportSQLiteDatabase) {
        //Restoring indices and triggers
        masterInfo.forEach { info -> database.execSQL(info.sql) }
    }
}
