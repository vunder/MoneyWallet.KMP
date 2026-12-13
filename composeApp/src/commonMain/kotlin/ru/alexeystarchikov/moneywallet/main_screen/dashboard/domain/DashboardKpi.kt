package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.compose.runtime.Immutable

/** KPI header values for the selected [DashboardPeriod]. */
@Immutable
data class DashboardKpi(
    val total: History,
    val income: History,
    val expense: History,
    /** Whole percent; null when the period has no savings rate or income <= 0. */
    val savingsRate: Int?
)

fun DashboardValuesState.kpi(period: DashboardPeriod): DashboardKpi {
    val (income, expense) = when (period) {
        DashboardPeriod.DAY -> dailyIncome to dailyExpense
        DashboardPeriod.WEEK -> weeklyIncome to weeklyExpense
        DashboardPeriod.MONTH -> monthlyIncome to monthlyExpense
        DashboardPeriod.YEAR -> yearlyIncome to yearlyExpense
    }
    val rate = if (period.hasSavingsRate) SavingsRate.percent(income.current, expense.current) else null
    return DashboardKpi(total = total, income = income, expense = expense, savingsRate = rate)
}
