package ru.alexeystarchikov.moneywallet.dotmim.sync.setup

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonTransformingSerializer

/**
 * Represents a list of tables to be added to the sync process
 */
@Serializable(with = SetupTablesSerializer::class)
class SetupTables : ArrayList<SetupTable>() {
    /**
     * Get a table by its name
     */
    operator fun get(tableName: String, schemaName: String): SetupTable? {
        if (tableName.isBlank())
            throw Exception("`tableName' parameter in empty ($tableName)")

        val scn = if (schemaName.isBlank()) "" else schemaName
        val table = this.firstOrNull { innerTable ->
            val innerTableSchemaName = if (innerTable.schemaName.isBlank()) "" else innerTable.schemaName
            return@firstOrNull innerTable.tableName.equals(tableName, true) && innerTableSchemaName.equals(scn, true)

        }
        return table
    }
}

object SetupTablesSerializer : JsonTransformingSerializer<List<SetupTable>>(ListSerializer(SetupTable.serializer())) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
            element

    override fun transformSerialize(element: JsonElement): JsonElement =
            element
}
