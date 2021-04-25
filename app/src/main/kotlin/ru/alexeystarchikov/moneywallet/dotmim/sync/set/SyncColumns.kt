package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonTransformingSerializer

@Serializable(with = SyncColumnsSerializer::class)
class SyncColumns() : ArrayList<SyncColumn>() {
    /**
     * Column's schema
     */
    @Transient
    var table: SyncTable? = null

    constructor(table: SyncTable) : this() {
        this.table = table
    }

    fun ensureColumns(table: SyncTable) {
        this.table = table
    }

    /**
     * Get a Column by its name
     */
    operator fun get(columnName: String): SyncColumn? =
            this.firstOrNull { c -> c.columnName.equals(columnName, true) }

    override fun clear() {
        //this.forEach { it.clear() }
        super.clear()
    }
}

object SyncColumnsSerializer : JsonTransformingSerializer<List<SyncColumn>>(ListSerializer(SyncColumn.serializer())) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
            element

    override fun transformSerialize(element: JsonElement): JsonElement =
            element
}
