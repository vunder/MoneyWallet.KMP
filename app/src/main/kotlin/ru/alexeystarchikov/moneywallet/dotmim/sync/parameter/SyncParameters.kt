package ru.alexeystarchikov.moneywallet.dotmim.sync.parameter

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonTransformingSerializer

@Serializable(with = SyncParametersSerializer::class)
class SyncParameters : ArrayList<SyncParameter>()

object SyncParametersSerializer : JsonTransformingSerializer<List<SyncParameter>>(ListSerializer(SyncParameter.serializer())) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
            element

    override fun transformSerialize(element: JsonElement): JsonElement =
            element
}
