package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.helpers.isoWeekNumber

/**
 * Pace chart (#82): cumulative expense of the current Dashboard period against the previous one.
 * Buckets are days (WEEK, MONTH) or months (YEAR). The current line ends today; the comparison
 * mark is today's bucket, clipped to the previous period's last bucket.
 */
object PaceChart {
    /** Current period [currentStart, currentEnd) and the one before it [previousStart, currentStart). */
    data class Bounds(val currentStart: LocalDate, val currentEnd: LocalDate, val previousStart: LocalDate) {
        val previousEnd: LocalDate get() = currentStart
    }

    sealed interface Mark {
        /** "by day N of last month" */
        data class DayOfMonth(val day: Int) : Mark
        /** "by <weekday> last week" */
        data class Weekday(val day: DayOfWeek) : Mark
        /** "by <month> last year" */
        data class Month(val month: kotlinx.datetime.Month) : Mark
    }

    data class Pace(
        /** Cumulative positive expense per bucket up to and including today; empty when nothing spent yet. */
        val current: List<BigDecimal>,
        /** Cumulative positive expense per bucket over the whole previous period. */
        val previous: List<BigDecimal>,
        val currentTotal: BigDecimal,
        val previousAtMark: BigDecimal,
        val mark: Mark,
        /** Buckets on the x axis: the longer of the two periods. */
        val bucketCount: Int
    ) {
        val isCurrentEmpty: Boolean get() = current.isEmpty()
    }

    /** ISO week of the week's middle, so a Sunday-first week gets the number of its Mon–Sat. */
    fun weekNumber(weekStart: LocalDate): Int = weekStart.plus(3, DateTimeUnit.DAY).isoWeekNumber()

    /** null in DAY mode: the Pace chart is not shown. */
    fun bounds(period: DashboardPeriod, currentStart: LocalDate, currentEnd: LocalDate): Bounds? {
        val previousStart = when (period) {
            DashboardPeriod.DAY -> return null
            DashboardPeriod.WEEK -> currentStart.minus(1, DateTimeUnit.WEEK)
            DashboardPeriod.MONTH -> currentStart.minus(1, DateTimeUnit.MONTH)
            DashboardPeriod.YEAR -> currentStart.minus(1, DateTimeUnit.YEAR)
        }
        return Bounds(currentStart, currentEnd, previousStart)
    }

    /** [daily]: positive expense per day, covering both periods. */
    fun build(period: DashboardPeriod, bounds: Bounds, today: LocalDate, daily: Map<LocalDate, BigDecimal>): Pace {
        val byMonth = period == DashboardPeriod.YEAR
        fun bucket(start: LocalDate, date: LocalDate) = if (byMonth) start.monthsUntil(date) else start.daysUntil(date)
        fun cumulative(start: LocalDate, end: LocalDate, count: Int): List<BigDecimal> {
            val sums = Array(count) { BigDecimal.ZERO }
            daily.forEach { (date, value) ->
                if (date >= start && date < end) {
                    val i = bucket(start, date)
                    if (i in 0 until count) sums[i] = sums[i] + value
                }
            }
            return sums.toList().runningReduce { acc, v -> acc + v }
        }

        val previousCount = bucket(bounds.previousStart, bounds.previousEnd)
        val currentCount = bucket(bounds.currentStart, bounds.currentEnd)
        val todayCount = (bucket(bounds.currentStart, today) + 1).coerceIn(1, currentCount)

        val previous = cumulative(bounds.previousStart, bounds.previousEnd, previousCount)
        val current = cumulative(bounds.currentStart, bounds.currentEnd, currentCount).take(todayCount)
        val currentTotal = current.last()

        val markIndex = minOf(todayCount, previousCount) - 1
        val mark = when (period) {
            DashboardPeriod.WEEK -> Mark.Weekday(bounds.previousStart.plus(markIndex, DateTimeUnit.DAY).dayOfWeek)
            DashboardPeriod.YEAR -> Mark.Month(bounds.previousStart.plus(markIndex, DateTimeUnit.MONTH).month)
            DashboardPeriod.MONTH, DashboardPeriod.DAY -> Mark.DayOfMonth(markIndex + 1)
        }
        return Pace(
            current = if (currentTotal > BigDecimal.ZERO) current else emptyList(),
            previous = previous,
            currentTotal = currentTotal,
            previousAtMark = previous[markIndex],
            mark = mark,
            bucketCount = maxOf(currentCount, previousCount)
        )
    }
}
