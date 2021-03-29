package ru.alexeystarchikov.moneywallet.dotmim.sync.messages

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.DataRowState

/**
 * Summary of table changes applied on a source
 */
data class TableChangesApplied(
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
         * Gets the RowState of the applied rows
         */
        @SerializedName("st")
        var state: DataRowState,

        /**
         * Gets the resolved conflict rows applied count
         */
        @SerializedName("rc")
        var resolvedConflicts: Int,

        /**
         * Gets the rows changes applied count. This count contains resolved conflicts count also
         */
        @SerializedName("a")
        var applied: Int,

        /**
         * Gets the rows changes failed count
         */
        @SerializedName("f")
        var failed: Int,

        /**
         * Gets the total rows count to apply for all tables
         */
        @SerializedName("trc")
        var totalRowsCount: Int,

        /**
         * Gets the total rows count applied on all tables
         */
        @SerializedName("tac")
        var totalAppliedCount: Int
)
