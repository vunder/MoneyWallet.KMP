package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonTransformingSerializer

@Serializable(with = SyncFilterJoinsSerializer::class)
class SyncFilterJoins : ArrayList<SyncFilterJoin>() {
    /**
     * Filter's schema
     */
    @Transient
    var schema: SyncSet? = null

    /**
     * Since we don't serializer the reference to the schema, this method will reaffect the correct schema
     */
    fun ensureFilters(schema: SyncSet) {
        this.schema = schema

        this.forEach { it.ensureFilterJoin(schema) }
    }
}

object SyncFilterJoinsSerializer : JsonTransformingSerializer<List<SyncFilterJoin>>(ListSerializer(SyncFilterJoin.serializer())) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
            element

    override fun transformSerialize(element: JsonElement): JsonElement =
            element
}
