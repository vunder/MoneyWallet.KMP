package ru.alexeystarchikov.moneywallet.synchronization.data

import com.google.gson.*
import java.lang.reflect.Type

interface EnumWithValue {
    val value: Int
}

class EnumByValueAdapter<T> : JsonDeserializer<T>, JsonSerializer<T>
        where T : Enum<T>, T : EnumWithValue {
    private var values: Map<Int, T>? = null

    override fun deserialize(
            json: JsonElement, type: Type, context: JsonDeserializationContext
    ): T? =
            (values ?: @Suppress("UNCHECKED_CAST") (type as Class<T>).enumConstants
                    .associateBy { it.value }.also { values = it })[json.asInt]

    override fun serialize(
            src: T, type: Type, context: JsonSerializationContext
    ): JsonElement = JsonPrimitive(src.value)
}
