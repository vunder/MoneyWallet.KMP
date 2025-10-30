package ru.alexeystarchikov.moneywallet.main_screen.schedule.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel

@Immutable
sealed interface ScheduleGroup {
    val balance: String
    val items: ImmutableList<ScheduleUiModel>

    data class ExpiredGroup(
        override val balance: String,
        override val items: ImmutableList<ScheduleUiModel>
    ) :
        ScheduleGroup

    data class ThisWeekGroup(
        override val balance: String,
        override val items: ImmutableList<ScheduleUiModel>
    ) :
        ScheduleGroup

    data class ThisMonthGroup(
        override val balance: String,
        override val items: ImmutableList<ScheduleUiModel>
    ) :
        ScheduleGroup

    data class NextMonthGroup(
        override val balance: String,
        override val items: ImmutableList<ScheduleUiModel>
    ) :
        ScheduleGroup

    data class LaterGroup(
        override val balance: String,
        override val items: ImmutableList<ScheduleUiModel>
    ) :
        ScheduleGroup
}
