package ru.alexeystarchikov.moneywallet.projection.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import kotlin.test.Test
import kotlin.test.assertEquals

class ProjectionBudgetCalculatorUnitTest {
    @Test
    fun `monthly budget should be used as is`() {
        val budget = Budget(
            id = emptyGuid(),
            type = BudgetType.Monthly,
            limit = BigDecimal.fromInt(100)
        )

        val result = ProjectionBudgetCalculator.getMonthlyBudgetAmount(
            budgets = listOf(budget),
            monthDate = LocalDateTime(2026, 5, 1, 0, 0)
        )

        assertEquals(BigDecimal.fromInt(100), result)
    }

    @Test
    fun `yearly budget should be divided by 12`() {
        val budget = Budget(
            id = emptyGuid(),
            type = BudgetType.Yearly,
            limit = BigDecimal.fromInt(1200)
        )

        val result = ProjectionBudgetCalculator.getMonthlyBudgetAmount(
            budgets = listOf(budget),
            monthDate = LocalDateTime(2026, 5, 1, 0, 0)
        )

        assertEquals(BigDecimal.fromInt(100), result)
    }

    @Test
    fun `weekly budget should use actual weeks in month`() {
        val budget = Budget(
            id = emptyGuid(),
            type = BudgetType.Weekly,
            limit = BigDecimal.fromInt(10)
        )

        val februaryResult = ProjectionBudgetCalculator.getMonthlyBudgetAmount(
            budgets = listOf(budget),
            monthDate = LocalDateTime(2026, 2, 1, 0, 0)
        )
        val marchResult = ProjectionBudgetCalculator.getMonthlyBudgetAmount(
            budgets = listOf(budget),
            monthDate = LocalDateTime(2026, 3, 1, 0, 0)
        )

        assertEquals(BigDecimal.fromInt(40), februaryResult)
        assertEquals(BigDecimal.fromInt(50), marchResult)
    }

    @Test
    fun `all budget types should be summed together`() {
        val monthly = Budget(
            id = emptyGuid(),
            type = BudgetType.Monthly,
            limit = BigDecimal.fromInt(100)
        )
        val yearly = Budget(
            id = emptyGuid(),
            type = BudgetType.Yearly,
            limit = BigDecimal.fromInt(1200)
        )
        val weekly = Budget(
            id = emptyGuid(),
            type = BudgetType.Weekly,
            limit = BigDecimal.fromInt(10)
        )

        val result = ProjectionBudgetCalculator.getMonthlyBudgetAmount(
            budgets = listOf(monthly, yearly, weekly),
            monthDate = LocalDateTime(2026, 5, 1, 0, 0)
        )

        assertEquals(BigDecimal.fromInt(250), result)
    }
}
