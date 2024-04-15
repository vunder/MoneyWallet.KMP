package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import java.math.BigDecimal

data class History(val previous: BigDecimal, val current: BigDecimal, val init: Boolean = false) {
    companion object {
        fun History.mutateWith(newValue: BigDecimal) =
            History(
                current,
                newValue,
                init && previous == BigDecimal.ZERO && current == BigDecimal.ZERO
            )
    }
}
