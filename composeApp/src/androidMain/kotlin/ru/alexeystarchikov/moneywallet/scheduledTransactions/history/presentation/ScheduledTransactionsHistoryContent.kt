package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Composable
fun ScheduledTransactionsHistoryContent(
    modifier: Modifier,
    data: LazyPagingItems<HistoryItemModel>,
    onEditTransactionClick: (String) -> Unit
) {
    LazyColumn(modifier = modifier) {
        items(
            count = data.itemCount,
            key = { data[it]?.id ?: Uuid.new() }) {
            val item = data[it]!!
            var prevItem = if (it < (data.itemCount - 1)) data[it + 1] else null
            if (prevItem != null && item.editMode.requireHistory()) {
                var index = it + 1
                while (index < data.itemCount && data[index]?.editMode != ScheduleEditHistory.Create && data[index]?.editMode != ScheduleEditHistory.Edit)
                    ++index
                val dataEditItem = if (index < data.itemCount) data[index] else null
                dataEditItem?.let { pi ->
                    prevItem = prevItem?.copy(amount = pi.amount)
                }
            }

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
                    prevItem = prevItem,
                    viewTransactionClick = { onEditTransactionClick(item.id) }
                )

                ScheduleEditHistory.EditAndExecute -> EditAndExecuteTemplate(
                    item = item,
                    prevItem = prevItem,
                    viewTransactionClick = { onEditTransactionClick(item.id) }
                )

                ScheduleEditHistory.NothingToExecute -> NothingToExecuteTemplate(item = item)
                ScheduleEditHistory.ExecuteAutomatically -> ExecuteAutomaticallyTemplate(
                    item = item,
                    prevItem = prevItem,
                    viewTransactionClick = { onEditTransactionClick(item.id) }
                )

                ScheduleEditHistory.NothingToExecuteAutomatically -> NothingToExecuteAutomaticallyTemplate(
                    item = item
                )
            }
        }
    }
}
