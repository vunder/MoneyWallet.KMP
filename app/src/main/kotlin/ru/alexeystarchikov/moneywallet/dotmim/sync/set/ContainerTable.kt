package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class ContainerTable(
        @SerializedName("n")
        var tableName: String,

        @SerializedName("s")
        var schemaName: String,

        @SerializedName("r")
        var rows: List<Array<Any?>>
) : SyncNamedItem<ContainerTable>() {
    override fun getAllNamesProperties(): List<String> =
            listOf(tableName, schemaName)
}
