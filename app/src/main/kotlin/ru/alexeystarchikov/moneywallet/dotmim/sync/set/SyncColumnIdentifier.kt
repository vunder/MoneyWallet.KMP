package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class SyncColumnIdentifier(
        @SerializedName("n")
        var columnName: String,

        @SerializedName("t")
        var tableName: String,

        @SerializedName("s")
        var schemaName: String
) : SyncNamedItem<SyncColumnIdentifier>() {
    override fun getAllNamesProperties(): List<String> =
            listOf(tableName, schemaName, columnName)
}
