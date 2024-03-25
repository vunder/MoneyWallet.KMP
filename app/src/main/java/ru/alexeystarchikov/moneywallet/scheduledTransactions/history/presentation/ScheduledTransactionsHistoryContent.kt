package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import java.util.UUID

@Composable
fun ScheduledTransactionsHistoryContent(
    modifier: Modifier,
    data: LazyPagingItems<HistoryItemModel>
) {
    LazyColumn(modifier = modifier) {
        items(
            count = data.itemCount,
            key = { data[it]?.id ?: UUID.randomUUID() }) {
            val item = data[it]!!
            val prevItem = if (it < (data.itemCount - 1)) data[it + 1]!! else null

            when (item.editMode) {
                ScheduleEditHistory.Create -> CreateTemplate(item = item)
                ScheduleEditHistory.Edit -> EditTemplate(
                    item = item,
                    prevItem = prevItem
                )

                ScheduleEditHistory.Delete -> DeleteTemplate(item = item)
                ScheduleEditHistory.Skip -> SkipTemplate(item = item)
                ScheduleEditHistory.Postpone -> PostponeTemplate(item = item)
                ScheduleEditHistory.Execute -> ExecuteTemplate(
                    item = item,
                    prevItem = prevItem
                )

                ScheduleEditHistory.EditAndExecute -> EditAndExecuteTemplate(
                    item = item,
                    prevItem = prevItem
                )

                ScheduleEditHistory.NothingToExecute -> NothingToExecuteTemplate(item = item)
                ScheduleEditHistory.ExecuteAutomatically -> ExecuteAutomaticallyTemplate(
                    item = item,
                    prevItem = prevItem
                )

                ScheduleEditHistory.NothingToExecuteAutomatically -> NothingToExecuteAutomaticallyTemplate(
                    item = item
                )
            }
        }
    }
}
