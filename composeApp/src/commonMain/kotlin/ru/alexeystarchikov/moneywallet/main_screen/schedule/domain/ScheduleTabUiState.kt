package ru.alexeystarchikov.moneywallet.main_screen.schedule.domain

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.ImmutableList

/** What is left to receive and to pay until the end of this month, overdue payments included */
@Immutable
data class ScheduleSummary(val net: String, val comingIn: String, val goingOut: String)

/** Schedule tab (#211) on the day [today] */
@Immutable
data class ScheduleTabUiState(
    val today: LocalDate,
    val summary: ScheduleSummary,
    val groups: ImmutableList<ScheduleGroup>
)
