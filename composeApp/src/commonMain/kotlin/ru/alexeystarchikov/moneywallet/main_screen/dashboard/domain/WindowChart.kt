package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.plus

/**
 * Window chart (#83): expense over a rolling window ending today, sized by period:
 * WEEK 7 days, MONTH 30 days (per day), YEAR 12 months including the current one (per month).
 */
object WindowChart {
    /** [start, end) — end is the day after today. */
    data class Range(val start: LocalDate, val end: LocalDate)

    /** [start]: the bucket's first day; [amount]: positive expense; [current]: inside the current Dashboard period. */
    data class Bucket(val start: LocalDate, val amount: BigDecimal, val current: Boolean)

    /** [currentFrom]: index of the first bucket in the current period (== size when none). */
    data class Window(val buckets: List<Bucket>, val total: BigDecimal) {
        val currentFrom: Int get() = buckets.indexOfFirst { it.current }.let { if (it < 0) buckets.size else it }
    }

    /** null in DAY mode: the chart is not shown. */
    fun range(period: DashboardPeriod, today: LocalDate): Range? {
        val end = today.plus(1, DateTimeUnit.DAY)
        val start = when (period) {
            DashboardPeriod.DAY -> return null
            DashboardPeriod.WEEK -> today.minus(6, DateTimeUnit.DAY)
            DashboardPeriod.MONTH -> today.minus(29, DateTimeUnit.DAY)
            DashboardPeriod.YEAR -> LocalDate(today.year, today.month, 1).minus(11, DateTimeUnit.MONTH)
        }
        return Range(start, end)
    }

    /** [daily]: positive expense per day; [periodStart]: first day of the current Dashboard period. */
    fun build(period: DashboardPeriod, range: Range, daily: Map<LocalDate, BigDecimal>, periodStart: LocalDate = range.end): Window {
        val byMonth = period == DashboardPeriod.YEAR
        val count = if (byMonth) range.start.monthsUntil(range.end.minus(1, DateTimeUnit.DAY)) + 1 else range.start.daysUntil(range.end)
        val sums = Array(count) { BigDecimal.ZERO }
        daily.forEach { (date, value) ->
            if (date >= range.start && date < range.end) {
                val i = if (byMonth) range.start.monthsUntil(date) else range.start.daysUntil(date)
                sums[i] = sums[i] + value
            }
        }
        val buckets = sums.mapIndexed { i, v ->
            val start = if (byMonth) range.start.plus(i, DateTimeUnit.MONTH) else range.start.plus(i, DateTimeUnit.DAY)
            Bucket(start, v, start >= periodStart)
        }
        return Window(buckets, sums.fold(BigDecimal.ZERO) { a, v -> a + v })
    }
}
