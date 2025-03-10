package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

abstract class AppMigrationBase(
    startVersion: Int,
    endVersion: Int
) : Migration(startVersion, endVersion) {
    final override fun migrate(connection: SQLiteConnection) {
        doMigrate(connection)
        doUpdateVersion(connection)
    }

    open fun doUpdateVersion(connection: SQLiteConnection) {}

    protected abstract fun doMigrate(connection: SQLiteConnection)

    private lateinit var masterInfo: List<SqlInfo>

    protected fun removeTriggersAndIndices(connection: SQLiteConnection) {
        //Removing triggers and indexes
        masterInfo = connection.getSqlInfo()
        masterInfo.forEach { info -> connection.execSQL("DROP ${info.type} IF EXISTS `${info.name}`") }
    }

    protected fun restoreTriggersAndIndices(connection: SQLiteConnection) {
        //Restoring indices and triggers
        masterInfo.forEach { info -> connection.execSQL(info.sql) }
    }
}
