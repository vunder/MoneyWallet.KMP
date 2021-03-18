package ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite

import android.database.sqlite.SQLiteDatabase
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbTableBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.ParserName
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncColumn
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite.CursorHelper.fromDataType
import ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite.CursorHelper.getDbType
import ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite.CursorHelper.toOriginalTypeName


class SqliteTableBuilder(
        tableDescription: SyncTable,
        tableName: ParserName,
        trackingTableName: ParserName,
        setup: SyncSetup,
        private val database: SQLiteDatabase
) : DbTableBuilder(tableDescription, tableName, trackingTableName, setup) {
    override fun getExistsTable(): Boolean {
        val tbl = this.tableName.unquoted().toString()
        database.rawQuery("select count(name) from sqlite_master where name = ? AND type='table'", arrayOf(tbl)).use { cursor ->
            return cursor.moveToNext() && cursor.getInt(0) > 0
        }
    }

    override fun getColumns(): List<SyncColumn> {
        val columns = ArrayList<SyncColumn>()
        val columnsList = getColumnsForTable(this.tableName.unquoted().toString())

        val sqlDbMetadata = SqliteDbMetadata()
        for (c in columnsList.rows.sortedBy { r -> r["cid"] as Int }) {
            val typeName = c["type"].toString()
            val name = c["name"].toString()

            // Gets the datastore owner dbType
            // Gets the datastore owner dbType
            val datastoreDbType = sqlDbMetadata.validateOwnerDbType(typeName, false, false, 0) as SqliteType

            // once we have the datastore type, we can have the managed type

            // once we have the datastore type, we can have the managed type
            val columnType = sqlDbMetadata.validateType(datastoreDbType) as String

            val sColumn = SyncColumn(
                    name,
                    dataType = columnType,
                    dbType = columnType.fromDataType().getDbType().ordinal
            )
            sColumn.originalDbType = typeName.fromDataType().toOriginalTypeName()
            sColumn.ordinal = c["cid"] as Int
            sColumn.originalTypeName = c["type"].toString()
            sColumn.allowDBNull = c["notnull"] as Boolean
            sColumn.defaultValue = c["dflt_value"].toString()

            // No unsigned type in SQL Server

            // No unsigned type in SQL Server
            sColumn.isUnsigned = false

            columns.add(sColumn)
        }

        return columns
    }

    private fun getColumnsForTable(unquotedTableName: String): SyncTable {
        val commandColumn = "SELECT * FROM pragma_table_info('$unquotedTableName');"
        val syncTable = SyncTable(unquotedTableName, "")
        database.rawQuery(commandColumn, null).use { cursor -> syncTable.load(cursor) }
        return syncTable
    }
}
