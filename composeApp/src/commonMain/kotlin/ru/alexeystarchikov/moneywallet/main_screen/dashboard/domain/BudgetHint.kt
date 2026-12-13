package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil

/**
 * Budgets widget caption (#87). The stored budget balance is the signed sum of its transactions in the
 * main currency (spending is negative), so remaining = |limit| + balance.
 */
sealed interface BudgetHint {
    /** [days]: days from today to the exclusive period end (null when open-ended); [perDay]: remaining / days rounded down to a whole unit, only when it is > 0. */
    data class Remaining(val amount: BigDecimal, val days: Int?, val perDay: BigDecimal?) : BudgetHint
    data class Overspent(val amount: BigDecimal) : BudgetHint
    data class Upcoming(val start: LocalDate) : BudgetHint

    companion object {
        fun of(limit: BigDecimal, balance: BigDecimal, start: LocalDateTime, end: LocalDateTime?, today: LocalDate): BudgetHint {
            if (today < start.date) return Upcoming(start.date)
            val remaining = limit.abs() + balance
            if (remaining < BigDecimal.ZERO) return Overspent(remaining.abs())
            val days = end?.let { today.daysUntil(it.date) }?.takeIf { it > 0 }
            val perDay = if (days != null && remaining > BigDecimal.ZERO)
                remaining.divide(BigDecimal.fromInt(days), DecimalMode(34, RoundingMode.FLOOR, 0))
                    .takeIf { it > BigDecimal.ZERO }
            else null
            return Remaining(remaining, days, perDay)
        }
    }
}
