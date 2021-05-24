package ru.alexeystarchikov.moneywallet.dotmim.sync

import android.annotation.SuppressLint
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.text.SimpleDateFormat
import java.util.*

object DateSerializer : KSerializer<Date> {
    private const val dateFormat = "yyyy-MM-dd'T'HH:mm:ss.SSSSSSSX"
    override val descriptor = PrimitiveSerialDescriptor("Date", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): Date =
        simpleDateFormat.parse(decoder.decodeString())!!

    override fun serialize(encoder: Encoder, value: Date) =
            encoder.encodeString(simpleDateFormat.format(value))

    private val gmtTimeZone = TimeZone.getTimeZone("GMT")
    @SuppressLint("SimpleDateFormat")
    private val simpleDateFormat = SimpleDateFormat(dateFormat).apply { timeZone = gmtTimeZone }
}
