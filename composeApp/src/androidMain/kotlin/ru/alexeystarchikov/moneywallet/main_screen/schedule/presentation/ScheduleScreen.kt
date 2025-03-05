package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Composable
fun ScheduleScreen(
    viewModel: ScheduledTransactionsViewModel,
    onAddSchedule: () -> Unit,
    onEditSchedule: (Uuid) -> Unit,
    onEditAndExecuteSchedule: (Uuid) -> Unit,
    onDuplicateSchedule: (Uuid) -> Unit,
    onScheduleHistory: (Uuid) -> Unit
) {
    val schedules by viewModel.scheduleGroups.collectAsState()

    ScheduleContent(
        schedules = schedules,
        hasNoAccounts = viewModel::hasNoAccounts,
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
