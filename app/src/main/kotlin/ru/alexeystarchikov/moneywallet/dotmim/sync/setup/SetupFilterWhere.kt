package ru.alexeystarchikov.moneywallet.dotmim.sync.setup

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncNamedItem

@Serializable
data class SetupFilterWhere(
        @SerialName("tn")
        var tableName: String,

        @SerialName("sn")
        var schemaName: String = "",

        @SerialName("cn")
        var columnName: String,

        @SerialName("pn")
        var parameterName: String
) : SyncNamedItem<SetupFilterWhere>() {
    override fun getAllNamesProperties(): List<String> =
            listOf(tableName, schemaName, columnName, parameterName)
}
