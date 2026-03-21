package ru.alexeystarchikov.moneywallet.extensions

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.Platform

fun Platform.format(
    value: BigDecimal?,
    digits: Int,
    isPrefix: Boolean,
    suffix: String?,
    preserveDecimals: Boolean
): String {
    val amountValue = value ?: BigDecimal.zero()
    val stringAmount = StringBuilder(
        formatNumber(
            try {
                amountValue.roundBy(digits).toDouble()
            } catch (_: Throwable) {
                amountValue.toDouble()
            },
            if (preserveDecimals) digits else null
        )
    )
    if (isPrefix) {
        stringAmount.insert(0, suffix)
    } else {
        stringAmount.append(suffix)
    }
    return stringAmount.toString()
}
