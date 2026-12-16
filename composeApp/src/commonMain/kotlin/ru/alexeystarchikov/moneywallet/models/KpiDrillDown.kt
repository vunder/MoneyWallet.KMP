package ru.alexeystarchikov.moneywallet.models

import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod

/** Money flow direction of a KPI number. */
enum class FlowDirection { INCOME, EXPENSE }

/**
 * What opens when the user taps a number in the Dashboard KPI header (#96): the whole transactions list ([Total])
 * or the income / expense of a [DashboardPeriod] ([PeriodFlow]).
 *
 * [wireName] keeps the former `ReviewType` names ("MonthIncome", "Total", ...) so routes, deep links and saved
 * navigation state stay unchanged.
 */
sealed interface KpiDrillDown {
    val wireName: String

    data object Total : KpiDrillDown {
        override val wireName: String get() = "Total"
    }

    data class PeriodFlow(val period: DashboardPeriod, val direction: FlowDirection) : KpiDrillDown {
        override val wireName: String
            get() = when (period) {
                DashboardPeriod.DAY -> "Day"
                DashboardPeriod.WEEK -> "Week"
                DashboardPeriod.MONTH -> "Month"
                DashboardPeriod.YEAR -> "Year"
            } + when (direction) {
                FlowDirection.INCOME -> "Income"
                FlowDirection.EXPENSE -> "Expense"
            }
    }

    companion object {
        val all: List<KpiDrillDown> =
            DashboardPeriod.entries.flatMap { period -> FlowDirection.entries.map { PeriodFlow(period, it) } } + Total

        fun parse(wireName: String?): KpiDrillDown? = all.firstOrNull { it.wireName == wireName }
    }
}
