package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonTransformingSerializer

@Serializable(with = SyncRelationsSerializer::class)
class SyncRelations() : ArrayList<SyncRelation>() {
    /**
     * Relation's schema
     */
    @Transient
    var schema: SyncSet? = null

    constructor(schema: SyncSet) : this() {
        this.schema = schema
    }

    /**
     * Since we don't serializer the reference to the schema, this method will reaffect the correct schema
     */
    fun ensureRelations(schema: SyncSet) {
        this.schema = schema
        this.forEach { it.ensureRelation(schema) }
    }

    override fun clear() {
        this.forEach { it.clear() }
        super.clear()
    }
}

object SyncRelationsSerializer : JsonTransformingSerializer<List<SyncRelation>>(ListSerializer(SyncRelation.serializer())) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
            element

    override fun transformSerialize(element: JsonElement): JsonElement =
            element
}
