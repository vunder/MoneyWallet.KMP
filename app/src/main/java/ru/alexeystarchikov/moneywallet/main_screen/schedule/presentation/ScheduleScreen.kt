package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel

@Composable
fun ScheduleScreen(
    viewModel: ScheduledTransactionsViewModel,
    onAddSchedule: () -> Unit,
) {
    val schedules by viewModel.scheduleGroups.collectAsState()

    ScheduleContent(
        schedules = schedules,
        hasNoAccounts = viewModel::hasNoAccounts,
        onAddSchedule = onAddSchedule,
        needAskScheduleExecution = viewModel::needAskScheduleExecution,
        executeSchedule = viewModel::execute,
        skipSchedule = viewModel::skip,
        postponeSchedule = viewModel::postpone,
        deleteSchedule = viewModel::delete
    )
}
