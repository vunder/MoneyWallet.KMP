package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BudgetBarUnitTest {
    // 30 days
    private val start = LocalDateTime(2026, 6, 1, 0, 0)
    private val end = LocalDateTime(2026, 7, 1, 0, 0)

    private fun bar(percent: Float, today: LocalDate = LocalDate(2026, 6, 16)) =
        BudgetBar.of(percent, start, end, today)

    @Test
    fun `today marker shows the share of the period that has passed`() {
        assertEquals(0.5f, bar(0.2f).today)
        assertEquals(0f, bar(0.2f, LocalDate(2026, 6, 1)).today)
        assertEquals(0.9f, bar(0.2f, LocalDate(2026, 6, 28)).today)
    }

    @Test
    fun `today outside the period has no marker`() {
        assertNull(bar(0.2f, LocalDate(2026, 5, 31)).today)
        assertNull(bar(0.2f, LocalDate(2026, 7, 1)).today)
    }

    @Test
    fun `weekly budget has no marker on days between two periods`() {
        // Mon 8 June - Fri 12 June, the period end is exclusive
        val monday = LocalDateTime(2026, 6, 8, 0, 0)
        val saturday = LocalDateTime(2026, 6, 13, 0, 0)

        assertEquals(0.8f, BudgetBar.of(0.2f, monday, saturday, LocalDate(2026, 6, 12)).today)
        assertNull(BudgetBar.of(0.2f, monday, saturday, LocalDate(2026, 6, 13)).today)
        assertNull(BudgetBar.of(0.2f, monday, saturday, LocalDate(2026, 6, 14)).today)
    }

    @Test
    fun `open-ended period has no marker`() {
        assertNull(BudgetBar.of(0.2f, start, null, LocalDate(2026, 6, 16)).today)
        assertNull(BudgetBar.of(0.2f, null, end, LocalDate(2026, 6, 16)).today)
    }

    @Test
    fun `within the limit the bar is filled by percent and has no limit mark`() {
        assertEquals(0.42f, bar(0.42f).fill)
        assertNull(bar(0.42f).limit)
        assertEquals(1f, bar(1f).fill)
        assertNull(bar(1f).limit)
    }

    @Test
    fun `overspent bar is scaled to actual spend`() {
        // Spent twice the limit: the limit is in the middle, half of the period is a quarter of the bar
        val bar = bar(2f)

        assertEquals(1f, bar.fill)
        assertEquals(0.5f, bar.limit)
        assertEquals(0.25f, bar.today)
    }

    @Test
    fun `status changes at 70 percent and above 100 percent`() {
        assertEquals(BudgetBar.Status.Normal, bar(0.69f).status)
        assertEquals(BudgetBar.Status.Warning, bar(0.7f).status)
        assertEquals(BudgetBar.Status.Warning, bar(1f).status)
        assertEquals(BudgetBar.Status.Overspent, bar(1.01f).status)
    }
}
