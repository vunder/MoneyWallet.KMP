package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryRowModel
import kotlin.uuid.Uuid

@Composable
fun ScheduledTransactionsHistoryContent(
    modifier: Modifier,
    data: LazyPagingItems<HistoryRowModel>,
    onEditTransactionClick: (String) -> Unit
) {
    LazyColumn(modifier = modifier) {
        items(
            count = data.itemCount,
            key = { data[it]?.current?.id ?: Uuid.new() },
            contentType = { data[it]?.current?.editMode }
        ) {
            val row = data[it]!!
            val item = row.current
            val clickHandler = remember(item.id) { { onEditTransactionClick(item.id) } }
            val prevItem = row.previous ?: if (it < (data.itemCount - 1)) data[it + 1]?.current else null
            // disabled since lookup raises issues in UI: unexpected scroll to old items
//            if (prevItem != null && item.editMode.requireHistory()) {
//                var index = it + 1
//                while (index < data.itemCount
//                    && data[index]?.editMode != ScheduleEditHistory.Create
//                    && data[index]?.editMode != ScheduleEditHistory.Edit
//                )
//                    ++index
//                val dataEditItem = if (index < data.itemCount) data[index] else null
//                dataEditItem?.let { pi ->
//                    prevItem = prevItem?.copy(
//                        amount = pi.amount,
//                        memo = if (item.editMode == ScheduleEditHistory.Edit) pi.memo else prevItem?.memo
//                    )
//                }
//            }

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
