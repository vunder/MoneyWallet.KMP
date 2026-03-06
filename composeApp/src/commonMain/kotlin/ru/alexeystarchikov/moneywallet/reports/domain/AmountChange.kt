package ru.alexeystarchikov.moneywallet.reports.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.zero

class AmountChange private constructor(
    val value: BigDecimal,
    val percentage: BigDecimal,
    val isPositive: Boolean
) {
    val isZero: Boolean
        get() = this == zero || value.isZero() || percentage.isZero()

    companion object {
        fun from(value: BigDecimal, base: BigDecimal): AmountChange {
            val percentage = value.divide(base).multiply(BigDecimal.fromInt(100))
            return AmountChange(
                value.abs(),
                percentage.abs(),
                percentage.isPositive
            )
        }

        fun full(value: BigDecimal): AmountChange =
            AmountChange(
                value.abs(),
                BigDecimal.fromInt(100),
                value.isPositive
            )

        val zero = AmountChange(BigDecimal.zero(), BigDecimal.zero(), false)
    }
}
