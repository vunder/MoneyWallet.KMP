package ru.alexeystarchikov.moneywallet.main_screen.budgets.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class BudgetUiModelUnitTest {
    private val today = LocalDate(2026, 6, 16)

    private fun budget(limit: Int, balance: Int) = BudgetUiModel(
        id = Uuid.random(),
        period = "",
        name = "",
        limit = BigDecimal.fromInt(limit),
        balance = BigDecimal.fromInt(balance),
        periodStart = LocalDateTime(2026, 6, 1, 0, 0),
        periodEnd = LocalDateTime(2026, 7, 1, 0, 0)
    )

    @Test
    fun `income budget counts what is still to be earned and has no amount per day`() {
        val budget = budget(limit = 10000, balance = 6000)

        assertEquals(BigDecimal.fromInt(6000), budget.used)
        assertEquals(0.6f, budget.percent)
        assertEquals(BudgetHint.Remaining(BigDecimal.fromInt(4000), days = 15, perDay = null), budget.hint(today))
    }

    @Test
    fun `percent of a limit that does not divide evenly`() {
        assertEquals(0.3333f, budget(limit = -3, balance = -1).percent, 0.0001f)
    }

    @Test
    fun `income budget with nothing earned yet has no amount to spend per day`() {
        assertEquals(
            BudgetHint.Remaining(BigDecimal.fromInt(10000), days = 15, perDay = null),
            budget(limit = 10000, balance = 0).hint(today)
        )
    }

    @Test
    fun `earning more than planned is not overspending`() {
        val budget = budget(limit = 10000, balance = 15000)

        assertEquals(BudgetHint.Remaining(BigDecimal.ZERO, days = 15, perDay = null), budget.hint(today))
        assertEquals(BudgetBar(fill = 1f, today = 0.5f, limit = null, status = BudgetBar.Status.Normal), budget.bar(today))
    }

    @Test
    fun `refunds exceeding spending mean nothing is spent`() {
        val budget = budget(limit = -1000, balance = 1500)

        assertEquals(BigDecimal.ZERO, budget.used)
        assertEquals(0f, budget.percent)
        assertEquals(BudgetBar.Status.Normal, budget.bar(today).status)
    }

    @Test
    fun `any spending with zero limit is overspending`() {
        val budget = budget(limit = 0, balance = -50)

        assertEquals(BudgetHint.Overspent(BigDecimal.fromInt(50), days = 15), budget.hint(today))
        assertEquals(1f, budget.bar(today).fill)
        assertEquals(BudgetBar.Status.Overspent, budget.bar(today).status)
        assertEquals(0f, budget(limit = 0, balance = 0).percent)
    }

    @Test
    fun `budget before its period has no days left and no amount per day`() {
        // Monthly budget 10 - 20 June seen on 5 June: not marked as upcoming, only one-time budgets are
        val budget = budget(limit = -1000, balance = 0).copy(
            periodStart = LocalDateTime(2026, 6, 10, 0, 0),
            periodEnd = LocalDateTime(2026, 6, 21, 0, 0)
        )
        val hint = budget.hint(LocalDate(2026, 6, 5))

        assertEquals(BudgetHint.Remaining(BigDecimal.fromInt(1000), days = null, perDay = null), hint)
        assertNull(budget.bar(LocalDate(2026, 6, 5)).today)
    }
}
