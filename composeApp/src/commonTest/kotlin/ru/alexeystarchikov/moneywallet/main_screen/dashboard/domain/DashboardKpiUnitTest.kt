package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DashboardKpiUnitTest {
    private fun h(v: Int) = History(BigDecimal.ZERO, BigDecimal.fromInt(v))

    private val state = DashboardValuesState.Empty.copy(
        dailyIncome = h(1), dailyExpense = h(2),
        weeklyIncome = h(3), weeklyExpense = h(4),
        monthlyIncome = h(100), monthlyExpense = h(80),
        yearlyIncome = h(1000), yearlyExpense = h(1500),
        total = h(9)
    )

    @Test
    fun dayUsesDailyValuesWithoutSavingsRate() {
        val kpi = state.kpi(DashboardPeriod.DAY)
        assertEquals(h(1), kpi.income)
        assertEquals(h(2), kpi.expense)
        assertNull(kpi.savingsRate)
    }

    @Test
    fun weekUsesWeeklyValuesWithoutSavingsRate() {
        val kpi = state.kpi(DashboardPeriod.WEEK)
        assertEquals(h(3), kpi.income)
        assertEquals(h(4), kpi.expense)
        assertNull(kpi.savingsRate)
    }

    @Test
    fun monthUsesMonthlyValuesWithSavingsRate() {
        val kpi = state.kpi(DashboardPeriod.MONTH)
        assertEquals(h(100), kpi.income)
        assertEquals(h(80), kpi.expense)
        assertEquals(20, kpi.savingsRate)
    }

    @Test
    fun yearUsesYearlyValuesWithNegativeSavingsRate() {
        val kpi = state.kpi(DashboardPeriod.YEAR)
        assertEquals(h(1000), kpi.income)
        assertEquals(h(1500), kpi.expense)
        assertEquals(-50, kpi.savingsRate)
    }

    @Test
    fun savingsRateHiddenWithoutIncome() {
        val kpi = state.copy(monthlyIncome = h(0)).kpi(DashboardPeriod.MONTH)
        assertNull(kpi.savingsRate)
    }

    @Test
    fun totalIsAlwaysTheBalance() {
        DashboardPeriod.entries.forEach { assertEquals(h(9), state.kpi(it).total) }
    }
}
