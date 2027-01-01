package ru.alexeystarchikov.moneywallet.main_screen.schedule.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextDaysRow

@Immutable
sealed interface ScheduleGroup {
    val balance: String
    val items: ImmutableList<NextDaysRow>

    data class ExpiredGroup(
        override val balance: String,
        override val items: ImmutableList<NextDaysRow>
    ) :
        ScheduleGroup

    data class ThisWeekGroup(
        override val balance: String,
        override val items: ImmutableList<NextDaysRow>
    ) :
        ScheduleGroup

    data class ThisMonthGroup(
        override val balance: String,
        override val items: ImmutableList<NextDaysRow>
    ) :
        ScheduleGroup

    data class NextMonthGroup(
        override val balance: String,
        override val items: ImmutableList<NextDaysRow>
    ) :
        ScheduleGroup

    data class LaterGroup(
        override val balance: String,
        override val items: ImmutableList<NextDaysRow>
    ) :
        ScheduleGroup
}
