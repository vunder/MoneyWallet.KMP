package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.db.SupportSQLiteDatabase

object Migration14 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(13, 14) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            removeTriggersAndIndices(database)

            database.getTablesInfo()
                .filter { it.tableName != "IdReference" }
                .forEach { info ->
                    val tableColumns = database.tableColumns(info.tableName)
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

                    database.execSQL("DROP TABLE IF EXISTS `${info.tableName}_tmp`")
                    database.execSQL("ALTER TABLE `${info.tableName}` RENAME TO `${info.tableName}_tmp`")
                    database.execSQL(createSQLQuery)
                    val columns =
                        tableColumns.filter { it.name != "SyncId" }.joinToString(",") { it.name }
                    database.execSQL("INSERT INTO `${info.tableName}` ($columns) SELECT $columns FROM `${info.tableName}_tmp`")
                    database.execSQL("DROP TABLE IF EXISTS `${info.tableName}_tmp`")
                }

            restoreTriggersAndIndices(database)
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(3, 2, 14)
        }
    }
}
