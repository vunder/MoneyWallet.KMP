package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onEach
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.ContextMenuItem
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.NoAccountsDialog
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.ScheduleExecutionDialog
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.ScheduleSkipDialog
import ru.alexeystarchikov.moneywallet.main_screen.presentation.SchedulePostponeDialog
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleGroup
import ru.alexeystarchikov.moneywallet.presentation.ui.ScheduledTransactionListItem
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.ScheduledTransactionHistoryActivity
import java.util.Date
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, FlowPreview::class)
@Composable
fun ScheduleContentScreen(
    schedules: ImmutableList<ScheduleGroup>,
    hasNoAccounts: () -> Boolean,
    needAskScheduleExecution: () -> Boolean,
    executeSchedule: (UUID) -> Unit,
    skipSchedule: (UUID) -> Unit,
    postponeSchedule: (UUID, Date) -> Unit,
    deleteSchedule:(UUID)->Unit
) {
    val localContext = LocalContext.current
    var noAccountsDialog by remember { mutableStateOf(false) }
    if (noAccountsDialog) {
        NoAccountsDialog { noAccountsDialog = false }
    }

    var scheduleExecuteConfirmation by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
    if (scheduleExecuteConfirmation != ScheduleUiModel.EMPTY) {
        ScheduleExecutionDialog(
            date = scheduleExecuteConfirmation.date.dateText,
            amount = scheduleExecuteConfirmation.amount.text,
            onConfirm = {
                executeSchedule(scheduleExecuteConfirmation.id)
                scheduleExecuteConfirmation = ScheduleUiModel.EMPTY
            },
            onDismiss = { scheduleExecuteConfirmation = ScheduleUiModel.EMPTY }
        )
    }

    var scheduleSkipConfirmation by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
    if (scheduleSkipConfirmation != ScheduleUiModel.EMPTY) {
        ScheduleSkipDialog(
            date = scheduleSkipConfirmation.date.dateText,
            amount = scheduleSkipConfirmation.amount.text,
            onConfirm = {
                skipSchedule(scheduleSkipConfirmation.id)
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
                if (it.before(schedulePostponeConfirmation.date.value)) {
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
            title = { Text(stringResource(id = R.string.schedule_postpone_wrong_date_title)) },
            text = { Text(stringResource(id = R.string.schedule_postpone_wrong_date_message)) },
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
            var fabVisibility by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                snapshotFlow { lazyListState.firstVisibleItemScrollOffset }
                    .onEach { fabVisibility = false }
                    .debounce(500)
                    .onEach { fabVisibility = true }
                    .collect {}
            }

            AnimatedVisibility(visible = fabVisibility) {
                FloatingActionButton(onClick = {
                    if (hasNoAccounts()) {
                        noAccountsDialog = true
                    } else {
                        val scheduleIntent =
                            TransactionActivity.newScheduledIntent(localContext, emptyGuid())
                        localContext.startActivity(scheduleIntent)
                    }
                }) {
                    Icon(Icons.Default.Add, null)
                }
            }
        }
    ) { innerPaddings ->
        var contextMenuSchedule by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
        if (contextMenuSchedule != ScheduleUiModel.EMPTY) {
            val modalBottomSheetState = rememberModalBottomSheetState()
            ModalBottomSheet(
                modifier = Modifier.padding(innerPaddings),
                onDismissRequest = { contextMenuSchedule = ScheduleUiModel.EMPTY },
                sheetState = modalBottomSheetState,
                dragHandle = { }
            ) {
                // edit
                ContextMenuItem(
                    icon = Icons.Default.Edit,
                    text = stringResource(id = R.string.budget_edit),
                    onClick = {
                        val scheduledTransactionIntent =
                            TransactionActivity.newScheduledIntent(
                                localContext,
                                contextMenuSchedule.id
                            )
                        localContext.startActivity(scheduledTransactionIntent)
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // execute
                ContextMenuItem(
                    icon = Icons.Default.PlayArrow,
                    text = stringResource(id = R.string.schedule_execute),
                    onClick = {
                        if (needAskScheduleExecution()) {
                            scheduleExecuteConfirmation = contextMenuSchedule
                        } else {
                            executeSchedule(contextMenuSchedule.id)
                        }
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // edit & execute
                ContextMenuItem(
                    icon = Icons.Default.Edit,
                    text = stringResource(id = R.string.schedule_edit_and_execute),
                    onClick = {
                        val transactionIntent = TransactionActivity.newScheduleExecuteIntent(
                            localContext,
                            contextMenuSchedule.id
                        )
                        localContext.startActivity(transactionIntent)
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // skip
                ContextMenuItem(
                    icon = Icons.Default.ChevronRight,
                    text = stringResource(id = R.string.schedule_skip),
                    onClick = {
                        scheduleSkipConfirmation = contextMenuSchedule
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // postpone
                ContextMenuItem(
                    icon = Icons.Default.SkipNext,
                    text = stringResource(id = R.string.schedule_postpone),
                    onClick = {
                        schedulePostponeConfirmation = contextMenuSchedule
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // delete
                ContextMenuItem(
                    icon = Icons.Default.Delete,
                    text = stringResource(id = R.string.budget_delete),
                    onClick = {
                        schedule2Delete = contextMenuSchedule
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // duplicate
                ContextMenuItem(
                    icon = Icons.Default.ContentCopy,
                    text = stringResource(id = R.string.transaction_duplicate),
                    onClick = {
                        val scheduledTransactionIntent =
                            TransactionActivity.newScheduledIntent(
                                localContext,
                                contextMenuSchedule.id,
                                true
                            )
                        localContext.startActivity(scheduledTransactionIntent)
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // history
                ContextMenuItem(
                    icon = Icons.AutoMirrored.Default.List,
                    text = stringResource(id = R.string.schedule_show_history),
                    onClick = {
                        localContext.startActivity(
                            ScheduledTransactionHistoryActivity.newIntent(
                                localContext,
                                contextMenuSchedule.id
                            )
                        )
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )

                Spacer(Modifier.size(12.dp))
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPaddings),
            state = lazyListState
        ) {
            if (schedules.isEmpty()) {
                item {
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 55.dp)
                            .animateItemPlacement(),
                        text = stringResource(id = R.string.recurring_no_items),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            schedules.forEach { group ->
                stickyHeader {
                    val name = when (group) {
                        is ScheduleGroup.ExpiredGroup -> stringResource(id = R.string.schedule_group_expired)
                        is ScheduleGroup.ThisWeekGroup -> stringResource(id = R.string.schedule_group_week)
                        is ScheduleGroup.ThisMonthGroup -> stringResource(id = R.string.schedule_group_month)
                        is ScheduleGroup.LaterGroup -> stringResource(id = R.string.schedule_group_later)
                    }
                    ScheduleHeaderItem(name, group.balance)
                }

                items(items = group.items, key = { it.id }) {
                    ScheduledTransactionListItem(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        item = it,
                        onClick = {
                            val scheduledTransactionIntent =
                                TransactionActivity.newScheduledIntent(
                                    localContext,
                                    it.id
                                )
                            localContext.startActivity(scheduledTransactionIntent)
                        },
                        onLongClick = { contextMenuSchedule = it}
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
        ScheduleContentScreen(
            schedules = persistentListOf(),
            hasNoAccounts = { false },
            needAskScheduleExecution = { false },
            executeSchedule = {},
            skipSchedule = {},
            postponeSchedule = { _, _ -> },
            deleteSchedule = {}
        )
    }
}
