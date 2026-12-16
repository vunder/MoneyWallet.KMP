package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.ImmutableList

/**
 * Window chart (#83) ready for display: one bar per day (WEEK, MONTH) or month (YEAR).
 * [start]..[end] are the first and last (today) days; bars from [currentFrom] are in the current period.
 */
@Immutable
data class WindowUiState(
    val period: DashboardPeriod,
    val start: LocalDate,
    val end: LocalDate,
    val bars: ImmutableList<Float>,
    val currentFrom: Int,
    val currentStart: LocalDate,
    val totalText: String
)
