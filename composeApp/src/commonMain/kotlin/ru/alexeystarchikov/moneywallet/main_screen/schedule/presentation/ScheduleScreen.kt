package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import kotlin.uuid.Uuid

@Composable
fun ScheduleScreen(
    viewModel: ScheduledTransactionsViewModel,
    onAddSchedule: () -> Unit,
    onEditSchedule: (Uuid) -> Unit,
    onEditAndExecuteSchedule: (Uuid) -> Unit,
    onDuplicateSchedule: (Uuid) -> Unit,
    onScheduleHistory: (Uuid) -> Unit
) {
    val schedules by viewModel.scheduleGroups.collectAsState(initial = persistentListOf())
    val noAccounts = viewModel.noAccountsFlow.collectAsState(initial = true)

    ScheduleContent(
        schedules = schedules,
        hasNoAccounts = noAccounts,
        onAddSchedule = onAddSchedule,
        onEditSchedule = onEditSchedule,
        onEditAndExecuteSchedule = onEditAndExecuteSchedule,
        onDuplicateSchedule = onDuplicateSchedule,
        onScheduleHistory = onScheduleHistory,
        needAskScheduleExecution = viewModel::needAskScheduleExecution,
        executeSchedule = viewModel::execute,
        skipSchedule = viewModel::skip,
        postponeSchedule = viewModel::postpone,
        deleteSchedule = viewModel::delete
    )
}
