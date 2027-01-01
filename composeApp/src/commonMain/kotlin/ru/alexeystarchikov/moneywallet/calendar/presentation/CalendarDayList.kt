package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_downward_24
import moneywallet.composeapp.generated.resources.baseline_arrow_upward_24
import moneywallet.composeapp.generated.resources.baseline_swap_horiz_24
import moneywallet.composeapp.generated.resources.calendar_done
import moneywallet.composeapp.generated.resources.calendar_no_payments
import moneywallet.composeapp.generated.resources.calendar_planned
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarDayUiModel
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarRow
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.cardPart
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.PaymentRow
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.ScheduleRowTextStart
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.TileWidth
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.color
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.dashedBorder
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

/** Payments of the selected [date], planned ones first; nothing under the date while the month [isLoading] */
internal fun LazyListScope.calendarDayList(
    date: LocalDate,
    today: LocalDate,
    day: CalendarDayUiModel?,
    isLoading: Boolean,
    onPlannedClick: (CalendarRow) -> Unit,
    onDoneClick: (CalendarRow) -> Unit
) {
    item(key = "day") { DayTitle(date, today, day) }
    if (day != null) {
        section("planned", Res.string.calendar_planned, day.planned, today, isPlanned = true, onPlannedClick)
        section("done", Res.string.calendar_done, day.done, today, isPlanned = false, onDoneClick)
    } else if (!isLoading)
        item(key = "empty") {
            Text(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                text = stringResource(Res.string.calendar_no_payments),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
}

private fun LazyListScope.section(
    key: String,
    title: StringResource,
    rows: List<CalendarRow>,
    today: LocalDate,
    isPlanned: Boolean,
    onClick: (CalendarRow) -> Unit
) {
    if (rows.isEmpty()) return
    item(key = key) {
        Text(
            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp).semantics { heading() },
            text = stringResource(title),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    // A postponed payment and a repeat of the same schedule can be on the same day
    itemsIndexed(rows, key = { index, row -> "$key ${row.row.model.id} $index" }) { index, row ->
        Column(Modifier.cardPart(isFirst = index == 0, isLast = index == rows.lastIndex)) {
            if (index > 0)
                HorizontalDivider(
                    modifier = Modifier.padding(start = ScheduleRowTextStart, end = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            PaymentRow(
                row = row.row,
                today = today,
                isOverdue = row.isOverdue,
                isRepeat = false,
                onClick = { onClick(row) }
            ) {
                DirectionTile(row, isPlanned)
            }
        }
    }
}

@Composable
private fun DayTitle(date: LocalDate, today: LocalDate, day: CalendarDayUiModel?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 16.dp, end = 4.dp)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = date.title(today),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        day?.total?.let { Text(it, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
    }
}

/** Where the money goes; outlined as the day when it is not done yet */
@Composable
private fun DirectionTile(row: CalendarRow, isPlanned: Boolean) {
    val shape = RoundedCornerShape(12.dp)
    val amount = row.row.model.amount
    Box(Modifier.width(TileWidth), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .then(
                    when {
                        row.isOverdue ->
                            Modifier.background(customColors.dashboardAmountNegativeColor.copy(alpha = .12f), shape)

                        isPlanned -> Modifier.dashedBorder(MaterialTheme.colorScheme.outline, 12.dp)
                        else -> Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, shape)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                modifier = Modifier.size(20.dp),
                painter = painterResource(
                    when (amount) {
                        is Amount.TransferAmount -> Res.drawable.baseline_swap_horiz_24
                        is Amount.IncomeAmount -> Res.drawable.baseline_arrow_upward_24
                        else -> Res.drawable.baseline_arrow_downward_24
                    }
                ),
                contentDescription = null,
                tint = amount.color
            )
        }
    }
}
