package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object Migration14 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(13, 14) {
        override fun doMigrate(connection: SQLiteConnection) {
            removeTriggersAndIndices(connection)

            connection.getTablesInfo()
                .filter { it.tableName != "IdReference" }
                .forEach { info ->
                    val tableColumns = connection.tableColumns(info.tableName)
                    if (!tableColumns.any { it.name == "SyncId" })
                        return@forEach

                    var createSQLQuery = info.sql
                    var startIndex = createSQLQuery.indexOf("SyncId")
                    while (startIndex > 0 && createSQLQuery[startIndex] != ',')
                        --startIndex
                    var endIndex = createSQLQuery.indexOf("SyncId")
                    while (endIndex < createSQLQuery.length && createSQLQuery[endIndex] != ',')
                        ++endIndex
                    createSQLQuery = createSQLQuery.removeRange(startIndex, endIndex - 1)

                    connection.execSQL("DROP TABLE IF EXISTS `${info.tableName}_tmp`")
                    connection.execSQL("ALTER TABLE `${info.tableName}` RENAME TO `${info.tableName}_tmp`")
                    connection.execSQL(createSQLQuery)
                    val columns =
                        tableColumns.filter { it.name != "SyncId" }.joinToString(",") { it.name }
                    connection.execSQL("INSERT INTO `${info.tableName}` ($columns) SELECT $columns FROM `${info.tableName}_tmp`")
                    connection.execSQL("DROP TABLE IF EXISTS `${info.tableName}_tmp`")
                }

            restoreTriggersAndIndices(connection)
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 2, 14)
        }
    }
}
