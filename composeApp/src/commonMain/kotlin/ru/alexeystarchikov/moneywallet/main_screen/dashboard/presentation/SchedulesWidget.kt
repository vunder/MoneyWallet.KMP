package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import moneywallet.composeapp.generated.resources.dashboard_next_days
import moneywallet.composeapp.generated.resources.dashboard_overdue
import moneywallet.composeapp.generated.resources.dashboard_overdue_total
import moneywallet.composeapp.generated.resources.dashboard_missed_times
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextDaysRow
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextSevenDaysUiState
import ru.alexeystarchikov.moneywallet.toImmutableList
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.persistentListOf
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.title_schedule
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import kotlin.uuid.Uuid

/**
 * Next 7 days widget (#86): overdue group on top (one row per schedule, "missed K times", own sum),
 * then every occurrence up to today+6 with the total. Only nearest rows open the pay / skip / postpone menu.
 */
@Composable
internal fun SchedulesWidget(
    nextDays: NextSevenDaysUiState,
    onClick: (Uuid) -> Unit,
    onLongClick: (ScheduleUiModel) -> Unit
) {
    if (nextDays.isEmpty) return
    Column(Modifier.fillMaxWidth().testTag("dashboard-next-days")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { WidgetTitle(stringResource(Res.string.dashboard_next_days), "schedules-title") }
            Text(
                modifier = Modifier.testTag("dashboard-next-days-total"),
                text = nextDays.totalText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (nextDays.overdue.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.dashboard_overdue),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    modifier = Modifier.testTag("dashboard-overdue-total"),
                    text = stringResource(Res.string.dashboard_overdue_total, nextDays.overdueTotalText),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
            nextDays.overdue.forEach { NextDaysItem(it, onClick, onLongClick) }
        }
        nextDays.upcoming.forEach { NextDaysItem(it, onClick, onLongClick) }
    }
}

@Composable
private fun NextDaysItem(row: NextDaysRow, onClick: (Uuid) -> Unit, onLongClick: (ScheduleUiModel) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        ScheduleItem(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(if (row.isNearest) "dashboard-next-days-row" else "dashboard-next-days-row-readonly"),
            item = row.model,
            onClick = { onClick(row.model.id) },
            onLongClick = { if (row.isNearest) onLongClick(row.model) }
        )
        if (row.missed > 1) {
            Text(
                modifier = Modifier.padding(start = 16.dp).testTag("dashboard-missed"),
                text = stringResource(Res.string.dashboard_missed_times, row.missed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Preview(heightDp = 300)
@Composable
private fun PreviewSchedulesWidget() {
    AppTheme {
        SchedulesWidget(
            nextDays = previewNextDays(persistentListOf(
                ScheduleUiModel(
                    id = Uuid.random(),
                    date = TransactionDate(year = null, dateText = "12.06", timeText = "", value = LocalDateTime(2026, 6, 12, 0, 0)),
                    amount = Amount.ExpenseAmount("-1 950 Kč", BigDecimal.fromInt(-1950)),
                    accountName = "Debit card",
                    receiverName = "Mobile operator",
                    type = ScheduleType.EveryMonth,
                    overdueType = ScheduleOverdue.Overdue(2)
                ),
                ScheduleUiModel(
                    id = Uuid.random(),
                    date = TransactionDate(year = null, dateText = "14.06", timeText = "", value = LocalDateTime(2026, 6, 14, 0, 0)),
                    amount = Amount.ExpenseAmount("-464.70 Kč", BigDecimal.fromInt(-465)),
                    accountName = "Credit card",
                    receiverName = "Streaming",
                    type = ScheduleType.EveryMonth,
                    overdueType = ScheduleOverdue.Today
                ),
                ScheduleUiModel(
                    id = Uuid.random(),
                    date = TransactionDate(year = null, dateText = "15.06", timeText = "", value = LocalDateTime(2026, 6, 15, 0, 0)),
                    amount = Amount.IncomeAmount("+85 000 Kč", BigDecimal.fromInt(85000)),
                    accountName = "Debit card",
                    categoryName = "Salary",
                    type = ScheduleType.EveryMonth,
                    overdueType = ScheduleOverdue.Tomorrow
                ),
                ScheduleUiModel(
                    id = Uuid.random(),
                    date = TransactionDate(year = null, dateText = "18.06", timeText = "", value = LocalDateTime(2026, 6, 18, 0, 0)),
                    amount = Amount.TransferAmount("-5 000 Kč", BigDecimal.fromInt(-5000), isIncome = false),
                    accountName = "Debit card",
                    otherAccountName = "Savings",
                    type = ScheduleType.EveryMonth,
                    overdueType = ScheduleOverdue.Later(5),
                    isLastOccurrence = true
                )
            )),
            onClick = {},
            onLongClick = {}
        )
    }
}

private fun previewNextDays(models: List<ScheduleUiModel>) = NextSevenDaysUiState(
    overdue = persistentListOf(NextDaysRow(models.first(), isNearest = true, missed = 2)),
    upcoming = models.drop(1).mapIndexed { i, m -> NextDaysRow(m, isNearest = i < 2) }.toImmutableList(),
    overdueTotalText = "-3 900 Kč",
    totalText = "-5 464.70 Kč"
)
