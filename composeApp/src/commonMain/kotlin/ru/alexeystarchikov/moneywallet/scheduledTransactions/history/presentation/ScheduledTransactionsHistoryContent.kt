package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryRowModel

@Composable
fun ScheduledTransactionsHistoryContent(
    modifier: Modifier,
    data: LazyPagingItems<HistoryRowModel>,
    onEditTransactionClick: (String) -> Unit
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp)
    ) {
        items(
            count = data.itemCount,
            key = { data[it]?.current?.id ?: "history-row-$it" },
            contentType = { data[it]?.current?.editMode }
        ) {
            val row = data[it] ?: return@items
            val item = row.current
            val clickHandler = remember(item.id) { { onEditTransactionClick(item.id) } }
            val prevItem = row.previous

            val position = when (it) {
                0 -> TimelineNodePosition.FIRST
                data.itemCount - 1 -> TimelineNodePosition.LAST
                else -> TimelineNodePosition.MIDDLE
            }

            when (item.editMode) {
                ScheduleEditHistory.Create -> CreateTemplate(
                    position = position,
                    item = item
                )

                ScheduleEditHistory.Edit -> EditTemplate(
                    item = item,
                    position = position,
                    prevItem = prevItem
                )

                ScheduleEditHistory.Delete -> DeleteTemplate(
                    position = position,
                    item = item
                )

                ScheduleEditHistory.Skip -> SkipTemplate(
                    position = position,
                    item = item
                )

                ScheduleEditHistory.Postpone -> PostponeTemplate(
                    position = position,
                    item = item
                )

                ScheduleEditHistory.Execute -> ExecuteTemplate(
                    position = position,
                    item = item,
                    prevItem = prevItem,
                    viewTransactionClick = clickHandler
                )

                ScheduleEditHistory.EditAndExecute -> EditAndExecuteTemplate(
                    position = position,
                    item = item,
                    prevItem = prevItem,
                    viewTransactionClick = clickHandler
                )

                ScheduleEditHistory.NothingToExecute -> NothingToExecuteTemplate(
                    position = position,
                    item = item
                )

                ScheduleEditHistory.ExecuteAutomatically -> ExecuteAutomaticallyTemplate(
                    position = position,
                    item = item,
                    prevItem = prevItem,
                    viewTransactionClick = clickHandler
                )

                ScheduleEditHistory.NothingToExecuteAutomatically -> NothingToExecuteAutomaticallyTemplate(
                    position = position,
                    item = item
                )
            }
        }
    }
}
