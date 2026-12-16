package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DayChartUnitTest {
    private val today = LocalDate(2026, 3, 5)
    private fun n(v: Int) = BigDecimal.fromInt(v)

    @Test
    fun rangeIsThirteenPastDaysAndToday() {
        val r = DayChart.range(today)
        assertEquals(LocalDate(2026, 2, 20), r.start)
        assertEquals(LocalDate(2026, 3, 6), r.end)
    }

    @Test
    fun fourteenBarsWithTodayLast() {
        val d = DayChart.build(today, mapOf(today to n(7), LocalDate(2026, 2, 20) to n(3), LocalDate(2026, 2, 19) to n(100)))
        assertEquals(14, d.bars.size)
        assertEquals(n(3), d.bars.first())
        assertEquals(n(7), d.bars.last())
        assertEquals(n(7), d.today)
    }

    @Test
    fun averageExcludesTodayAndCountsEmptyDaysAsZero() {
        val d = DayChart.build(today, mapOf(today to n(1000), LocalDate(2026, 3, 4) to n(26), LocalDate(2026, 2, 20) to n(13)))
        assertEquals(n(3), d.average)
    }

    @Test
    fun noExpensesGiveZeroAverage() {
        val d = DayChart.build(today, emptyMap())
        assertEquals(BigDecimal.ZERO, d.average)
        assertEquals(BigDecimal.ZERO, d.today)
    }
}
