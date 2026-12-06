package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import moneywallet.composeapp.generated.resources.baseline_chevron_right_24
import moneywallet.composeapp.generated.resources.baseline_content_copy_24
import moneywallet.composeapp.generated.resources.baseline_delete_24
import moneywallet.composeapp.generated.resources.baseline_edit_24
import moneywallet.composeapp.generated.resources.baseline_list_24
import moneywallet.composeapp.generated.resources.baseline_play_arrow_24
import moneywallet.composeapp.generated.resources.baseline_skip_next_24
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.budget_edit
import moneywallet.composeapp.generated.resources.recurring_no_items
import moneywallet.composeapp.generated.resources.schedule_edit_and_execute
import moneywallet.composeapp.generated.resources.schedule_execute
import moneywallet.composeapp.generated.resources.schedule_group_expired
import moneywallet.composeapp.generated.resources.schedule_group_later
import moneywallet.composeapp.generated.resources.schedule_group_month
import moneywallet.composeapp.generated.resources.schedule_group_next_month
import moneywallet.composeapp.generated.resources.schedule_group_week
import moneywallet.composeapp.generated.resources.schedule_postpone
import moneywallet.composeapp.generated.resources.schedule_postpone_wrong_date_message
import moneywallet.composeapp.generated.resources.schedule_postpone_wrong_date_title
import moneywallet.composeapp.generated.resources.schedule_show_history
import moneywallet.composeapp.generated.resources.schedule_skip
import moneywallet.composeapp.generated.resources.transaction_duplicate
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.helpers.skipEndsSeries
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation.ScheduleExecutionDialog
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation.ScheduleSkipDialog
import ru.alexeystarchikov.moneywallet.main_screen.presentation.SchedulePostponeDialog
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleGroup
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetItem
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetSystemSpacer
import ru.alexeystarchikov.moneywallet.presentation.dialogs.NoAccountsDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.ScheduledTransactionListItem
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleContent(
    schedules: ImmutableList<ScheduleGroup>,
    hasNoAccounts: State<Boolean>,
    onAddSchedule: () -> Unit,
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
) {
    var noAccountsDialog by remember { mutableStateOf(false) }
    if (noAccountsDialog) {
        NoAccountsDialog { noAccountsDialog = false }
    }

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
                if (it < schedulePostponeConfirmation.date.value) {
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
                schedulePostponeError = false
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

    val lazyListState = rememberLazyListState()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                if (hasNoAccounts.value) {
                    noAccountsDialog = true
                } else {
                    onAddSchedule()
                }
            }) {
                Icon(painterResource(Res.drawable.baseline_add_24), null)
            }
        }
    ) { innerPaddings ->
        var contextMenuSchedule by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
        if (contextMenuSchedule != ScheduleUiModel.EMPTY) {
            val modalBottomSheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
            )
            ModalBottomSheet(
                onDismissRequest = { contextMenuSchedule = ScheduleUiModel.EMPTY },
                sheetState = modalBottomSheetState,
                dragHandle = { }
            ) {
                // edit
                BottomSheetItem(
                    icon = Res.drawable.baseline_edit_24,
                    text = stringResource(Res.string.budget_edit),
                    onClick = {
                        onEditSchedule(contextMenuSchedule.id)
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // execute
                BottomSheetItem(
                    icon = Res.drawable.baseline_play_arrow_24,
                    text = stringResource(Res.string.schedule_execute),
                    onClick = {
                        if (needAskScheduleExecution() || contextMenuSchedule.isLastOccurrence) {
                            scheduleExecuteConfirmation = contextMenuSchedule
                        } else {
                            executeSchedule(contextMenuSchedule.id)
                        }
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // edit & execute
                BottomSheetItem(
                    icon = Res.drawable.baseline_edit_24,
                    text = stringResource(Res.string.schedule_edit_and_execute),
                    onClick = {
                        if (contextMenuSchedule.isLastOccurrence) {
                            scheduleEditAndExecuteConfirmation = contextMenuSchedule
                        } else {
                            onEditAndExecuteSchedule(contextMenuSchedule.id)
                        }
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // skip
                BottomSheetItem(
                    icon = Res.drawable.baseline_chevron_right_24,
                    text = stringResource(Res.string.schedule_skip),
                    onClick = {
                        scheduleSkipConfirmation = contextMenuSchedule
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // postpone
                BottomSheetItem(
                    icon = Res.drawable.baseline_skip_next_24,
                    text = stringResource(Res.string.schedule_postpone),
                    onClick = {
                        schedulePostponeConfirmation = contextMenuSchedule
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // delete
                BottomSheetItem(
                    icon = Res.drawable.baseline_delete_24,
                    text = stringResource(Res.string.budget_delete),
                    onClick = {
                        schedule2Delete = contextMenuSchedule
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // duplicate
                BottomSheetItem(
                    icon = Res.drawable.baseline_content_copy_24,
                    text = stringResource(Res.string.transaction_duplicate),
                    onClick = {
                        onDuplicateSchedule(contextMenuSchedule.id)
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // history
                BottomSheetItem(
                    icon = Res.drawable.baseline_list_24,
                    text = stringResource(Res.string.schedule_show_history),
                    onClick = {
                        onScheduleHistory(contextMenuSchedule.id)
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )

                BottomSheetSystemSpacer()
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
//                .padding(innerPaddings),
            state = lazyListState
        ) {
            if (schedules.isEmpty()) {
                item {
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 55.dp)
                            .animateItem(),
                        text = stringResource(Res.string.recurring_no_items),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            schedules.forEach { group ->
                stickyHeader(key = group::class.simpleName) {
                    val name = when (group) {
                        is ScheduleGroup.ExpiredGroup -> stringResource(Res.string.schedule_group_expired)
                        is ScheduleGroup.ThisWeekGroup -> stringResource(Res.string.schedule_group_week)
                        is ScheduleGroup.ThisMonthGroup -> stringResource(Res.string.schedule_group_month)
                        is ScheduleGroup.NextMonthGroup -> stringResource(Res.string.schedule_group_next_month)
                        is ScheduleGroup.LaterGroup -> stringResource(Res.string.schedule_group_later)
                    }
                    ScheduleHeaderItem(
                        modifier = Modifier.animateItem().fillMaxWidth(),
                        name = name,
                        balance = group.balance
                    )
                }

                items(items = group.items, key = { it.id }) {
                    val clickHandler = remember(it.id) { { onEditSchedule(it.id) } }
                    val longClickHandler = remember(it.id) { { contextMenuSchedule = it } }
                    ScheduledTransactionListItem(
                        modifier = Modifier.animateItem().padding(horizontal = 8.dp),
                        item = it,
                        onClick = clickHandler,
                        onLongClick = longClickHandler
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewScheduleContentScreen() {
    AppTheme {
        ScheduleContent(
            schedules = persistentListOf(),
            hasNoAccounts = remember { mutableStateOf(false) },
            onAddSchedule = {},
            onEditSchedule = {},
            onEditAndExecuteSchedule = {},
            onDuplicateSchedule = {},
            onScheduleHistory = {},
            needAskScheduleExecution = { false },
            executeSchedule = {},
            getNextPayDate = { _, _ -> "" },
            skipSchedule = { _, _ -> },
            postponeSchedule = { _, _ -> },
            deleteSchedule = {}
        )
    }
}
