package ru.alexeystarchikov.moneywallet.dotmim.sync.setup

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncNamedItem

/**
 *  Design a filter clause on Dmtable
 */
data class SetupFilter(
        /**
         * Gets or Sets the name of the table where the filter will be applied (and so the _Changes stored proc)
         */
        @SerializedName("tn")
        var tableName: String,

        /**
         * Gets or Sets the schema name of the table where the filter will be applied (and so the _Changes stored proc)
         */
        @SerializedName("sn")
        var schemaName: String,

        /**
         * Gets the custom joins list, used with custom wheres
         */
        @SerializedName("j")
        var joins: List<SetupFilterJoin> = ArrayList(),

        /**
         * Gets the custom joins list, used with custom wheres
         */
        @SerializedName("cw")
        var customWheres: List<String> = ArrayList(),

        /**
         * Gets the parameters list, used as input in the stored procedure
         */
        @SerializedName("p")
        var parameters: MutableList<SetupFilterParameter> = ArrayList(),

        /**
         * Side where filters list
         */
        @SerializedName("w")
        var wheres: MutableList<SetupFilterWhere> = ArrayList()
): SyncNamedItem<SetupFilter>() {
    override fun getAllNamesProperties(): List<String> =
            listOf(this.tableName, this.schemaName)
}
