package ru.alexeystarchikov.moneywallet.dotmim.sync.messages

import com.google.gson.annotations.SerializedName

data class TableChangesSelected(
        /**
         * Gets the table name
         */
        @SerializedName("t")
        var tableName: String,

        /**
         * Get or Set the schema used for the DmTableSurrogate
         */
        @SerializedName("s")
        var schemaName: String,

        /**
         * Gets or sets the number of deletes that should be applied to a table during the synchronization session.
         */
        @SerializedName("d")
        var deletes: Int,

        /**
         * Gets or sets the number of updates OR inserts that should be applied to a table during the synchronization session.
         */
        @SerializedName("u")
        var upserts: Int
)
