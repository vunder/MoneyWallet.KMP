package ru.alexeystarchikov.moneywallet.dotmim.sync.messages

import com.google.gson.annotations.SerializedName

data class TableMetadatasCleaned(
        /**
         * Gets or sets the name of the table that the DmTableSurrogate object represents.
         */
        @SerializedName("tn")
        var tableName: String,

        /**
         * Get or Set the schema used for the DmTableSurrogate
         */
        @SerializedName("sn")
        var schemaName: String,

        /**
         * Gets or Sets the last timestamp used as the limit to clean the table metadatas. All rows below this limit have beed cleaned.
         */
        @SerializedName("ttl")
        var timestampLimit: Long,

        /**
         * Gets or Sets the metadatas rows count, that have been cleaned
         */
        @SerializedName("rcc")
        var rowsCleanedCount: Int
)
