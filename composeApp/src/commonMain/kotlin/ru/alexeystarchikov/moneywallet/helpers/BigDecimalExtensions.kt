package ru.alexeystarchikov.moneywallet.helpers

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.serialization.kotlinx.bigdecimal.BigDecimalArraySerializer
import kotlinx.serialization.json.Json

fun BigDecimal.roundBy(decimalPoints: Int): BigDecimal = this.scale(decimalPoints.toLong())

fun BigDecimal.convertToString() = Json.encodeToString(BigDecimalArraySerializer, this)

fun String.convertToBigDecimal(): BigDecimal =
    Json.decodeFromString(BigDecimalArraySerializer, this)

inline fun <T> Iterable<T>.sumBigDecimal(selector: (T) -> BigDecimal): BigDecimal {
    var sum: BigDecimal = BigDecimal.ZERO
    for (element in this) {
        sum += selector(element)
    }
    return sum
}

inline fun BigDecimal.min(other: BigDecimal) = if (this < other) this else other
inline fun BigDecimal.max(other: BigDecimal) = if (this > other) this else other

inline fun BigDecimal.toDouble() = this.doubleValue(false)
inline fun BigDecimal.toFloat() = this.floatValue(false)
inline fun BigDecimal.toInt() = this.intValue(false)