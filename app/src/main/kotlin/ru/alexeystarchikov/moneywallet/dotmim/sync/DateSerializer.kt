package ru.alexeystarchikov.moneywallet.dotmim.sync

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.text.SimpleDateFormat
import java.util.*

object DateSerializer: KSerializer<Date> {
    override val descriptor = PrimitiveSerialDescriptor("Date", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): Date {
        //yyyy-MM-ddT''HH:mm:ss.SSSSSSS(+/-)HH:mm
        //Z
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSSSSS(+/-)HH:mm", Locale.getDefault()).parse(decoder.decodeString())!!
    }

    override fun serialize(encoder: Encoder, value: Date) {
        encoder.encodeString(SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSSSSS(+/-)HH:mm", Locale.getDefault()).format(value))
    }
}
