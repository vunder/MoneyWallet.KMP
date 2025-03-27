package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object LocalDateTimeSerializer : KSerializer<LocalDateTime> {
    //    private val oldDateFormat = "yyyy-MM-dd'T'HH:mm:ss.SSSSSSSZZZZZ"
    private val dateFormat =
        LocalDateTime.Format { byUnicodePattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSSSX") }

//    @SuppressLint("SimpleDateFormat")
//    private val oldSimpleDateFormat = SimpleDateFormat(oldDateFormat).apply { timeZone = gmtTimeZone }

    override val descriptor = PrimitiveSerialDescriptor(
        "kotlinx.datetime.LocalDateTime-ru.alexeystarchikov.moneywallet.helpers",
        PrimitiveKind.STRING
    )

    override fun deserialize(decoder: Decoder): LocalDateTime {
        val value = decoder.decodeString()

        return dateFormat.parse(value)
    }

    override fun serialize(encoder: Encoder, value: LocalDateTime) {
        encoder.encodeString(dateFormat.format(value))
    }
}