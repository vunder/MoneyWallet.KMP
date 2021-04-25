package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonTransformingSerializer

@Serializable(with = SyncFilterWhereSideItemsSerializer::class)
class SyncFilterWhereSideItems : ArrayList<SyncFilterWhereSideItem>() {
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

        this.forEach { it.ensureFilterWhereSideItem(schema)}
    }
}

object SyncFilterWhereSideItemsSerializer : JsonTransformingSerializer<List<SyncFilterWhereSideItem>>(ListSerializer(SyncFilterWhereSideItem.serializer())) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
            element

    override fun transformSerialize(element: JsonElement): JsonElement =
            element
}
