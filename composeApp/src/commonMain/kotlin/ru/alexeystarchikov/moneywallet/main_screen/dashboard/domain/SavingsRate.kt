package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode

/** Savings rate: (income - expense) / income, as a whole percent. See GLOSSARY.md. */
object SavingsRate {
    /** Lowest value shown as is; anything below is shown as "< -999%". */
    const val FLOOR = -999

    private const val MINUS = '\u2212'
    private val HUNDRED = BigDecimal.fromInt(100)
    private val MODE = DecimalMode(40, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO, 0)

    /**
     * Whole percent rounded half away from zero, or null when undefined (income <= 0).
     * Values below [FLOOR] are reported as FLOOR - 1 so they never overflow Int.
     */
    fun percent(income: BigDecimal, expense: BigDecimal): Int? {
        if (income <= BigDecimal.ZERO) return null
        val rate = (income - expense.abs()).multiply(HUNDRED).divide(income, MODE)
        return if (rate < BigDecimal.fromInt(FLOOR)) FLOOR - 1 else rate.intValue(exactRequired = false)
    }

    fun format(percent: Int): String = when {
        percent < FLOOR -> "< ${MINUS}${-FLOOR}%"
        percent < 0 -> "${MINUS}${-percent}%"
        else -> "${percent}%"
    }
}
