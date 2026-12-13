package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.ImmutableList

/** Day chart (#84) ready for display: 14 daily bars from [start], today last; [average] of the 13 previous days. */
@Immutable
data class DayChartUiState(
    val start: LocalDate,
    val bars: ImmutableList<Float>,
    val average: Float,
    val todayText: String,
    val averageText: String
)
