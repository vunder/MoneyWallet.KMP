package ru.alexeystarchikov.moneywallet.extensions

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.ionspin.kotlin.bignum.serialization.kotlinx.bigdecimal.BigDecimalArraySerializer
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.math.pow

//fun BigDecimal.roundBy(decimalPoints: Int): BigDecimal = this.scale(decimalPoints.toLong())
fun BigDecimal.roundBy(decimalPoints: Int): BigDecimal = this.roundToDigitPositionAfterDecimalPoint(
    decimalPoints.toLong(),
    RoundingMode.ROUND_HALF_TO_ODD
)

fun BigDecimal.stripTrailingZeros(): BigDecimal {
    val decimalIndex = this.toStringExpanded().indexOf('.')
    if (decimalIndex > 0) {
        val trimmedLength = this.significand.toString().trimEnd('0').length
        val stripLength = this.significand.numberOfDecimalDigits() - trimmedLength
        return this.scale(this.numberOfDecimalDigits() - decimalIndex - stripLength)
    } else {
        return this
    }
}

fun BigDecimal.convertToString() = Json.encodeToString(BigDecimalArraySerializer, this)

fun String.convertToBigDecimal(): BigDecimal =
    if (this.contains('|')) {
        val items = this.split('|')
        val num = items[0].toDoubleOrNull() ?: 0.0
        val scale = items[1].toIntOrNull() ?: 1
        BigDecimal.fromDouble(num * 10.0.pow(-scale), BigDecimalTypeConverter.DECIMAL_MODE)
    } else {
        Json.decodeFromString(BigDecimalArraySerializer, this)
    }

inline fun <T> Iterable<T>.sumBigDecimal(selector: (T) -> BigDecimal): BigDecimal {
    var sum: BigDecimal = BigDecimal.zero()
    for (element in this) {
        sum += selector(element)
    }
    return sum
}

fun BigDecimal.min(other: BigDecimal) = if (this < other) this else other
fun BigDecimal.max(other: BigDecimal) = if (this > other) this else other

fun BigDecimal.toDouble() = this.doubleValue(false)
fun BigDecimal.toFloat() = this.floatValue(false)
fun BigDecimal.toInt() = this.intValue(false)

fun BigDecimal.Companion.zero() = BigDecimal.fromInt(0, BigDecimalTypeConverter.DECIMAL_MODE)

fun BigDecimal?.formatWith(
    platform: Platform,
    currency: Currency,
    preserveDecimals: Boolean
): String {
    val amountValue = this ?: BigDecimal.zero()
    val stringAmount = StringBuilder(
        platform.formatNumber(
            try {
                amountValue.roundBy(currency.digits).toDouble()
            } catch (_: Throwable) {
                amountValue.toDouble()
            },
            if (preserveDecimals) currency.digits else null
        )
    )
    if (currency.isPrefix) {
        stringAmount.insert(0, currency.suffix)
    } else {
        stringAmount.append(currency.suffix)
    }
    return stringAmount.toString()
}
