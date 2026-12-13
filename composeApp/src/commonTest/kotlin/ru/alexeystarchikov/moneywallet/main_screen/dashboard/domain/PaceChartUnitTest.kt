package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PaceChartUnitTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate(y, m, day)
    private fun n(v: Int) = BigDecimal.fromInt(v)

    @Test
    fun dayModeHasNoPace() = assertNull(PaceChart.bounds(DashboardPeriod.DAY, d(2026, 3, 1), d(2026, 3, 2)))

    @Test
    fun monthOf31AfterMonthOf30ClipsMarkToPreviousEnd() {
        // 31 Dec vs November (30 days)
        val b = PaceChart.bounds(DashboardPeriod.MONTH, d(2026, 12, 1), d(2027, 1, 1))!!
        assertEquals(d(2026, 11, 1), b.previousStart)
        val pace = PaceChart.build(DashboardPeriod.MONTH, b, today = d(2026, 12, 31), daily = mapOf(d(2026, 11, 30) to n(5), d(2026, 12, 2) to n(3)))
        assertEquals(31, pace.current.size)
        assertEquals(30, pace.previous.size)
        assertEquals(PaceChart.Mark.DayOfMonth(30), pace.mark)
        assertEquals(n(5), pace.previousAtMark)
        assertEquals(n(3), pace.currentTotal)
    }

    @Test
    fun marchAfterLeapAndNonLeapFebruary() {
        val leap = PaceChart.build(DashboardPeriod.MONTH, PaceChart.bounds(DashboardPeriod.MONTH, d(2028, 3, 1), d(2028, 4, 1))!!, d(2028, 3, 30), mapOf(d(2028, 3, 1) to n(1)))
        assertEquals(29, leap.previous.size)
        assertEquals(PaceChart.Mark.DayOfMonth(29), leap.mark)
        val plain = PaceChart.build(DashboardPeriod.MONTH, PaceChart.bounds(DashboardPeriod.MONTH, d(2026, 3, 1), d(2026, 4, 1))!!, d(2026, 3, 10), mapOf(d(2026, 3, 1) to n(1)))
        assertEquals(28, plain.previous.size)
        assertEquals(PaceChart.Mark.DayOfMonth(10), plain.mark)
    }

    @Test
    fun previousCumulativeAtMark() {
        val b = PaceChart.bounds(DashboardPeriod.MONTH, d(2026, 11, 1), d(2026, 12, 1))!!
        val pace = PaceChart.build(
            DashboardPeriod.MONTH, b, today = d(2026, 11, 8),
            daily = mapOf(d(2026, 10, 2) to n(100), d(2026, 10, 8) to n(20), d(2026, 10, 9) to n(999), d(2026, 11, 3) to n(7))
        )
        assertEquals(n(120), pace.previousAtMark)
        assertEquals(n(1119), pace.previous.last())
        assertEquals(8, pace.current.size) // ends today
        assertEquals(listOf(n(0), n(0), n(7)), pace.current.take(3))
    }

    @Test
    fun mondayFirstWeekMarksWeekdayOfPreviousWeek() {
        // week Mon 2026-12-07..13, today Wed
        val b = PaceChart.bounds(DashboardPeriod.WEEK, d(2026, 12, 7), d(2026, 12, 14))!!
        assertEquals(d(2026, 11, 30), b.previousStart)
        val pace = PaceChart.build(DashboardPeriod.WEEK, b, d(2026, 12, 9), mapOf(d(2026, 12, 7) to n(1)))
        assertEquals(PaceChart.Mark.Weekday(DayOfWeek.WEDNESDAY), pace.mark)
        assertEquals(7, pace.previous.size)
    }

    @Test
    fun sundayFirstWeek() {
        // week Sun 2026-12-06..12, today Sun
        val b = PaceChart.bounds(DashboardPeriod.WEEK, d(2026, 12, 6), d(2026, 12, 13))!!
        val pace = PaceChart.build(DashboardPeriod.WEEK, b, d(2026, 12, 6), mapOf(d(2026, 12, 6) to n(1)))
        assertEquals(PaceChart.Mark.Weekday(DayOfWeek.SUNDAY), pace.mark)
        assertEquals(1, pace.current.size)
    }

    @Test
    fun weekNumberSameForMondayAndSundayFirstWeek() {
        // Mon 2026-12-07 (ISO week 50) and the Sunday-first week Sun 2026-12-06..12
        assertEquals(50, PaceChart.weekNumber(d(2026, 12, 7)))
        assertEquals(50, PaceChart.weekNumber(d(2026, 12, 6)))
    }

    @Test
    fun yearStartingInAprilBucketsByMonth() {
        val b = PaceChart.bounds(DashboardPeriod.YEAR, d(2026, 4, 1), d(2027, 4, 1))!!
        assertEquals(d(2025, 4, 1), b.previousStart)
        val pace = PaceChart.build(
            DashboardPeriod.YEAR, b, today = d(2026, 12, 13),
            daily = mapOf(d(2025, 4, 5) to n(10), d(2025, 12, 31) to n(5), d(2026, 1, 1) to n(100), d(2026, 4, 2) to n(2))
        )
        assertEquals(12, pace.previous.size)
        assertEquals(9, pace.current.size) // Apr..Dec
        assertEquals(PaceChart.Mark.Month(Month.DECEMBER), pace.mark)
        assertEquals(n(15), pace.previousAtMark)
    }

    @Test
    fun emptyCurrentPeriodHasNoCurrentLine() {
        val b = PaceChart.bounds(DashboardPeriod.MONTH, d(2026, 12, 1), d(2027, 1, 1))!!
        val pace = PaceChart.build(DashboardPeriod.MONTH, b, d(2026, 12, 13), mapOf(d(2026, 11, 3) to n(9)))
        assertTrue(pace.isCurrentEmpty)
        assertEquals(emptyList(), pace.current)
        assertEquals(30, pace.previous.size)
    }
}
