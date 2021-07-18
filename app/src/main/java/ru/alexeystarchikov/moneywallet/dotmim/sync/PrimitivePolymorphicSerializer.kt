package ru.alexeystarchikov.moneywallet.dotmim.sync

import android.annotation.SuppressLint
import android.os.Build
import android.util.Base64
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.*
import java.text.SimpleDateFormat
import java.util.*

object PrimitiveSerializer : KSerializer<Any> {
    private val base64Regex = Regex("^([A-Za-z0-9+/]{4})*([A-Za-z0-9+/]{3}=|[A-Za-z0-9+/]{2}==)?\$")
    private val uuidRegex =
        Regex("^(\\{)?[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}(\\})?$")
    private val dateRegex =
        Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}\$")
    private val dateZoneRegex =
        Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}\\..?\$")

    private val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    private const val dateFormat = "yyyy-MM-dd'T'HH:mm:ss"

    private val dateZoneFormat =
        // SDK 24
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSSX"
        else
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSSZZZZZ"

    private val gmtTimeZone = TimeZone.getTimeZone("GMT")

    @SuppressLint("SimpleDateFormat")
    private val simpleDateFormat = SimpleDateFormat(dateFormat).apply { timeZone = gmtTimeZone }
    @SuppressLint("SimpleDateFormat")
    private val simpleDateZoneFormat = SimpleDateFormat(dateZoneFormat).apply { timeZone = gmtTimeZone }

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
            is UUID -> encoder.encodeString(value.toString().uppercase())
            is Date -> encoder.encodeString(simpleDateFormat.format(value))
            else -> encoder.encodeString(value.toString())
        }
    }

    override fun deserialize(decoder: Decoder): Any {
        val input = decoder as JsonDecoder
        val element = input.decodeJsonElement()

        return when {
            element.jsonPrimitive.isString -> {
                when {
                    element.jsonPrimitive.content.isBlank() ->
                        element.jsonPrimitive.content
                    base64Regex.matches(element.jsonPrimitive.content) ->
                        try {
                            Base64.decode(element.jsonPrimitive.content, Base64.NO_WRAP)
                        } catch (exception: Throwable) {
                            element.jsonPrimitive.content
                        }
                    uuidRegex.matches(element.jsonPrimitive.content) ->
                        try {
                            UUID.fromString(element.jsonPrimitive.content)
                        } catch (exception: Throwable) {
                            element.jsonPrimitive.content
                        }
                    dateRegex.matches(element.jsonPrimitive.content) ->
                        try {
                            sdf.format(simpleDateFormat.parse(element.jsonPrimitive.content)!!)
                        } catch (exception: Throwable) {
                            element.jsonPrimitive.content
                        }
                    dateZoneRegex.matches(element.jsonPrimitive.content) ->
                        try {
                            sdf.format(simpleDateZoneFormat.parse(element.jsonPrimitive.content)!!)
                        } catch (exception: Throwable) {
                            element.jsonPrimitive.content
                        }
                    else ->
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
