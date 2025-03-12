package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.math.BigDecimal
import java.math.BigInteger

object BigDecimalSerializer : KSerializer<BigDecimal> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("ru.alexeystarchikov.moneywallet.helpers-BigDecimal", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: BigDecimal) {
        encoder.encodeString("${value.unscaledValue()}|${value.scale()}")
    }

    override fun deserialize(decoder: Decoder): BigDecimal {
        val parts = decoder.decodeString().split('|')
        return BigDecimal(BigInteger(parts[0]), parts[1].toInt())
    }
}
