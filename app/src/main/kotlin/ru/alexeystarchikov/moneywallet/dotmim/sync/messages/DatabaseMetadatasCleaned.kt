package ru.alexeystarchikov.moneywallet.dotmim.sync.messages

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude

data class DatabaseMetadatasCleaned(
        /**
         * Get the changes selected to be applied for a current table
         */
        @SerializedName("tcs")
        val tables: MutableCollection<TableMetadatasCleaned> = ArrayList(),

        /**
         * Gets or Sets the last timestamp used as the limit to clean the table metadatas. All rows below this limit have beed cleaned.
         */
        @SerializedName("ttl")
        var timestampLimit: Long = 0
) {
    /**
     * Gets the total number of rows cleaned
     */
    @Exclude
    val rowsCleanedCount: Int
        get() = this.tables.sumBy { tcs -> tcs.rowsCleanedCount }

    override fun toString(): String =
            "${this.rowsCleanedCount} rows cleaned."
}
