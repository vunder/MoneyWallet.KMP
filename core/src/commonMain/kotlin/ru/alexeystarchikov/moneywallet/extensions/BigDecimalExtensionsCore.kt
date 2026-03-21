package ru.alexeystarchikov.moneywallet.extensions

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode

val DECIMAL_MODE = DecimalMode(30, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO, 10)

fun BigDecimal.Companion.zero() = BigDecimal.fromInt(0, DECIMAL_MODE)

fun BigDecimal.toDouble() = this.doubleValue(false)

//fun BigDecimal.roundBy(decimalPoints: Int): BigDecimal = this.scale(decimalPoints.toLong())
fun BigDecimal.roundBy(decimalPoints: Int): BigDecimal = this.roundToDigitPositionAfterDecimalPoint(
    decimalPoints.toLong(),
    RoundingMode.ROUND_HALF_TO_ODD
)
