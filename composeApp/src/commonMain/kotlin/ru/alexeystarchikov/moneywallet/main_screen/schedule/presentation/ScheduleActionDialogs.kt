package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.schedule_postpone_wrong_date_message
import moneywallet.composeapp.generated.resources.schedule_postpone_wrong_date_title
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.helpers.skipEndsSeries
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation.ScheduleExecutionDialog
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation.ScheduleSkipDialog
import ru.alexeystarchikov.moneywallet.main_screen.presentation.SchedulePostponeDialog

/** [ScheduleActions] with the dialogs they need: confirmations, the number of skipped payments and the postponed date */
@Composable
internal fun rememberScheduleActions(
    onEditSchedule: (Uuid) -> Unit,
    onEditAndExecuteSchedule: (Uuid) -> Unit,
    onDuplicateSchedule: (Uuid) -> Unit,
    onScheduleHistory: (Uuid) -> Unit,
    needAskScheduleExecution: () -> Boolean,
    executeSchedule: (Uuid) -> Unit,
    getNextPayDate: suspend (Uuid, Int) -> String,
    skipSchedule: (Uuid, Int) -> Unit,
    postponeSchedule: (Uuid, LocalDateTime) -> Unit,
    deleteSchedule: (Uuid) -> Unit
): ScheduleActions {
    var scheduleExecuteConfirmation by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
    if (scheduleExecuteConfirmation != ScheduleUiModel.EMPTY) {
        ScheduleExecutionDialog(
            date = scheduleExecuteConfirmation.date.dateText,
            amount = scheduleExecuteConfirmation.amount.text,
            isLastOccurrence = scheduleExecuteConfirmation.isLastOccurrence,
            onConfirm = {
                executeSchedule(scheduleExecuteConfirmation.id)
                scheduleExecuteConfirmation = ScheduleUiModel.EMPTY
            },
            onDismiss = { scheduleExecuteConfirmation = ScheduleUiModel.EMPTY }
        )
    }

    var scheduleEditAndExecuteConfirmation by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
    if (scheduleEditAndExecuteConfirmation != ScheduleUiModel.EMPTY) {
        ScheduleExecutionDialog(
            date = scheduleEditAndExecuteConfirmation.date.dateText,
            amount = scheduleEditAndExecuteConfirmation.amount.text,
            isLastOccurrence = true,
            onConfirm = {
                onEditAndExecuteSchedule(scheduleEditAndExecuteConfirmation.id)
                scheduleEditAndExecuteConfirmation = ScheduleUiModel.EMPTY
            },
            onDismiss = { scheduleEditAndExecuteConfirmation = ScheduleUiModel.EMPTY }
        )
    }

    var scheduleSkipConfirmation by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
    if (scheduleSkipConfirmation != ScheduleUiModel.EMPTY) {
        val counter = remember { mutableStateOf(1) }
        val nextDate = remember { mutableStateOf("") }
        LaunchedEffect(counter.value) {
            nextDate.value = getNextPayDate(scheduleSkipConfirmation.id, counter.value)
        }
        ScheduleSkipDialog(
            date = scheduleSkipConfirmation.date.dateText,
            amount = scheduleSkipConfirmation.amount.text,
            skipCount = counter,
            onIncSkip = { counter.value += 1 },
            onDecSkip = { counter.value = (counter.value - 1).coerceAtLeast(1) },
            nextDate = nextDate,
            endsSeries = skipEndsSeries(scheduleSkipConfirmation.remainingOccurrences, counter.value),
            onConfirm = {
                skipSchedule(scheduleSkipConfirmation.id, counter.value)
                scheduleSkipConfirmation = ScheduleUiModel.EMPTY
            },
            onDismiss = { scheduleSkipConfirmation = ScheduleUiModel.EMPTY }
        )
    }

    var schedulePostponeConfirmation by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
    var schedulePostponeError by remember { mutableStateOf(false) }
    if (schedulePostponeConfirmation != ScheduleUiModel.EMPTY && !schedulePostponeError) {
        SchedulePostponeDialog(
            date = schedulePostponeConfirmation.date.value,
            onDismiss = { schedulePostponeConfirmation = ScheduleUiModel.EMPTY },
            onConfirm = {
                if (it.date <= schedulePostponeConfirmation.date.value.date) {
                    schedulePostponeError = true
                } else {
                    postponeSchedule(schedulePostponeConfirmation.id, it)
                }
                schedulePostponeConfirmation = ScheduleUiModel.EMPTY
            }
        )
    }
    if (schedulePostponeError) {
        AlertDialog(
            onDismissRequest = {
                schedulePostponeError = false
            },
            title = { Text(stringResource(Res.string.schedule_postpone_wrong_date_title)) },
            text = { Text(stringResource(Res.string.schedule_postpone_wrong_date_message)) },
            confirmButton = {
                TextButton(onClick = { schedulePostponeError = false }) {
                    Text(stringResource(Res.string.dialog_ok))
                }
            }
        )
    }

    var schedule2Delete by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
    if (schedule2Delete != ScheduleUiModel.EMPTY) {
        ScheduleDeleteDialog(
            date = schedule2Delete.date.dateText,
            amount = schedule2Delete.amount.text,
            onDismiss = { schedule2Delete = ScheduleUiModel.EMPTY },
            onConfirm = {
                deleteSchedule(schedule2Delete.id)
                schedule2Delete = ScheduleUiModel.EMPTY
            }
        )
    }

    return ScheduleActions(
        onExecute = {
            if (needAskScheduleExecution() || it.isLastOccurrence) scheduleExecuteConfirmation = it
            else executeSchedule(it.id)
        },
        onPostpone = { schedulePostponeConfirmation = it },
        onSkip = { scheduleSkipConfirmation = it },
        onEditAndExecute = {
            if (it.isLastOccurrence) scheduleEditAndExecuteConfirmation = it
            else onEditAndExecuteSchedule(it.id)
        },
        onEdit = { onEditSchedule(it.id) },
        onDuplicate = { onDuplicateSchedule(it.id) },
        onHistory = { onScheduleHistory(it.id) },
        onDelete = { schedule2Delete = it }
    )
}
