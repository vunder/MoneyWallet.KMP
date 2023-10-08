package ru.alexeystarchikov.moneywallet.calendar.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails

@Immutable
data class ScheduledTransactionsCollection(
    val items: List<ScheduleDetails>
)
