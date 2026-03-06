package ru.alexeystarchikov.moneywallet.extensions

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.helpers.roundBy
import ru.alexeystarchikov.moneywallet.helpers.toDouble
import ru.alexeystarchikov.moneywallet.helpers.zero
import ru.alexeystarchikov.moneywallet.models.Currency

fun Currency.formatWith(
    platform: Platform,
    amount: BigDecimal?,
    preserveDecimals: Boolean
): String {
    val amountValue = amount ?: BigDecimal.zero()
    val stringAmount = StringBuilder(
        platform.formatNumber(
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
