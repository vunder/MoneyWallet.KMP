package ru.alexeystarchikov.moneywallet.calendar.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import kotlin.math.abs
import kotlin.math.round

/** A signed amount that fits a day cell: no currency and decimals, one decimal of thousands and millions */
internal fun BigDecimal.toShortText(platform: Platform): String {
    val amount = toDouble()
    val absolute = abs(amount)
    val (value, suffix) = when {
        absolute < 999.5 -> round(absolute) to ""
        absolute < 999_950 -> round(absolute / 100) / 10 to "k"
        else -> round(absolute / 100_000) / 10 to "M"
    }
    val sign = when {
        value == 0.0 -> ""
        amount > 0 -> "+"
        else -> "-"
    }
    return sign + platform.formatNumber(value) + suffix
}
