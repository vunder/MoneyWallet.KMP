package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain

import androidx.compose.runtime.Stable
import androidx.paging.PagingData
import androidx.paging.insertSeparators
import androidx.paging.map
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory

/** A row of the timeline: an entry or the header of its year */
sealed interface HistoryListItem

data class HistoryYear(val year: Int) : HistoryListItem

@Stable
data class HistoryRowModel(
    val current: HistoryItemModel,
    val previous: HistoryItemModel?
) : HistoryListItem {
    /** Only edits change fields; other entries are compared with nothing */
    val changes: List<ScheduleChange> by lazy {
        when (current.editMode) {
            ScheduleEditHistory.Edit, ScheduleEditHistory.EditAndExecute -> current.changesSince(previous)
            else -> emptyList()
        }
    }
}

/** Puts a header before the first entry of every year */
fun PagingData<HistoryRowModel>.withYears(): PagingData<HistoryListItem> =
    map<HistoryRowModel, HistoryListItem> { it }.insertSeparators { before, after ->
        val year = (after as? HistoryRowModel)?.current?.year
        if (year != null && year != (before as? HistoryRowModel)?.current?.year) HistoryYear(year) else null
    }
