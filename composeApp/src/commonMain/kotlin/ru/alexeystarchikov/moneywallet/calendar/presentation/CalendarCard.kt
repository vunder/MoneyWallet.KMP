package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kizitonwose.calendar.compose.CalendarState
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.minusMonths
import com.kizitonwose.calendar.core.plusMonths
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_keyboard_arrow_down_24
import moneywallet.composeapp.generated.resources.baseline_keyboard_arrow_left_24
import moneywallet.composeapp.generated.resources.baseline_keyboard_arrow_right_24
import moneywallet.composeapp.generated.resources.calendar_choose_month
import moneywallet.composeapp.generated.resources.calendar_next_month
import moneywallet.composeapp.generated.resources.calendar_planned
import moneywallet.composeapp.generated.resources.calendar_previous_month
import moneywallet.composeapp.generated.resources.dashboard_overdue
import moneywallet.composeapp.generated.resources.schedule_transfer
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarDayUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.cardPart

/** The month of [selectedDate]: its name, arrows, days and the legend */
@Composable
internal fun CalendarCard(
    calendarState: CalendarState,
    days: Map<LocalDate, CalendarDayUiModel>,
    selectedDate: LocalDate,
    today: LocalDate,
    areNamesShown: Boolean,
    onSelectDay: (LocalDate) -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
    onChooseMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val month = selectedDate.yearMonth
    Column(modifier.cardPart(isFirst = true, isLast = true).padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                MonthTitle(month, onChooseMonth)
            }
            IconButton(
                enabled = month > calendarState.startMonth,
                onClick = { onSelectMonth(month.minusMonths(1)) }
            ) {
                Icon(
                    painterResource(Res.drawable.baseline_keyboard_arrow_left_24),
                    contentDescription = stringResource(Res.string.calendar_previous_month)
                )
            }
            IconButton(
                enabled = month < calendarState.endMonth,
                onClick = { onSelectMonth(month.plusMonths(1)) }
            ) {
                Icon(
                    painterResource(Res.drawable.baseline_keyboard_arrow_right_24),
                    contentDescription = stringResource(Res.string.calendar_next_month)
                )
            }
        }
        DaysOfWeekTitle(
            // Above the day numbers, which are at the start when there are names
            modifier = Modifier.fillMaxWidth().padding(start = if (areNamesShown) 7.dp else 0.dp, top = 4.dp, bottom = 4.dp),
            firstDayOfWeek = calendarState.firstDayOfWeek,
            textAlign = if (areNamesShown) TextAlign.Start else TextAlign.Center
        )
        HorizontalCalendar(
            modifier = Modifier.fillMaxWidth(),
            state = calendarState,
            dayContent = { day ->
                if (day.position == DayPosition.MonthDate)
                    CalendarDayCell(
                        date = day.date,
                        today = today,
                        day = days[day.date],
                        isSelected = day.date == selectedDate,
                        areNamesShown = areNamesShown,
                        onClick = { onSelectDay(day.date) }
                    )
                else CalendarOtherMonthDayCell(day.date, areNamesShown)
            }
        )
        Legend()
    }
}

@Composable
private fun MonthTitle(month: YearMonth, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                onClickLabel = stringResource(Res.string.calendar_choose_month),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { heading() }
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(month.title(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Icon(painterResource(Res.drawable.baseline_keyboard_arrow_down_24), contentDescription = null)
    }
}

@Composable
private fun Legend() {
    FlowRow(
        modifier = Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        LegendItem(stringResource(Res.string.calendar_planned)) {
            Box(Modifier.size(18.dp, 14.dp).paymentMark(true, isOverdue = false, MaterialTheme.colorScheme.onSurfaceVariant))
        }
        LegendItem(stringResource(Res.string.dashboard_overdue)) {
            Box(Modifier.size(18.dp, 14.dp).paymentMark(true, isOverdue = true, MaterialTheme.colorScheme.onSurfaceVariant))
        }
        LegendItem(stringResource(Res.string.schedule_transfer)) { TransferIcon() }
    }
}

@Composable
private fun LegendItem(text: String, mark: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        mark()
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
