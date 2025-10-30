package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.DateTimeComponents
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object LocalDateTimeSerializer : KSerializer<LocalDateTime> {
    //    private val oldDateFormat = "yyyy-MM-dd'T'HH:mm:ss.SSSSSSSZZZZZ"
//    private val dateFormat = "yyyy-MM-dd'T'HH:mm:ss.SSSSSSSX"

//    private val gmtTimeZone = TimeZone.getTimeZone("GMT")

    //    private val simpleDateFormat = SimpleDateFormat(dateFormat).apply { timeZone = gmtTimeZone }
//    private val simpleDateFormat = LocalDateTime.Format { byUnicodePattern(dateFormat) }
//    @SuppressLint("SimpleDateFormat")
//    private val oldSimpleDateFormat = SimpleDateFormat(oldDateFormat).apply { timeZone = gmtTimeZone }

    override val descriptor = PrimitiveSerialDescriptor(
        "kotlinx.datetime.LocalDateTime-ru.alexeystarchikov.moneywallet.helpers",
        PrimitiveKind.STRING
    )

    override fun deserialize(decoder: Decoder): LocalDateTime {
        val value = decoder.decodeString()
        return DateTimeComponents.Formats.ISO_DATE_TIME_OFFSET.parse(value)
            .toLocalDateTime()
    }

    override fun serialize(encoder: Encoder, value: LocalDateTime) {
        val dateString = LocalDateTime.Formats.ISO.format(value) + 'Z'
        encoder.encodeString(dateString)
    }
}