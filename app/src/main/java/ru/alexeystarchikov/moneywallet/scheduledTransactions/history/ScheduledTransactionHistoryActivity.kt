package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application.ScheduledTransactionHistoryViewModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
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
import java.util.UUID

@AndroidEntryPoint
class ScheduledTransactionHistoryActivity : ComposableActivityBase() {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun ScreenContent() {
        val viewModel = hiltViewModel<ScheduledTransactionHistoryViewModel>()
        viewModel.setScheduleId(intent?.extras?.getUUID(EXTRA_SCHEDULE_ID) ?: emptyGuid())

        Scaffold(
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 20 / 255f),
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = { Text(text = stringResource(id = R.string.app_name)) },
                    navigationIcon = {
                        IconButton(onClick = { onBackPressedDispatcher.onBackPressed() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                )
            }
        ) { innerPaddings ->
            Box(modifier = Modifier.padding(innerPaddings)) {
                val data = viewModel.uiData.collectAsLazyPagingItems()
                Content(data = data)
            }
        }
    }

    @Composable
    fun Content(data: LazyPagingItems<HistoryItemModel>) {
        Log.d("", "data.count=${data.itemCount}")
        LazyColumn(modifier = Modifier.fillMaxSize()) {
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

    companion object {
        val EXTRA_SCHEDULE_ID =
            ScheduledTransactionHistoryActivity::class.java.name + ".SCHEDULE_ID"

        fun newIntent(context: Context, scheduleId: UUID): Intent =
            Intent(context, ScheduledTransactionHistoryActivity::class.java).apply {
                putUUID(EXTRA_SCHEDULE_ID, scheduleId)
            }
    }
}
