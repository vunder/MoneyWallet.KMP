package ru.alexeystarchikov.moneywallet.projection.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.extensions.sumBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.daysInMonth
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType

internal object ProjectionBudgetCalculator {
    data class BudgetContributionAmount(
        val name: String,
        val type: BudgetType,
        val amount: BigDecimal,
        val limitAmount: BigDecimal
    )

    fun getMonthlyBudgetAmount(
        budgets: List<Budget>,
        monthDate: LocalDateTime
    ): BigDecimal = getMonthlyBudgetBreakdown(budgets, monthDate).sumBigDecimal { it.amount }

    fun getMonthlyBudgetBreakdown(
        budgets: List<Budget>,
        monthDate: LocalDateTime
    ): List<BudgetContributionAmount> {
        val daysInMonth = monthDate.daysInMonth()
        val weeksInMonth = (daysInMonth + 6) / 7
        return budgets.map {
            val amount = when (it.type) {
                BudgetType.Monthly -> it.limit
                BudgetType.Yearly -> it.limit.divide(
                    BigDecimal.fromInt(12),
                    BigDecimalTypeConverter.DECIMAL_MODE
                )

                BudgetType.Weekly -> it.limit.multiply(BigDecimal.fromInt(weeksInMonth))
            }
            BudgetContributionAmount(
                name = it.name,
                type = it.type,
                amount = amount,
                limitAmount = it.limit
            )
        }
    }
}
