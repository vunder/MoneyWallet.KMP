package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import android.os.Bundle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.CreateTemplate
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.DeleteTemplate
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.EditAndExecuteTemplate
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.EditTemplate
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.ExecuteAutomaticallyTemplate
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.ExecuteTemplate
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.NothingToExecuteAutomaticallyTemplate
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.NothingToExecuteTemplate
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.PostponeTemplate
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.SkipTemplate

@AndroidEntryPoint
class ScheduledTransactionHistoryFragment : ComposableFragmentBase() {
    private val viewModel: ScheduledTransactionHistoryViewModel by activityViewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scheduleId =
            requireArguments().getUUID(ScheduledTransactionHistoryActivity.EXTRA_SCHEDULE_ID)
        viewModel.setScheduleId(scheduleId)
    }

    @Composable
    override fun ComposableContent() {
        val data by viewModel.uiData.collectAsState(initial = emptyList())

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(
                items = data,
                key = { it.current.id.toString() + it.previous?.id?.toString() }) { item ->
                when (item.current.editMode) {
                    ScheduleEditHistory.Create -> CreateTemplate(item = item.current)
                    ScheduleEditHistory.Edit -> EditTemplate(
                        item = item.current,
                        prevItem = item.previous
                    )

                    ScheduleEditHistory.Delete -> DeleteTemplate(item = item.current)
                    ScheduleEditHistory.Skip -> SkipTemplate(item = item.current)
                    ScheduleEditHistory.Postpone -> PostponeTemplate(item = item.current)
                    ScheduleEditHistory.Execute -> ExecuteTemplate(
                        item = item.current,
                        prevItem = item.previous
                    )

                    ScheduleEditHistory.EditAndExecute -> EditAndExecuteTemplate(
                        item = item.current,
                        prevItem = item.previous
                    )

                    ScheduleEditHistory.NothingToExecute -> NothingToExecuteTemplate(item = item.current)
                    ScheduleEditHistory.ExecuteAutomatically -> ExecuteAutomaticallyTemplate(
                        item = item.current,
                        prevItem = item.previous
                    )

                    ScheduleEditHistory.NothingToExecuteAutomatically -> NothingToExecuteAutomaticallyTemplate(
                        item = item.current
                    )
                }
            }
        }
    }
}
