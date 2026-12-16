package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper

/** [start, end) of [period] — the same bounds the KPI header uses. */
fun DashboardHelper.range(period: DashboardPeriod): Pair<LocalDateTime, LocalDateTime> = when (period) {
    DashboardPeriod.DAY -> dayStart to dayEnd
    DashboardPeriod.WEEK -> weekStart to weekEnd
    DashboardPeriod.MONTH -> monthStart to monthEnd
    DashboardPeriod.YEAR -> yearStart to yearEnd
}
