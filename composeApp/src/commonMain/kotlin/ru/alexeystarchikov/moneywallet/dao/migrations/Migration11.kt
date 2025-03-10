package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Change tables primary key to "SyncId"
 * Add indices over "legacy Id" columns
 */
object Migration11 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(10, 11) {
        override fun doMigrate(connection: SQLiteConnection) {
            val masterInfo = connection.getSqlInfo()
            //Removing triggers and indexes
            for (info in masterInfo) {
                connection.execSQL("DROP ${info.type} IF EXISTS `${info.name}`")
            }

            action(connection, "Account")
            action(connection, "AccountGroupPair")
            action(connection, "AccountsGroup")
            action(connection, "Budget")
            action(connection, "BudgetAccount")
            action(connection, "BudgetCategory")
            action(connection, "BudgetProject")
            action(connection, "BudgetReceiver")
            action(connection, "Category")
            action(connection, "Currency")
            action(connection, "CurrencyRate")
            action(connection, "HistoryScheduledSplit")
            action(connection, "HistoryScheduledTransaction")
            action(connection, "Option")
            action(connection, "Project")
            action(connection, "Receiver")
            action(connection, "ScheduledSplit")
            action(connection, "ScheduledTransaction")
            action(connection, "Split")
            action(connection, "Tags")
            action(connection, "TagTransaction")
            action(connection, "Transaction")
            action(connection, "TransactionImage")
            action(connection, "TransactionLocation")

            //Restoring indices and triggers
            for (info in masterInfo) {
                connection.execSQL(info.sql)
            }
            Indices.createIndices(connection)
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(2, 28, 11)
        }
    }

    fun action(database: SQLiteConnection, tableName: String) {
        val primaryKey = database.tableColumns(tableName)
            .firstOrNull { it.isPK }
            ?.name
        var createSQLQuery = database.getCreateSql(tableName)
        createSQLQuery = createSQLQuery
            .replace(" PRIMARY KEY ASC autoincrement", "")
            .replace(" PRIMARY KEY ASC AUTOINCREMENT", "")
            .replace(" PRIMARY KEY AUTOINCREMENT", "")
        createSQLQuery = createSQLQuery.substring(0, createSQLQuery.lastIndexOf(")")) +
                ", PRIMARY KEY(\"SyncId\"))"

//        val maxRowId =
//            database.query("SELECT seq FROM sqlite_sequence WHERE name=?", arrayOf(tableName))
//                .use { cursor ->
//                    cursor.moveToNext()
//                    cursor.getInt(0)
//                }
        val columns = database.tableColumns(tableName).joinToString(",") { "`${it.name}`" }
        database.execSQL("DROP TABLE IF EXISTS `${tableName}_tmp`")
        database.execSQL("ALTER TABLE `${tableName}` RENAME TO `${tableName}_tmp`")
        database.execSQL("UPDATE `${tableName}_tmp` SET SyncId=upper(SyncId)")
        database.execSQL("UPDATE `${tableName}_tmp` SET SyncId=(select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID)) WHERE SyncId IN (SELECT SyncId FROM `${tableName}_tmp` GROUP BY SyncId HAVING COUNT(*)>1)")
        database.execSQL(createSQLQuery)
        database.execSQL("INSERT INTO `${tableName}` (${columns}) SELECT $columns FROM `${tableName}_tmp`")
        database.execSQL("DROP TABLE IF EXISTS `${tableName}_tmp`")
//        database.execSQL(
//            "UPDATE sqlite_sequence SET seq=? WHERE name=?",
//            arrayOf(maxRowId, tableName)
//        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `${tableName}IdIndex` ON `$tableName` (`$primaryKey`)")
    }
}
