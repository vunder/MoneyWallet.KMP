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
    fun clone(): SyncColumnIdentifier =
            SyncColumnIdentifier(
                    this.columnName,
                    this.tableName,
                    this.schemaName
            )

    override fun getAllNamesProperties(): List<String> =
            listOf(tableName, schemaName, columnName)
}
