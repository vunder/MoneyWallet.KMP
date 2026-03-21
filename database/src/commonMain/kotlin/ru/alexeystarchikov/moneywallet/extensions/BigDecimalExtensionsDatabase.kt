package ru.alexeystarchikov.moneywallet.extensions

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.models.Currency

fun BigDecimal?.formatWith(
    platform: Platform,
    currency: Currency,
    preserveDecimals: Boolean
): String =
    platform.format(this, currency.digits, currency.isPrefix, currency.suffix, preserveDecimals)
