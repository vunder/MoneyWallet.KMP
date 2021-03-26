package ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import ru.alexeystarchikov.moneywallet.dotmim.sync.DbSyncAdapter
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.ParserName
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup

class SqliteSyncAdapter(
        tableDescription: SyncTable,
        private val tableName: ParserName,
        private val trackingName: ParserName,
        setup: SyncSetup,
        private val database: SQLiteDatabase
) : DbSyncAdapter(tableDescription, setup) {
    override fun getSelectInitializedChanges(): Cursor {
        val stringBuilder = StringBuilder("SELECT ")
        for (pkColumn in this.tableDescription.getPrimaryKeysColumns()) {
            val columnName = ParserName.parse(pkColumn).quoted().toString()
            stringBuilder.appendLine("\t[base].$columnName, ")
        }
        val columns = this.tableDescription.getMutableColumns()

        for (i in columns.indices) {
            val mutableColumn = columns[i]
            val columnName = ParserName.parse(mutableColumn).quoted().toString()
            stringBuilder.append("\t[base].$columnName")

            if (i < columns.size - 1)
                stringBuilder.appendLine(", ")
        }
        stringBuilder.appendLine("FROM ${tableName.quoted()} [base]")

        return database.rawQuery(stringBuilder.toString(), null)
    }

    override fun getSelectChanges(lastTimestamp: Long?): Cursor {
        val stringBuilder = StringBuilder("SELECT ")
        for (pkColumn in this.tableDescription.getPrimaryKeysColumns()) {
            val columnName = ParserName.parse(pkColumn).quoted().toString()
            stringBuilder.appendLine("\t[side].$columnName, ")
        }
        for (mutableColumn in this.tableDescription.getMutableColumns()) {
            val columnName = ParserName.parse(mutableColumn).quoted().toString()
            stringBuilder.appendLine("\t[base].$columnName, ")
        }
        stringBuilder.appendLine("\t[side].[sync_row_is_tombstone], ")
        stringBuilder.appendLine("\t[side].[update_scope_id] ")
        stringBuilder.appendLine("FROM ${trackingName.quoted()} [side]")
        stringBuilder.appendLine("LEFT JOIN ${tableName.quoted()} [base]")
        stringBuilder.append("ON ")

        var empty = ""
        for (pkColumn in this.tableDescription.getPrimaryKeysColumns()) {
            val columnName = ParserName.parse(pkColumn).quoted().toString()

            stringBuilder.append("$empty[base].$columnName = [side].$columnName")
            empty = " AND "
        }
        stringBuilder.appendLine()
        //stringBuilder.AppendLine("WHERE (");
        //stringBuilder.AppendLine("\t[side].[timestamp] > @sync_min_timestamp");
        //stringBuilder.AppendLine("\tAND ([side].[update_scope_id] <> @sync_scope_id OR [side].[update_scope_id] IS NULL)");
        //stringBuilder.AppendLine(")");

        // Looking at discussion https://github.com/Mimetis/Dotmim.Sync/discussions/453, trying to remove ([side].[update_scope_id] <> @sync_scope_id)
        // since we are sure that sqlite will never be a server side database

        stringBuilder.appendLine("WHERE ([side].[timestamp] > @sync_min_timestamp AND [side].[update_scope_id] IS NULL)")

        return database.rawQuery(stringBuilder.toString(), arrayOf((lastTimestamp ?: 0).toString()))
    }

    override fun enableConstraints() =
        database.execSQL("Select 0")

    override fun disableConstraints() =
        database.execSQL("Select 0")

    override fun reset() {
        val stringBuilder = StringBuilder()
        stringBuilder.appendLine()
        stringBuilder.appendLine("DELETE FROM ${tableName.quoted()};")
        stringBuilder.appendLine("DELETE FROM ${trackingName.quoted()};")
        database.execSQL(stringBuilder.toString())
    }

    override fun getSelectInitializedChangesWithFilters(): Cursor =
            getSelectInitializedChanges()

    override fun getSelectChangesWithFilters(lastTimestamp: Long?): Cursor =
            getSelectChanges(lastTimestamp)
}
