package ru.alexeystarchikov.moneywallet.dotmim.sync

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.*

object PrimitivePolymorphicSerializer : JsonContentPolymorphicSerializer<Any>(Any::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<out Any> {
        return when {
            element.jsonPrimitive.isString -> String.serializer()
            element.jsonPrimitive.booleanOrNull != null -> Boolean.serializer()
            element.jsonPrimitive.intOrNull != null -> Int.serializer()
            element.jsonPrimitive.longOrNull != null -> Long.serializer()
            else -> String.serializer()
        }
    }
}
