package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleStartEffect
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import kotlin.uuid.Uuid

@Composable
fun ScheduleScreen(
    viewModel: ScheduledTransactionsViewModel,
    onEditSchedule: (Uuid) -> Unit,
    onEditAndExecuteSchedule: (Uuid) -> Unit,
    onDuplicateSchedule: (Uuid) -> Unit,
    onScheduleHistory: (Uuid) -> Unit,
    onOpenCalendar: () -> Unit
) {
    val state by viewModel.scheduleTab.collectAsState()
    // ON_START, not first composition: the app may be resumed on another day without recomposing
    LifecycleStartEffect(Unit) {
        viewModel.refresh()
        onStopOrDispose {}
    }

    ScheduleContent(
        state = state,
        onEditSchedule = onEditSchedule,
        onEditAndExecuteSchedule = onEditAndExecuteSchedule,
        onDuplicateSchedule = onDuplicateSchedule,
        onScheduleHistory = onScheduleHistory,
        needAskScheduleExecution = viewModel::needAskScheduleExecution,
        executeSchedule = viewModel::execute,
        getNextPayDate = viewModel::getNextPayDate,
        skipSchedule = viewModel::skip,
        postponeSchedule = viewModel::postpone,
        deleteSchedule = viewModel::delete,
        onOpenCalendar = onOpenCalendar
    )
}
