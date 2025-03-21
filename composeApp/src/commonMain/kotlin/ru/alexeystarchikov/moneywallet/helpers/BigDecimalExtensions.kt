package ru.alexeystarchikov.moneywallet.helpers

import java.math.BigDecimal
import java.math.BigInteger

fun BigDecimal.roundBy(decimalPoints: Int): BigDecimal {
    val scaled = this.scaleByPowerOfTen(decimalPoints).toLong()
    return BigDecimal.valueOf(scaled).scaleByPowerOfTen(-decimalPoints).stripTrailingZeros()
}

fun BigDecimal.convertToString() = "${this.unscaledValue()}|${this.scale()}"

fun String.convertToBigDecimal(): BigDecimal {
    val parts = this.split('|')
    return BigDecimal(BigInteger(parts[0]), parts[1].toInt())
}