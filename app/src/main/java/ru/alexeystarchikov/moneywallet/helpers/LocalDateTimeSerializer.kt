package ru.alexeystarchikov.moneywallet.helpers

import android.annotation.SuppressLint
import android.os.Build
import com.mimetis.dotmim.sync.DateSerializer
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.text.SimpleDateFormat
import java.util.TimeZone
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

object LocalDateTimeSerializer : KSerializer<LocalDateTime> {
    private val shortDateFormat = "yyyy-MM-dd'T'HH:mm:ss.SSSSSSSZ"
    private val dateFormat = "yyyy-MM-dd'T'HH:mm:ss.SSSSSSSZZZZZ"

    private val gmtTimeZone = TimeZone.getTimeZone("GMT")

    @SuppressLint("SimpleDateFormat")
    private val simpleDateFormat = SimpleDateFormat(dateFormat).apply { timeZone = gmtTimeZone }
    @SuppressLint("SimpleDateFormat")
    private val shortSimpleDateFormat = SimpleDateFormat(dateFormat).apply { timeZone = gmtTimeZone }

    override val descriptor = PrimitiveSerialDescriptor(
        "kotlinx.datetime.LocalDateTime-ru.alexeystarchikov.moneywallet.helpers",
        PrimitiveKind.STRING
    )

    override fun deserialize(decoder: Decoder): LocalDateTime {
        val value = decoder.decodeString()

        if (value.length == shortDateFormat.length)
            return shortSimpleDateFormat.parse(value)!!.toLocalDateTime()

        return simpleDateFormat.parse(value)!!.toLocalDateTime()
    }

    override fun serialize(encoder: Encoder, value: LocalDateTime) {
        encoder.encodeString(simpleDateFormat.format(value.toDate()))
    }
}