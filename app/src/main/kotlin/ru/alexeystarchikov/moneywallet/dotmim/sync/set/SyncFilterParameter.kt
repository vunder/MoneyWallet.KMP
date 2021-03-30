package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.DbType
import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude

/**
 * Represents a filter parameters
 * @sample @CustomerID int NULL = 12
 */
data class SyncFilterParameter(
        /**
         * Gets or sets the name of the parameter.
         * for SQL, will be named @{ParamterName}
         * for MySql, will be named in_{ParameterName}
         */
        @SerializedName("n")
        var name: String,

        /**
         * Gets of Sets the table name if parameter is a column
         */
        @SerializedName("t")
        var tableName: String,

        /**
         * Gets of Sets the table schema name if parameter is a column
         */
        @SerializedName("s")
        var schemaName: String,

        /**
         * Gets or Sets the parameter db type
         */
        @SerializedName("dt")
        var dbType: DbType?,

        /**
         * Gets or Sets the parameter default value expression.
         * Be careful, must be expresse in data source language
         */
        @SerializedName("dv")
        var defaultValue: String?,

        /**
         * Gets or Sets if the parameter is default null
         */
        @SerializedName("an")
        var allowNull: Boolean = false,

        /**
         * Gets or Sets the parameter max length (if needed)
         */
        @SerializedName("ml")
        var maxLength: Int
) : SyncNamedItem<SyncFilterParameter>() {
    /**
     * Gets the ShemaTable's SyncSchema
     */
    @Exclude
    var schema: SyncSet? = null

    /**
     * Ensure filter parameter as the correct schema (since the property is not serialized)
     */
    fun ensureFilterParameter(schema: SyncSet) {
        this.schema = schema
    }

    override fun getAllNamesProperties(): List<String> =
            listOf(
                    tableName,
                    schemaName,
                    name
            )
}
