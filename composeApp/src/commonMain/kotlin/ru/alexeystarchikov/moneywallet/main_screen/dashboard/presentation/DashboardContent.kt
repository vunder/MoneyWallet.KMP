package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import moneywallet.composeapp.generated.resources.baseline_chevron_right_24
import moneywallet.composeapp.generated.resources.baseline_edit_24
import moneywallet.composeapp.generated.resources.baseline_play_arrow_24
import moneywallet.composeapp.generated.resources.baseline_skip_next_24
import moneywallet.composeapp.generated.resources.schedule_edit_and_execute
import moneywallet.composeapp.generated.resources.schedule_execute
import moneywallet.composeapp.generated.resources.schedule_postpone
import moneywallet.composeapp.generated.resources.schedule_postpone_wrong_date_message
import moneywallet.composeapp.generated.resources.schedule_postpone_wrong_date_title
import moneywallet.composeapp.generated.resources.schedule_skip
import moneywallet.composeapp.generated.resources.title_budgets
import moneywallet.composeapp.generated.resources.title_schedule
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.helpers.skipEndsSeries
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValuesState
import ru.alexeystarchikov.moneywallet.main_screen.presentation.SchedulePostponeDialog
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetItem
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetSystemSpacer
import ru.alexeystarchikov.moneywallet.presentation.dialogs.NoAccountsDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    valuesState: State<DashboardValuesState>,
    format: (BigDecimal) -> String,
    schedules: ImmutableList<ScheduleUiModel>,
    budgets: ImmutableList<BudgetUiModel>,
    hasNoAccounts: State<Boolean>,
    onDashboardTransactions: (ReviewType) -> Unit,
    period: DashboardPeriod = DashboardPeriod.Default,
    onPeriodChange: (DashboardPeriod) -> Unit = {},
    onAddTransaction: () -> Unit,
    needAskScheduleExecution: () -> Boolean,
    executeSchedule: (Uuid) -> Unit,
    editAndExecuteSchedule: (Uuid) -> Unit,
    getNextPayDate: suspend (Uuid, Int) -> String,
    skipSchedule: (Uuid, Int) -> Unit,
    postponeSchedule: (Uuid, LocalDateTime) -> Unit,
    onScheduleClick: (Uuid) -> Unit,
    onBudgetClick: (Uuid) -> Unit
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
                editAndExecuteSchedule(scheduleEditAndExecuteConfirmation.id)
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
                schedulePostponeError = false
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
                    onAddTransaction()
                }
            }) {
                Icon(painterResource(Res.drawable.baseline_add_24), null)
            }
        }
    ) { innerPaddings ->

        var contextMenuSchedule by remember { mutableStateOf(ScheduleUiModel.EMPTY) }
        if (contextMenuSchedule != ScheduleUiModel.EMPTY) {
            val modalBottomSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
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
                            editAndExecuteSchedule(contextMenuSchedule.id)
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

                BottomSheetSystemSpacer()
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
//                .padding(innerPaddings)
            ,
            contentPadding = PaddingValues(16.dp),
            state = lazyListState
        ) {
            item(key = 1) {
                CardsContent(
                    state = valuesState,
                    period = period,
                    onPeriodChange = onPeriodChange,
                    format = format,
                    onCardClick = onDashboardTransactions
                )
            }

            if (schedules.isNotEmpty()) {
                item(key = 2) {
                    Text(
                        modifier = Modifier
                            .testTag("schedules-title")
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 8.dp)
                            .animateItem(),
                        text = stringResource(Res.string.title_schedule),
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
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .animateItem(),
                        item = it,
                        onClick = { onScheduleClick(it.id) },
                        onLongClick = { contextMenuSchedule = it }
                    )
                }
            }

            if (budgets.isNotEmpty()) {
                item(key = 3) {
                    Text(
                        modifier = Modifier
                            .testTag("budgets-title")
                            .fillMaxWidth()
                            .padding(
                                top = if (schedules.isNotEmpty()) 8.dp else 16.dp,
                                bottom = 8.dp
                            )
                            .animateItem(),
                        text = stringResource(Res.string.title_budgets),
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
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .animateItem(),
                        name = it.name,
                        balance = it.balanceText,
                        percent = it.percent,
                        percentText = it.percentText,
                        onClick = { onBudgetClick(it.id) }
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewDashboardScreen() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        DashboardContent(
            valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
            format = { "$$it" },
            schedules = persistentListOf(
                ScheduleUiModel(id = Uuid.new()),
                ScheduleUiModel(id = Uuid.new()),
                ScheduleUiModel(id = Uuid.new())
            ),
            budgets = persistentListOf(
                BudgetUiModel.Empty.copy(
                    id = Uuid.new(),
                    name = "Launch",
                    percent = .7f,
                    balanceText = "$-142.55"
                ),
                BudgetUiModel.Empty.copy(
                    id = Uuid.new(),
                    name = "Fun",
                    percent = .12f,
                    balanceText = "$-10.55"
                )
            ),
            hasNoAccounts = remember { mutableStateOf(false) },
            onDashboardTransactions = {},
            onAddTransaction = {},
            needAskScheduleExecution = { false },
            executeSchedule = {},
            editAndExecuteSchedule = {},
            getNextPayDate = { _, _ -> "" },
            skipSchedule = { _, _ -> },
            postponeSchedule = { _, _ -> },
            onScheduleClick = {},
            onBudgetClick = {}
        )
    }
}
