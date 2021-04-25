package ru.alexeystarchikov.moneywallet.dotmim.sync.setup

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonTransformingSerializer

@Serializable(with = SetupFiltersSerializer::class)
class SetupFilters : ArrayList<SetupFilter>()

object SetupFiltersSerializer : JsonTransformingSerializer<List<SetupFilter>>(ListSerializer(SetupFilter.serializer())) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
            element

    override fun transformSerialize(element: JsonElement): JsonElement =
            element
}
