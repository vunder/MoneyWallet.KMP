package ru.alexeystarchikov.moneywallet.dotmim.sync.batch

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncNamedItem

data class BatchPartTableInfo(
        /**
         * Gets or sets the name of the table that the DmTableSurrogate object represents.
         */
        @SerializedName("n")
        var tableName: String = "",

        /**
         * Get or Set the schema used for the DmTableSurrogate
         */
        @SerializedName("s")
        var schemaName: String? = null,

        /**
         * Tables contained rows count
         */
        @SerializedName("rc")
        var rowsCount: Int = 0
) : SyncNamedItem<BatchPartTableInfo>() {
    override fun getAllNamesProperties(): List<String> =
            listOf(tableName, schemaName ?: "")
}
