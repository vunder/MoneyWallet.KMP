package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Change tables primary key to "SyncId"
 * Add indices over "legacy Id" columns
 */
object Migration11 {
    @JvmStatic
    val MIGRATION: Migration = object : Migration(10, 11) {
        override fun migrate(database: SupportSQLiteDatabase) {
            val masterInfo = database.getSqlInfo()
            //Removing triggers and indexes
            for (info in masterInfo) {
                database.execSQL("DROP " + info.type + " IF EXISTS `" + info.name + "`")
            }

            action(database, "Account")
            action(database, "AccountGroupPair")
            action(database, "AccountsGroup")
            action(database, "Budget")
            action(database, "BudgetAccount")
            action(database, "BudgetCategory")
            action(database, "BudgetProject")
            action(database, "BudgetReceiver")
            action(database, "Category")
            action(database, "Currency")
            action(database, "CurrencyRate")
            action(database, "HistoryScheduledSplit")
            action(database, "HistoryScheduledTransaction")
            action(database, "Option")
            action(database, "Project")
            action(database, "Receiver")
            action(database, "ScheduledSplit")
            action(database, "ScheduledTransaction")
            action(database, "Split")
            action(database, "Tags")
            action(database, "TagTransaction")
            action(database, "Transaction")
            action(database, "TransactionImage")
            action(database, "TransactionLocation")

            //Restoring indices and triggers
            for (info in masterInfo) {
                database.execSQL(info.sql)
            }
            Indices.createIndices(database)

            database.updateDb(2, 28, 11)
        }
    }

    fun action(database: SupportSQLiteDatabase, tableName: String) {
        val primaryKey = database.tableColumns(tableName)
            .firstOrNull { it.isPk }
            ?.name
        var createSQLQuery =
            database.query(
                "SELECT sql FROM `sqlite_master` WHERE type=\"table\" AND tbl_name=?",
                arrayOf(tableName)
            )
                .use { cursor ->
                    cursor.moveToNext()
                    cursor.getString(0)
                }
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
