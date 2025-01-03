package ru.alexeystarchikov.moneywallet.helpers

import android.annotation.SuppressLint
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.text.SimpleDateFormat
import java.util.TimeZone

object LocalDateTimeSerializer : KSerializer<LocalDateTime> {
    private val oldDateFormat = "yyyy-MM-dd'T'HH:mm:ss.SSSSSSSZZZZZ"
    private val dateFormat = "yyyy-MM-dd'T'HH:mm:ss.SSSSSSSX"

    private val gmtTimeZone = TimeZone.getTimeZone("GMT")

    @SuppressLint("SimpleDateFormat")
    private val simpleDateFormat = SimpleDateFormat(dateFormat).apply { timeZone = gmtTimeZone }
    @SuppressLint("SimpleDateFormat")
    private val oldSimpleDateFormat = SimpleDateFormat(oldDateFormat).apply { timeZone = gmtTimeZone }

    override val descriptor = PrimitiveSerialDescriptor(
        "kotlinx.datetime.LocalDateTime-ru.alexeystarchikov.moneywallet.helpers",
        PrimitiveKind.STRING
    )

    override fun deserialize(decoder: Decoder): LocalDateTime {
        val value = decoder.decodeString()
        val zIndex = value.indexOf('Z')

        if (zIndex == value.length - 1)
            return simpleDateFormat.parse(value)!!.toLocalDateTime()

        return oldSimpleDateFormat.parse(value)!!.toLocalDateTime()
    }

    override fun serialize(encoder: Encoder, value: LocalDateTime) {
        encoder.encodeString(simpleDateFormat.format(value.toDate()))
    }
}