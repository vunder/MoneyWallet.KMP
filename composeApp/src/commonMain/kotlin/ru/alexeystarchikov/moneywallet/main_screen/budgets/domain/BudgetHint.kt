package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil

/**
 * Budget caption (#87). The stored budget balance is the signed sum of its transactions in the
 * main currency (spending is negative), so remaining = |limit| + balance. For an income budget it is the amount
 * still to be earned, without an amount per day.
 */
sealed interface BudgetHint {
    val amount: BigDecimal

    /** Days from today to the exclusive period end (null when open-ended) */
    val days: Int?

    /** [perDay]: remaining / days rounded down to a whole unit, only when it is > 0. */
    data class Remaining(override val amount: BigDecimal, override val days: Int?, val perDay: BigDecimal?) : BudgetHint
    data class Overspent(override val amount: BigDecimal, override val days: Int?) : BudgetHint

    companion object {
        fun of(limit: BigDecimal, balance: BigDecimal, end: LocalDateTime?, today: LocalDate): BudgetHint {
            val isIncome = BudgetUiModel.isIncome(limit, balance)
            val remaining = if (isIncome) (limit - balance).coerceAtLeast(BigDecimal.ZERO) else limit.abs() + balance
            val days = end?.let { today.daysUntil(it.date) }?.takeIf { it > 0 }
            if (remaining < BigDecimal.ZERO) return Overspent(remaining.abs(), days)
            val perDay = if (days != null && remaining > BigDecimal.ZERO && (limit <= BigDecimal.ZERO || balance < BigDecimal.ZERO))
                remaining.divide(BigDecimal.fromInt(days), DecimalMode(34, RoundingMode.FLOOR, 0))
                    .takeIf { it > BigDecimal.ZERO }
            else null
            return Remaining(remaining, days, perDay)
        }
    }
}
