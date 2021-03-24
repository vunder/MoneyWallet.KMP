package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude

/**
 * Design a filter clause on Dmtable
 */
data class SyncFilter(
        @SerializedName("t")
        var tableName: String,

        @SerializedName("s")
        var schemaName: String,

        /**
         * Gets or Sets the parameters list, used as input in the stored procedure
         */
        @SerializedName("p")
        var parameters: SyncFilterParameters = SyncFilterParameters(),

        /**
         * Gets or Sets side where filters list
         */
        @SerializedName("w")
        var wheres: SyncFilterWhereSideItems = SyncFilterWhereSideItems(),

        /**
         * Gets or Sets side where filters list
         */
        @SerializedName("j")
        var joins: SyncFilterJoins = SyncFilterJoins(),

        /**
         * Gets or Sets customs where
         */
        @SerializedName("cw")
        var customWheres: List<String> = ArrayList(),

        /**
         * Gets the ShemaFilter's SyncSchema
         */
        @Exclude
        var schema: SyncSet? = null
) : SyncNamedItem<SyncFilter>() {

    /**
     * Ensure filter has the correct schema (since the property is not serialized
     */
    fun ensureFilter(schema: SyncSet) {
        this.schema = schema

        this.parameters.ensureFilters(schema);
        this.wheres.ensureFilters(schema);
        this.joins.ensureFilters(schema);
    }

    /**
     * Clone the SyncFilter
     */
    fun clone(): SyncFilter =
            SyncFilter(this.tableName, this.schemaName)

    fun clear() {
        this.schema = null
    }

    override fun getAllNamesProperties(): List<String> =
            listOf(tableName, schemaName)
}
