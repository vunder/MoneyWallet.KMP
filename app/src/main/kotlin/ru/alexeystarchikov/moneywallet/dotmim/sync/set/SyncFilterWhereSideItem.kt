package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude

data class SyncFilterWhereSideItem(
        @SerializedName("c")
        var columnName: String,

        @SerializedName("t")
        var tableName: String,

        @SerializedName("s")
        var schemaName: String,

        @SerializedName("p")
        var parameterName: String
):SyncNamedItem<SyncFilterWhereSideItem>() {
    /**
     * Gets the ShemaTable's SyncSchema
     */
    @Exclude
    var schema: SyncSet? = null

    /**
     * Ensure filter parameter as the correct schema (since the property is not serialized)
     */
    fun ensureFilterWhereSideItem(schema: SyncSet) {
        this.schema = schema
    }

    override fun getAllNamesProperties(): List<String> =
            listOf(
                    tableName,
                    schemaName,
                    columnName,
                    parameterName
            )
}
