package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Day chart (#84), DAY mode only: expense per day for the 13 previous days and today,
 * with the average of the 13 previous days (empty days count as 0, today excluded).
 */
object DayChart {
    const val PAST_DAYS = 13

    /** [bars]: positive expense per day, oldest first, today last. */
    data class Day(val bars: List<BigDecimal>, val today: BigDecimal, val average: BigDecimal)

    /** [start, end): end is the day after today. */
    fun range(today: LocalDate) = WindowChart.Range(today.minus(PAST_DAYS, DateTimeUnit.DAY), today.plus(1, DateTimeUnit.DAY))

    /** [daily]: positive expense per day; days outside the range are ignored. */
    fun build(today: LocalDate, daily: Map<LocalDate, BigDecimal>): Day {
        val start = range(today).start
        val bars = List(PAST_DAYS + 1) { daily[start.plus(it, DateTimeUnit.DAY)] ?: BigDecimal.ZERO }
        val past = bars.take(PAST_DAYS).fold(BigDecimal.ZERO) { a, v -> a + v }
        val average = past.divide(BigDecimal.fromInt(PAST_DAYS), DecimalMode(34, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO, 2))
        return Day(bars, bars.last(), average)
    }
}
