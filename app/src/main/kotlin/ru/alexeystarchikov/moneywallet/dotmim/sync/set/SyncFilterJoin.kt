package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.Join

data class SyncFilterJoin(
        @SerializedName("je")
        var joinEnum: Join,

        @SerializedName("tbl")
        var tableName: String,

        @SerializedName("ltbl")
        var leftTableName: String,

        @SerializedName("lcol")
        var leftColumnName: String,

        @SerializedName("rtbl")
        var rightTableName: String,

        @SerializedName("rcol")
        var rightColumnName: String
) : SyncNamedItem<SyncFilterJoin>() {
    /**
     * Gets the ShemaTable's SyncSchema
     */
    var schema: SyncSet? = null

    /**
     * Ensure filter parameter as the correct schema (since the property is not serialized)
     */
    fun ensureFilterJoin(schema: SyncSet) {
        this.schema = schema
    }

    override fun getAllNamesProperties(): List<String> =
            listOf(
                    this.joinEnum.toString(),
                    tableName,
                    leftColumnName,
                    leftTableName,
                    rightColumnName,
                    rightTableName
            )
}
