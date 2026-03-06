package ru.alexeystarchikov.moneywallet.extensions

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.helpers.roundBy
import ru.alexeystarchikov.moneywallet.helpers.toDouble
import ru.alexeystarchikov.moneywallet.helpers.zero
import ru.alexeystarchikov.moneywallet.models.Currency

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
