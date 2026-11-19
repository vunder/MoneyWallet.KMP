package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal

data class History(val previous: BigDecimal, val current: BigDecimal, val init: Boolean = false) {
    companion object {
        // Unchanged value keeps the pending (previous -> current) pair, so a burst of
        // storage emissions (e.g. income then expense) doesn't cancel earlier animations.
        fun History.mutateWith(newValue: BigDecimal, isFirst: Boolean = false) =
            if (!isFirst && newValue.compareTo(current) == 0) this
            else History(
                current,
                newValue,
                isFirst
            )
    }
}
