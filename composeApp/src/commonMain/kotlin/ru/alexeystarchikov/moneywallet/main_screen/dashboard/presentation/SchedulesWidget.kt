package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dashboard_missed_times
import moneywallet.composeapp.generated.resources.dashboard_next_days
import moneywallet.composeapp.generated.resources.dashboard_overdue
import moneywallet.composeapp.generated.resources.dashboard_overdue_total
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_today
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_tomorrow
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextDaysRow
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextSevenDaysUiState
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

/**
 * Next 7 days widget (#86): card with total in the header; overdue group on top (one row per schedule,
 * "missed K times", own sum), then every occurrence up to today+6. Row: day chip, name, amount.
 * Only nearest rows open the pay / skip / postpone menu.
 */
@Composable
internal fun SchedulesWidget(
    nextDays: NextSevenDaysUiState,
    onClick: (Uuid) -> Unit,
    onLongClick: (ScheduleUiModel) -> Unit
) {
    if (nextDays.isEmpty) return
    ChartCard("dashboard-next-days") {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f).testTag("schedules-title"),
                text = stringResource(Res.string.dashboard_next_days),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                modifier = Modifier.testTag("dashboard-next-days-total"),
                text = nextDays.totalText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (nextDays.overdue.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.dashboard_overdue),
                    style = MaterialTheme.typography.labelMedium,
                    color = OverdueText,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    modifier = Modifier.testTag("dashboard-overdue-total"),
                    text = stringResource(Res.string.dashboard_overdue_total, nextDays.overdueTotalText),
                    style = MaterialTheme.typography.labelMedium,
                    color = OverdueText
                )
            }
        }
        val rows = nextDays.overdue + nextDays.upcoming
        rows.forEachIndexed { i, row ->
            NextDaysItem(row, isOverdue = i < nextDays.overdue.size, divider = i < rows.lastIndex, onClick, onLongClick)
        }
    }
}

private val OverdueText = Color(0xFFB91C1C)

private data class ChipStyle(val background: Color, val content: Color)

@Composable
private fun chipStyle(model: ScheduleUiModel, isOverdue: Boolean): ChipStyle = when {
    isOverdue -> ChipStyle(Color(0xFFFEE2E2), OverdueText)
    model.overdueType == ScheduleOverdue.Today -> ChipStyle(Color(0xFFFFEDD5), Color(0xFF9A3412))
    model.overdueType == ScheduleOverdue.Tomorrow -> ChipStyle(Color(0xFFDCFCE7), Color(0xFF166534))
    else -> ChipStyle(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun chipText(model: ScheduleUiModel, isOverdue: Boolean): String = when {
    isOverdue -> model.date.dateText
    model.overdueType == ScheduleOverdue.Today -> stringResource(Res.string.notifications_schedule_reminder_today)
    model.overdueType == ScheduleOverdue.Tomorrow -> stringResource(Res.string.notifications_schedule_reminder_tomorrow)
    else -> model.date.dateText
}

private fun ScheduleUiModel.title(): String = when {
    amount is Amount.TransferAmount -> "${accountName.orEmpty()} → ${otherAccountName.orEmpty()}"
    else -> receiverName ?: categoryName ?: memo ?: accountName.orEmpty()
}

@Composable
private fun NextDaysItem(
    row: NextDaysRow,
    isOverdue: Boolean,
    divider: Boolean,
    onClick: (Uuid) -> Unit,
    onLongClick: (ScheduleUiModel) -> Unit
) {
    val model = row.model
    val chip = chipStyle(model, isOverdue)
    Column(
        Modifier
            .fillMaxWidth()
            .testTag(if (row.isNearest) "dashboard-next-days-row" else "dashboard-next-days-row-readonly")
            .combinedClickable(
                onClick = { onClick(model.id) },
                onLongClick = if (row.isNearest) ({ onLongClick(model) }) else null
            )
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(chip.background)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                text = chipText(model, isOverdue),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = chip.content
            )
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(
                    text = model.title(),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (row.missed > 1) {
                    Text(
                        modifier = Modifier.testTag("dashboard-missed"),
                        text = stringResource(Res.string.dashboard_missed_times, row.missed),
                        style = MaterialTheme.typography.bodySmall,
                        color = OverdueText
                    )
                }
            }
            Text(
                text = model.amount.text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = when (model.amount) {
                    is Amount.IncomeAmount -> customColors.dashboardAmountPositiveColor
                    is Amount.ExpenseAmount -> customColors.dashboardAmountNegativeColor
                    is Amount.TransferAmount -> customColors.dashboardAmountTransferColor
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        if (divider) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHigh)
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
