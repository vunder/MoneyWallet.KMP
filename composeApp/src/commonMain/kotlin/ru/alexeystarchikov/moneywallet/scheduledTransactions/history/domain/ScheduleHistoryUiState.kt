package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel

/** [summary] is null when the schedule no longer exists */
@Immutable
data class ScheduleHistoryUiState(val summary: HistorySummary?)

/** [progress] is null for endless and one-time schedules */
@Immutable
data class HistorySummary(val schedule: ScheduleUiModel, val progress: SeriesProgress?)

/** Payments of a series that are behind, skipped ones too */
@Immutable
data class SeriesProgress(val passed: Int, val total: Int)
