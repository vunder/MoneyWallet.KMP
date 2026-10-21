package ru.alexeystarchikov.moneywallet.projection.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.extensions.sumBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.zero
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

    /** Month starts covered by a projection of [monthsCount] months beginning with the current one. */
    fun getProjectionMonths(currentDate: LocalDate, monthsCount: Int): List<LocalDate> {
        val start = LocalDate(currentDate.year, currentDate.month, 1)
        return List(monthsCount) { start.plus(it, DateTimeUnit.MONTH) }
    }

    fun getMonthlyBudgetAmount(
        budgets: List<Budget>,
        monthDate: LocalDateTime,
        currentDate: LocalDate
    ): BigDecimal =
        getMonthlyBudgetBreakdown(budgets, monthDate, currentDate).sumBigDecimal { it.amount }

    fun getMonthlyBudgetBreakdown(
        budgets: List<Budget>,
        monthDate: LocalDateTime,
        currentDate: LocalDate
    ): List<BudgetContributionAmount> {
        val monthStart = LocalDate(monthDate.year, monthDate.month, 1)
        val currentMonthStart = LocalDate(currentDate.year, currentDate.month, 1)
        if (monthStart < currentMonthStart) {
            return emptyList()
        }

        val isCurrentMonth = monthStart == currentMonthStart
        val daysInMonth = monthDate.daysInMonth()
        val weeksInMonth = (daysInMonth + 6) / 7
        val remainingWeeksInCurrentMonth = if (isCurrentMonth) {
            val elapsedWeeks = (currentDate.day - 1) / 7
            (weeksInMonth - elapsedWeeks).coerceAtLeast(0)
        } else {
            weeksInMonth
        }

        return budgets.mapNotNull {
            if (it.type == BudgetType.OneTime) {
                val amount = getOneTimeBudgetAmount(it, monthStart, currentDate)
                return@mapNotNull if (amount.isZero())
                    null
                else
                    BudgetContributionAmount(it.name, it.type, amount, it.limit)
            }
            val amount = if (isCurrentMonth && it.type == BudgetType.Monthly) {
                val value = it.limit.subtract(it.balance ?: BigDecimal.zero())
                if (value.isPositive && it.limit.isNegative)
                    it.balance ?: BigDecimal.zero()
                else
                    value
            } else {
                when (it.type) {
                    BudgetType.Monthly -> it.limit
                    BudgetType.Yearly -> it.limit.divide(
                        BigDecimal.fromInt(12),
                        BigDecimalTypeConverter.DECIMAL_MODE
                    )

                    BudgetType.OneTime -> BigDecimal.zero()
                    BudgetType.Weekly ->
                        it.limit.multiply(
                            BigDecimal.fromInt(
                                if (isCurrentMonth) remainingWeeksInCurrentMonth else weeksInMonth
                            )
                        )
                }
            }

            BudgetContributionAmount(
                name = it.name,
                type = it.type,
                amount = amount,
                limitAmount = it.limit
            )
        }
    }

    /**
     * Remaining amount of one-time budget (zero when overspent) prorated by days of its period
     * left from [currentDate] that fall into the month starting at [monthStart]
     */
    internal fun getOneTimeBudgetAmount(
        budget: Budget,
        monthStart: LocalDate,
        currentDate: LocalDate
    ): BigDecimal {
        val start = budget.periodStart?.date ?: return BigDecimal.zero()
        val end = budget.periodEnd?.date ?: return BigDecimal.zero()
        val from = maxOf(start, currentDate)
        val totalDays = from.daysUntil(end)
        val monthDays = maxOf(from, monthStart).daysUntil(minOf(end, monthStart.plus(1, DateTimeUnit.MONTH)))
        if (totalDays <= 0 || monthDays <= 0) {
            return BigDecimal.zero()
        }
        val remaining = budget.limit.subtract(budget.balance ?: BigDecimal.zero())
        if (remaining.signum() != budget.limit.signum()) {
            return BigDecimal.zero()
        }
        return remaining
            .multiply(BigDecimal.fromInt(monthDays))
            .divide(BigDecimal.fromInt(totalDays), BigDecimalTypeConverter.DECIMAL_MODE)
    }
}
