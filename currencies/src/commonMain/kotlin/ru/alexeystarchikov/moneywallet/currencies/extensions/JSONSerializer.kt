package ru.alexeystarchikov.moneywallet.currencies.extensions

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import ru.alexeystarchikov.moneywallet.currencies.domain.Cache
import ru.alexeystarchikov.moneywallet.currencies.domain.TwoWayTransform
import kotlin.reflect.typeOf

internal class JSONSerializer<Value : Any>(private val serializer: KSerializer<Value>) :
    TwoWayTransform<String, Value> {
    @Suppress("EXPERIMENTAL_API_USAGE")
    private val json = Json

    override fun transform(value: String): Value {
        return json.decodeFromString(serializer, value)
    }

    override fun inverseTransform(mappedValue: Value): String {
        return json.encodeToString(serializer, mappedValue)
    }
}

@Suppress("unused")
internal fun <Key : Any, Value : Any> Cache<Key, String>.jsonSerializer(serializer: KSerializer<Value>) =
    this.valueTransform(JSONSerializer(serializer))

@Suppress("unused", "EXPERIMENTAL_API_USAGE_ERROR", "UNCHECKED_CAST")
internal inline fun <Key : Any, reified Value : Any> Cache<Key, String>.jsonSerializer() =
    jsonSerializer(serializer(typeOf<Value>()) as KSerializer<Value>)
