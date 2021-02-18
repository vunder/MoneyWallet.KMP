package ru.alexeystarchikov.moneywallet.synchronization.data.service

import com.google.gson.*
import java.lang.reflect.Type

class EnumByNameAdapter<T> : JsonDeserializer<T>, JsonSerializer<T>
        where T : Enum<T> {
    private var values: Map<String, T>? = null

    override fun deserialize(
            json: JsonElement, type: Type, context: JsonDeserializationContext
    ): T? =
            (values ?: @Suppress("UNCHECKED_CAST") (type as Class<T>).enumConstants
                    .associateBy { it.name }.also { values = it })[json.asString]

    override fun serialize(
            src: T, type: Type, context: JsonSerializationContext
    ): JsonElement = JsonPrimitive(src.name)
}
