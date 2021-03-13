package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncDirection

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
        var originalProvider: String,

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
        var columns: SyncColumns,

        /**
         * Gets or Sets the table primary keys
         */
        @SerializedName("pk")
        var primaryKeys: List<String> = ArrayList()
)
