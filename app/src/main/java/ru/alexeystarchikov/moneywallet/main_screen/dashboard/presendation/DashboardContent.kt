package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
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
import androidx.compose.ui.tooling.preview.PreviewLightDark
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
import ru.alexeystarchikov.moneywallet.main_screen.budgets.BudgetDetailsActivity
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValuesState
import ru.alexeystarchikov.moneywallet.main_screen.presentation.SchedulePostponeDialog
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetItem
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetSystemSpacer
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.ScheduledTransactionHistoryActivity
import java.util.Date
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, FlowPreview::class)
@Composable
fun DashboardContent(
    valuesState: DashboardValuesState,
    schedules: ImmutableList<ScheduleUiModel>,
    budgets: ImmutableList<BudgetUiModel>,
    hasNoAccounts: () -> Boolean,
    needAskScheduleExecution: () -> Boolean,
    executeSchedule: (UUID) -> Unit,
    skipSchedule: (UUID) -> Unit,
    postponeSchedule: (UUID, Date) -> Unit,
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

                        val transactionIntent = TransactionActivity.newIntent(localContext)
                        localContext.startActivity(transactionIntent)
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
                onDismissRequest = {
                    contextMenuSchedule = ScheduleUiModel.EMPTY
                },
                sheetState = modalBottomSheetState,
                dragHandle = { }
            ) {
                // execute
                BottomSheetItem(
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
                BottomSheetItem(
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
                BottomSheetItem(
                    icon = Icons.Default.ChevronRight,
                    text = stringResource(id = R.string.schedule_skip),
                    onClick = {
                        scheduleSkipConfirmation = contextMenuSchedule
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )
                // postpone
                BottomSheetItem(
                    icon = Icons.Default.SkipNext,
                    text = stringResource(id = R.string.schedule_postpone),
                    onClick = {
                        schedulePostponeConfirmation = contextMenuSchedule
                        contextMenuSchedule = ScheduleUiModel.EMPTY
                    }
                )

                BottomSheetSystemSpacer()
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPaddings)
                .padding(16.dp),
            state = lazyListState
        ) {
            item {
                CardsContent(valuesState)
            }

            if (schedules.isNotEmpty()) {
                item {
                    Spacer(Modifier.size(8.dp))
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .animateItemPlacement(),
                        text = stringResource(id = R.string.title_schedule),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 24.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )
                }
                items(items = schedules, key = { it.id }) {
                    ScheduleItem(
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .animateItemPlacement(),
                        item = it,
                        onClick = {
                            localContext.startActivity(
                                ScheduledTransactionHistoryActivity.newIntent(localContext, it.id)
                            )
                        },
                        onLingClick = { contextMenuSchedule = it }
                    )
                }
            }

            if (budgets.isNotEmpty()) {
                item {
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .animateItemPlacement(),
                        text = stringResource(id = R.string.title_budgets),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 24.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )
                }
                items(items = budgets, key = { it.id }) {
                    BudgetItem(
                        modifier = Modifier
                            .padding(vertical = 8.dp)
                            .animateItemPlacement(),
                        name = it.name,
                        balance = it.balanceText,
                        percent = it.percent,
                        onClick = {
                            val intent = BudgetDetailsActivity.newIntent(localContext, it.id)
//                            // defining transition animation
//                            val activityOptions =
//                                ActivityOptionsCompat.makeSceneTransitionAnimation(
//                                    requireActivity(),
//                                    androidx.core.util.Pair(
//                                        view.findViewById(R.id.budget_name),
//                                        "name"
//                                    ),
//                                    androidx.core.util.Pair(
//                                        view.findViewById(R.id.budget_balance),
//                                        "balance"
//                                    ),
//                                    androidx.core.util.Pair(
//                                        view.findViewById(R.id.budget_percent),
//                                        "percent"
//                                    ),
//                                    androidx.core.util.Pair(
//                                        view.findViewById(R.id.budget_progress),
//                                        "progress"
//                                    ),
//                                )
//                            startActivity(intent, activityOptions.toBundle())
                            localContext.startActivity(intent)
                        }
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewDashboardScreen() {
    AppTheme {
        DashboardContent(
            valuesState = DashboardValuesState.Empty,
            schedules = persistentListOf(
                ScheduleUiModel(id = UUID.randomUUID()),
                ScheduleUiModel(id = UUID.randomUUID()),
                ScheduleUiModel(id = UUID.randomUUID())
            ),
            budgets = persistentListOf(
                BudgetUiModel.Empty.copy(
                    id = UUID.randomUUID(),
                    name = "Launch",
                    percent = .7f,
                    balanceText = "$-142.55"
                ),
                BudgetUiModel.Empty.copy(
                    id = UUID.randomUUID(),
                    name = "Fun",
                    percent = .12f,
                    balanceText = "$-10.55"
                )
            ),
            hasNoAccounts = { false },
            needAskScheduleExecution = { false },
            executeSchedule = {},
            skipSchedule = {},
            postponeSchedule = { _, _ -> }
        )
    }
}
