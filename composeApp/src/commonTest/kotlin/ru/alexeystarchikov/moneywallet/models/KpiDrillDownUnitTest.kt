package ru.alexeystarchikov.moneywallet.models

import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KpiDrillDownUnitTest {
    private val wire = mapOf(
        "DayIncome" to KpiDrillDown.PeriodFlow(DashboardPeriod.DAY, FlowDirection.INCOME),
        "DayExpense" to KpiDrillDown.PeriodFlow(DashboardPeriod.DAY, FlowDirection.EXPENSE),
        "WeekIncome" to KpiDrillDown.PeriodFlow(DashboardPeriod.WEEK, FlowDirection.INCOME),
        "WeekExpense" to KpiDrillDown.PeriodFlow(DashboardPeriod.WEEK, FlowDirection.EXPENSE),
        "MonthIncome" to KpiDrillDown.PeriodFlow(DashboardPeriod.MONTH, FlowDirection.INCOME),
        "MonthExpense" to KpiDrillDown.PeriodFlow(DashboardPeriod.MONTH, FlowDirection.EXPENSE),
        "YearIncome" to KpiDrillDown.PeriodFlow(DashboardPeriod.YEAR, FlowDirection.INCOME),
        "YearExpense" to KpiDrillDown.PeriodFlow(DashboardPeriod.YEAR, FlowDirection.EXPENSE),
        "Total" to KpiDrillDown.Total
    )

    @Test
    fun wireNamesAreTheFormerReviewTypeNames() {
        wire.forEach { (name, drillDown) -> assertEquals(name, drillDown.wireName) }
    }

    @Test
    fun formerReviewTypeNamesParse() {
        wire.forEach { (name, drillDown) -> assertEquals(drillDown, KpiDrillDown.parse(name)) }
    }

    @Test
    fun allCoversEveryPeriodAndDirectionPlusTotal() {
        assertEquals(wire.values.toSet(), KpiDrillDown.all.toSet())
        assertEquals(9, KpiDrillDown.all.size)
    }

    @Test
    fun unknownNameParsesToNull() {
        assertNull(KpiDrillDown.parse("monthIncome"))
        assertNull(KpiDrillDown.parse(""))
        assertNull(KpiDrillDown.parse(null))
    }
}
