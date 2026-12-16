package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WindowChartUnitTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate(y, m, day)
    private fun n(v: Int) = BigDecimal.fromInt(v)

    @Test
    fun dayModeHasNoWindow() = assertNull(WindowChart.range(DashboardPeriod.DAY, d(2026, 12, 13)))

    @Test
    fun weekIsLastSevenDaysEndingToday() {
        val r = WindowChart.range(DashboardPeriod.WEEK, d(2026, 12, 13))!!
        assertEquals(d(2026, 12, 7), r.start)
        assertEquals(d(2026, 12, 14), r.end)
        val w = WindowChart.build(DashboardPeriod.WEEK, r, mapOf(d(2026, 12, 6) to n(99), d(2026, 12, 7) to n(1), d(2026, 12, 13) to n(5)))
        assertEquals(7, w.buckets.size)
        assertEquals(listOf(n(1), n(0), n(0), n(0), n(0), n(0), n(5)), w.buckets.map { it.amount })
        assertEquals(n(6), w.total)
    }

    @Test
    fun bucketsFromCurrentPeriodStartAreCurrent() {
        val r = WindowChart.range(DashboardPeriod.MONTH, d(2026, 3, 10))!!
        val w = WindowChart.build(DashboardPeriod.MONTH, r, emptyMap(), periodStart = d(2026, 3, 1))
        assertEquals(20, w.buckets.count { !it.current })
        assertEquals(10, w.buckets.count { it.current })
        assertEquals(20, w.currentFrom)
    }

    @Test
    fun chartModeDefaultsToPace() {
        assertEquals(DashboardChartMode.PACE, DashboardChartMode.fromName(null))
        assertEquals(DashboardChartMode.WINDOW, DashboardChartMode.fromName("WINDOW"))
    }

    @Test
    fun monthIsLastThirtyDaysAcrossMonthBoundary() {
        val r = WindowChart.range(DashboardPeriod.MONTH, d(2026, 3, 10))!!
        assertEquals(d(2026, 2, 9), r.start)
        val w = WindowChart.build(DashboardPeriod.MONTH, r, mapOf(d(2026, 2, 9) to n(2), d(2026, 2, 28) to n(3), d(2026, 3, 10) to n(4), d(2026, 2, 8) to n(100)))
        assertEquals(30, w.buckets.size)
        assertEquals(d(2026, 2, 9), w.buckets.first().start)
        assertEquals(d(2026, 3, 10), w.buckets.last().start)
        assertEquals(n(9), w.total)
    }

    @Test
    fun yearIsLastTwelveMonthsIncludingCurrent() {
        val r = WindowChart.range(DashboardPeriod.YEAR, d(2026, 12, 13))!!
        assertEquals(d(2026, 1, 1), r.start)
        assertEquals(d(2026, 12, 14), r.end)
        val w = WindowChart.build(DashboardPeriod.YEAR, r, mapOf(d(2026, 1, 31) to n(1), d(2026, 1, 1) to n(2), d(2026, 12, 13) to n(7), d(2025, 12, 31) to n(50)))
        assertEquals(12, w.buckets.size)
        assertEquals(n(3), w.buckets.first().amount)
        assertEquals(n(7), w.buckets.last().amount)
        assertEquals(d(2026, 12, 1), w.buckets.last().start)
        assertEquals(n(10), w.total)
    }

    @Test
    fun yearWindowCrossesCalendarYear() {
        val r = WindowChart.range(DashboardPeriod.YEAR, d(2026, 3, 5))!!
        assertEquals(d(2025, 4, 1), r.start)
        val w = WindowChart.build(DashboardPeriod.YEAR, r, emptyMap())
        assertEquals(12, w.buckets.size)
        assertEquals(n(0), w.total)
    }
}
