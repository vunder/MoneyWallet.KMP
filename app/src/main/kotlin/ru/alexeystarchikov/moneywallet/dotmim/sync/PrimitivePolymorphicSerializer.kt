package ru.alexeystarchikov.moneywallet.dotmim.sync

import android.util.Base64
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ByteArraySerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.*

object PrimitivePolymorphicSerializer : JsonContentPolymorphicSerializer<Any>(Any::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<out Any> {
        return when {
            element.jsonPrimitive.isString -> {
//                try {
//                    Base64.decode(element.jsonPrimitive.content, Base64.NO_WRAP)
                String.serializer()

            }
            element.jsonPrimitive.booleanOrNull != null -> Boolean.serializer()
            element.jsonPrimitive.intOrNull != null -> Int.serializer()
            element.jsonPrimitive.longOrNull != null -> Long.serializer()
            element.jsonPrimitive.doubleOrNull != null -> Double.serializer()
            element is JsonArray -> ByteArraySerializer()
            else -> String.serializer()
        }
    }
}

object PrimitiveSerializer : KSerializer<Any> {
    private val base64Regex = Regex("^([A-Za-z0-9+/]{4})*([A-Za-z0-9+/]{3}=|[A-Za-z0-9+/]{2}==)?\$")

    @ExperimentalSerializationApi
    @InternalSerializationApi
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("PrimitiveSerializer", PolymorphicKind.SEALED)

    override fun serialize(encoder: Encoder, value: Any) {
        when (value) {
            is String -> encoder.encodeString(value)
            is Boolean -> encoder.encodeBoolean(value)
            is Int -> encoder.encodeInt(value)
            is Long -> encoder.encodeLong(value)
            is Double -> encoder.encodeDouble(value)
            is Float -> encoder.encodeFloat(value)
            is ByteArray -> encoder.encodeString(Base64.encodeToString(value, Base64.NO_WRAP))
            else -> encoder.encodeString(value.toString())
        }
    }

    override fun deserialize(decoder: Decoder): Any {
        val input = decoder as JsonDecoder
        val element = input.decodeJsonElement()

        return when {
            element.jsonPrimitive.isString -> {
                try {
                    if (element.jsonPrimitive.content.isNotBlank() && base64Regex.matches(element.jsonPrimitive.content))
                        Base64.decode(element.jsonPrimitive.content, Base64.NO_WRAP)
                    else
                        element.jsonPrimitive.content
                } catch (exception: Throwable) {
                    element.jsonPrimitive.content
                }
            }
            element.jsonPrimitive.booleanOrNull != null -> element.jsonPrimitive.boolean
            element.jsonPrimitive.intOrNull != null -> element.jsonPrimitive.int
            element.jsonPrimitive.longOrNull != null -> element.jsonPrimitive.long
            element.jsonPrimitive.doubleOrNull != null -> element.jsonPrimitive.double
            element.jsonPrimitive.floatOrNull != null -> element.jsonPrimitive.float
            else -> element.jsonPrimitive.content
        }
    }
}
