package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class BudgetHintUnitTest {
    private val today = LocalDate(2026, 6, 8)
    private val start = LocalDateTime(2026, 6, 1, 0, 0)
    private val end = LocalDateTime(2026, 7, 1, 0, 0)
    private fun bd(v: String) = BigDecimal.parseString(v)

    @Test
    fun remainingPositiveGivesDaysAndPerDayRoundedDown() {
        // limit 2000, spent 1440 -> 560 left, 23 days -> 24.34 -> 24
        val hint = BudgetHint.of(limit = bd("2000"), balance = bd("-1440"), end = end, today = today)
        assertEquals(BudgetHint.Remaining(bd("560"), days = 23, perDay = bd("24")), hint)
    }

    @Test
    fun remainingZeroHasNoPerDay() {
        val hint = BudgetHint.of(bd("2000"), bd("-2000"), end, today)
        assertEquals(BudgetHint.Remaining(BigDecimal.ZERO, days = 23, perDay = null), hint)
    }

    @Test
    fun remainingNegativeIsOverspent() {
        val hint = BudgetHint.of(bd("6000"), bd("-7632"), end, today)
        assertEquals(BudgetHint.Overspent(bd("1632"), days = 23), hint)
    }

    @Test
    fun lastDayCountsAsOneDay() {
        val hint = BudgetHint.of(bd("100"), bd("-10"), end, LocalDate(2026, 6, 30))
        assertEquals(BudgetHint.Remaining(bd("90"), days = 1, perDay = bd("90")), hint)
    }

    @Test
    fun noPeriodEndHasNoDaysAndNoPerDay() {
        val hint = BudgetHint.of(bd("100"), bd("-10"), end = null, today = today)
        assertEquals(BudgetHint.Remaining(bd("90"), days = null, perDay = null), hint)
    }

    @Test
    fun endNotAfterTodayIsTreatedAsOpenEnded() {
        val hint = BudgetHint.of(bd("100"), bd("-10"), LocalDateTime(2026, 6, 8, 0, 0), today)
        assertEquals(BudgetHint.Remaining(bd("90"), days = null, perDay = null), hint)
    }

    @Test
    fun perDayRoundsDownFractions() {
        // 99.99 left, 10 days -> 9.999 -> 9
        val hint = BudgetHint.of(bd("100"), bd("-0.01"), LocalDateTime(2026, 6, 18, 0, 0), today)
        assertEquals(BudgetHint.Remaining(bd("99.99"), days = 10, perDay = bd("9")), hint)
    }

    @Test
    fun perDayBelowOneUnitIsHidden() {
        // 5 left, 10 days -> 0.5 -> no hint
        val hint = BudgetHint.of(bd("100"), bd("-95"), LocalDateTime(2026, 6, 18, 0, 0), today)
        assertEquals(BudgetHint.Remaining(bd("5"), days = 10, perDay = null), hint)
    }

    @Test
    fun negativeLimitIsTreatedAsAbsolute() {
        val hint = BudgetHint.of(bd("-2000"), bd("-1440"), end, today)
        assertEquals(BudgetHint.Remaining(bd("560"), days = 23, perDay = bd("24")), hint)
    }
}
