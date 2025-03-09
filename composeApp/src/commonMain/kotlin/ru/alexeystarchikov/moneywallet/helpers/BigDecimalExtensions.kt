package ru.alexeystarchikov.moneywallet.helpers

import java.math.BigDecimal

fun BigDecimal.roundBy(decimalPoints: Int): BigDecimal {
    val scaled = this.scaleByPowerOfTen(decimalPoints).toLong()
    return BigDecimal.valueOf(scaled).scaleByPowerOfTen(-decimalPoints).stripTrailingZeros()
}