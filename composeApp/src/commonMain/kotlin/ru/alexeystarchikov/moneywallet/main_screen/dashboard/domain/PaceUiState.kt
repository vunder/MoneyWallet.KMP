package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.ImmutableList

/**
 * Pace chart state (#82). Lines are cumulative positive expense per bucket (day; YEAR: month).
 * [current] is empty when nothing was spent yet this period. Labels are built in the UI from
 * [period], [currentStart] and [previousStart].
 */
@Immutable
data class PaceUiState(
    val period: DashboardPeriod,
    val currentStart: LocalDate,
    val previousStart: LocalDate,
    val current: ImmutableList<Float>,
    val previous: ImmutableList<Float>,
    val bucketCount: Int,
    val mark: PaceChart.Mark,
    val currentTotalText: String,
    val previousAtMarkText: String
) {
    val isCurrentEmpty: Boolean get() = current.isEmpty()
}
