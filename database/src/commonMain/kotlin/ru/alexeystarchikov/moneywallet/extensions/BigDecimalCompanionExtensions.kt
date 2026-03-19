package ru.alexeystarchikov.moneywallet.extensions

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter

fun BigDecimal.Companion.zero() = BigDecimal.fromInt(0, BigDecimalTypeConverter.DECIMAL_MODE)

fun BigDecimal.toDouble() = this.doubleValue(false)
