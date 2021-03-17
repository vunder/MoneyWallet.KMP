package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import android.database.Cursor
import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.DataRowState
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncDirection
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.DbType
import ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite.CursorHelper.getDataType
import ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite.CursorHelper.getDbType
import ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite.CursorHelper.getValue
import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude

/**
 * Represents a table schema
 */
data class SyncTable(
        /**
         * Gets or sets the name of the table that the DmTableSurrogate object represents.
         */
        @SerializedName("n")
        var tableName: String,

        /**
         * Get or Set the schema used for the DmTableSurrogate
         */
        @SerializedName("s")
        var schemaName: String,

        /**
         * Gets or Sets the original provider (SqlServer, MySql, Sqlite, Oracle, PostgreSQL)
         */
        @SerializedName("op")
        var originalProvider: String? = null,

        /**
         * Gets or Sets the Sync direction (may be Bidirectional, DownloadOnly, UploadOnly)
         * Default is @see SyncDirection.Bidirectional
         */
        @SerializedName("sd")
        var syncDirection: SyncDirection = SyncDirection.Bidirectional,

        /**
         * Gets or Sets the table columns
         */
        @SerializedName("c")
        var columns: SyncColumns? = null,

        /**
         * Gets or Sets the table primary keys
         */
        @SerializedName("pk")
        var primaryKeys: List<String> = ArrayList()
) {
    /**
     * Gets the ShemaTable's rows
     */
    @Exclude
    val rows = SyncRows(this)

    /**
     * Table's schema
     */
    @Exclude
    var schema: SyncSet? = null

    /**
     * Since we don't serializer the reference to the schema, this method will reaffect the correct schema
     */
    fun ensureTable(schema: SyncSet) {
        this.schema = schema
        this.columns?.ensureColumns(this)
        this.rows.ensureRows(this)
    }

    fun load(cursor: Cursor) {
        val readerFieldCount = cursor.columnCount
        if (readerFieldCount == 0 || cursor.count == 0)
            return

        if (this.columns?.isEmpty() == true) {
            for (i in 0 until readerFieldCount) {
                val columnName = cursor.getColumnName(i)
                val columnType = cursor.getType(i).getDataType()
                val dbColumnType = cursor.getType(i).getDbType()
                this.columns?.add(SyncColumn(columnName, dataType = columnType, dbType = dbColumnType.value))
            }
        }

        while (cursor.moveToNext()) {
            val row = newRow()
            for (i in 0 until readerFieldCount) {
                val columnName = cursor.getColumnName(i)
                row[columnName] = cursor.getValue(i)
            }
            this.rows.add(row)
        }
    }

    fun newRow(state: DataRowState = DataRowState.Unchanged): SyncRow {
        val row = SyncRow(this.columns?.size ?: 0).apply {
            rowState = state
            table = this@SyncTable
        }
        return row
    }
}
