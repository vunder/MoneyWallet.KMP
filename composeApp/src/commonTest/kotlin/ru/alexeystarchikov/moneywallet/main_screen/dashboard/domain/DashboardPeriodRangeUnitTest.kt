package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper
import kotlin.test.Test
import kotlin.test.assertEquals

class DashboardPeriodRangeUnitTest {
    // Wednesday, 11 Mar 2026, 15:30; ru-ru weeks start on Monday
    private val helper = DashboardHelper("ru-ru", LocalDateTime(2026, 3, 11, 15, 30), Month.JANUARY.ordinal)

    private fun at(year: Int, month: Int, day: Int) = LocalDateTime(year, month, day, 0, 0)

    @Test
    fun dayIsTodayUntilTomorrowMidnight() {
        assertEquals(at(2026, 3, 11) to at(2026, 3, 12), helper.range(DashboardPeriod.DAY))
    }

    @Test
    fun weekIsMondayUntilNextMonday() {
        assertEquals(at(2026, 3, 9) to at(2026, 3, 16), helper.range(DashboardPeriod.WEEK))
    }

    @Test
    fun monthIsFirstUntilFirstOfNextMonth() {
        assertEquals(at(2026, 3, 1) to at(2026, 4, 1), helper.range(DashboardPeriod.MONTH))
    }

    @Test
    fun yearIsJanuaryUntilNextJanuary() {
        assertEquals(at(2026, 1, 1) to at(2027, 1, 1), helper.range(DashboardPeriod.YEAR))
    }

    @Test
    fun yearFollowsFiscalStartMonth() {
        val fiscal = DashboardHelper("ru-ru", LocalDateTime(2026, 3, 11, 15, 30), Month.APRIL.ordinal)
        assertEquals(at(2025, 4, 1) to at(2026, 4, 1), fiscal.range(DashboardPeriod.YEAR))
    }

    @Test
    fun everyPeriodMatchesHelperBounds() {
        assertEquals(helper.dayStart to helper.dayEnd, helper.range(DashboardPeriod.DAY))
        assertEquals(helper.weekStart to helper.weekEnd, helper.range(DashboardPeriod.WEEK))
        assertEquals(helper.monthStart to helper.monthEnd, helper.range(DashboardPeriod.MONTH))
        assertEquals(helper.yearStart to helper.yearEnd, helper.range(DashboardPeriod.YEAR))
    }
}
