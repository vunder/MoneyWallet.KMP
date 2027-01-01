package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_schedule_24
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.recurring_no_items
import moneywallet.composeapp.generated.resources.schedule_empty_message
import moneywallet.composeapp.generated.resources.schedule_group_expired
import moneywallet.composeapp.generated.resources.schedule_group_later
import moneywallet.composeapp.generated.resources.schedule_group_month
import moneywallet.composeapp.generated.resources.schedule_group_next_month
import moneywallet.composeapp.generated.resources.schedule_group_week
import moneywallet.composeapp.generated.resources.schedule_postpone_wrong_date_message
import moneywallet.composeapp.generated.resources.schedule_postpone_wrong_date_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.helpers.skipEndsSeries
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.FabClearance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.ScreenPadding
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.cardPart
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextDaysRow
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation.ScheduleExecutionDialog
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation.ScheduleSkipDialog
import ru.alexeystarchikov.moneywallet.main_screen.presentation.SchedulePostponeDialog
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleGroup
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleSummary
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleTabUiState
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

/** Schedule tab; [state] is null until it is loaded */
@Composable
fun ScheduleContent(
    state: ScheduleTabUiState?,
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

    val actions = ScheduleActions(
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

    var openRow by remember { mutableStateOf<NextDaysRow?>(null) }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        if (state != null) {
            openRow?.let { ScheduleDetailsSheet(it, state.today, actions, onDismiss = { openRow = null }) }
            if (state.groups.isEmpty()) ScheduleEmptyState(Modifier.fillMaxSize())
            else ScheduleList(state, actions, onRowClick = { openRow = it })
        }
    }
}

@Composable
private fun ScheduleList(state: ScheduleTabUiState, actions: ScheduleActions, onRowClick: (NextDaysRow) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("schedule-list"),
        contentPadding = PaddingValues(
            start = ScreenPadding,
            top = ScreenPadding,
            end = ScreenPadding,
            bottom = FabClearance
        )
    ) {
        item(key = "summary") { ScheduleSummaryHeader(state.summary) }
        state.groups.forEach { group ->
            val isOverdue = group is ScheduleGroup.ExpiredGroup
            item(key = group::class.simpleName, contentType = "label") {
                GroupLabel(group, isOverdue, Modifier.animateItem())
            }
            val keys = rowKeys(group.items)
            itemsIndexed(
                items = group.items,
                key = { index, _ -> keys[index] },
                contentType = { _, row -> if (row.isNearest) "row" else "repeat" }
            ) { index, row ->
                Column(Modifier.animateItem().cardPart(isFirst = index == 0, isLast = index == group.items.lastIndex)) {
                    if (index > 0)
                        HorizontalDivider(
                            modifier = Modifier.padding(start = ScheduleRowTextStart, end = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    ScheduleRow(
                        row = row,
                        today = state.today,
                        isOverdue = isOverdue,
                        isMonthShown = group is ScheduleGroup.LaterGroup,
                        onClick = { onRowClick(row) }
                    )
                    if (isOverdue && row.isNearest)
                        ScheduleActionButtons(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                            onExecute = { actions.onExecute(row.model) },
                            onPostpone = { actions.onPostpone(row.model) },
                            onSkip = { actions.onSkip(row.model) }
                        )
                }
            }
        }
    }
}

/** A postponed payment and a repeat of the same schedule can be on the same day, so the date is not unique */
private fun rowKeys(rows: List<NextDaysRow>): List<String> {
    val counts = mutableMapOf<String, Int>()
    return rows.map {
        val key = "${it.model.id} ${it.model.date.value}"
        val count = counts.getOrElse(key) { 0 }
        counts[key] = count + 1
        "$key $count"
    }
}

@Composable
private fun GroupLabel(group: ScheduleGroup, isOverdue: Boolean, modifier: Modifier = Modifier) {
    val name = when (group) {
        is ScheduleGroup.ExpiredGroup -> Res.string.schedule_group_expired
        is ScheduleGroup.ThisWeekGroup -> Res.string.schedule_group_week
        is ScheduleGroup.ThisMonthGroup -> Res.string.schedule_group_month
        is ScheduleGroup.NextMonthGroup -> Res.string.schedule_group_next_month
        is ScheduleGroup.LaterGroup -> Res.string.schedule_group_later
    }
    val color =
        if (isOverdue) customColors.dashboardAmountNegativeColor else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 20.dp, end = 4.dp, bottom = 8.dp)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(stringResource(name), style = MaterialTheme.typography.titleSmall, color = color)
        Text(group.balance, style = MaterialTheme.typography.titleSmall, color = color)
    }
}

@Composable
private fun ScheduleEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Icon(
            modifier = Modifier.size(64.dp),
            painter = painterResource(Res.drawable.baseline_schedule_24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(Res.string.recurring_no_items),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(Res.string.schedule_empty_message),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Preview
@Composable
private fun PreviewScheduleContent() {
    fun row(day: Int, name: String, amount: Amount, isNearest: Boolean = true) = NextDaysRow(
        ScheduleUiModel(
            id = Uuid.random(),
            date = TransactionDate(null, "$day.12", "", LocalDateTime(2026, 12, day, 0, 0)),
            amount = amount,
            categoryName = name,
            accountName = "Checking",
            otherAccountName = "Savings",
            projectName = "Home",
            tags = listOf("fixed"),
            type = ScheduleType.EveryWeek
        ),
        isNearest = isNearest
    )
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ScheduleContent(
            state = ScheduleTabUiState(
                today = LocalDate(2026, 12, 15),
                summary = ScheduleSummary("-$1,593.19", "$800", "$2,393.19"),
                groups = persistentListOf(
                    ScheduleGroup.ExpiredGroup(
                        "-$112.20",
                        persistentListOf(row(13, "Utilities", Amount.ExpenseAmount("-$112.20", BigDecimal.ZERO)))
                    ),
                    ScheduleGroup.ThisWeekGroup(
                        "-$120",
                        persistentListOf(
                            row(15, "Groceries", Amount.ExpenseAmount("-$120", BigDecimal.ZERO)),
                            row(18, "", Amount.TransferAmount("$600", BigDecimal.ZERO, false))
                        )
                    ),
                    ScheduleGroup.ThisMonthGroup(
                        "-$120",
                        persistentListOf(row(22, "Groceries", Amount.ExpenseAmount("-$120", BigDecimal.ZERO), false))
                    )
                )
            ),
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
