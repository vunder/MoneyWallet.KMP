package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.daysOfWeek
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SchedulePostponeDialog(date: Date, onDismiss: () -> Unit, onConfirm: (Date) -> Unit) {
    var option by remember { mutableIntStateOf(0) }
    val sourceDate = remember { date }
    var calendarDate by remember { mutableStateOf(LocalDate.now()) }

    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.schedule_postpone_title)) },
        text = {
            val click0 = remember {
                Modifier.combinedClickable(
                    role = Role.RadioButton,
                    onClick = { option = 0 }
                )
            }
            val click1 = remember {
                Modifier.combinedClickable(
                    role = Role.RadioButton,
                    onClick = { option = 1 }
                )
            }
            val click2 = remember {
                Modifier.combinedClickable(
                    role = Role.RadioButton,
                    onClick = { option = 2 }
                )
            }
            val click3 = remember {
                Modifier.combinedClickable(
                    role = Role.RadioButton,
                    onClick = { option = 3 }
                )
            }
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(click0)
                        .padding(8.dp)
                ) {
                    RadioButton(selected = option == 0, onClick = null)
                    Spacer(Modifier.size(16.dp))
                    Text(
                        text = stringResource(id = R.string.schedule_postpone_1day),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(click1)
                        .padding(8.dp)
                ) {
                    RadioButton(selected = option == 1, onClick = null)
                    Spacer(Modifier.size(16.dp))
                    Text(
                        text = stringResource(id = R.string.schedule_postpone_3days),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(click2)
                        .padding(8.dp)
                ) {
                    RadioButton(selected = option == 2, onClick = null)
                    Spacer(Modifier.size(16.dp))
                    Text(
                        text = stringResource(id = R.string.schedule_postpone_week),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(click3)
                        .padding(8.dp)
                ) {
                    RadioButton(selected = option == 3, onClick = null)
                    Spacer(Modifier.size(16.dp))
                    Text(
                        text = stringResource(id = R.string.schedule_postpone_custom),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                Spacer(Modifier.size(8.dp))

                if (option == 3) {
                    HorizontalCalendar(
                        state = rememberCalendarState(),
                        dayContent = {
                            Day(
                                day = it,
                                isSelected = it.date == calendarDate,
                                onClick = { calendarDate = it.date }
                            )
                        },
                        monthHeader = { DaysOfWeekTitle(daysOfWeek = daysOfWeek()) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val calendar = Calendar.getInstance(Locale.getDefault()).apply { time = sourceDate }
                when (option) {
                    0 -> calendar.add(Calendar.DATE, 1)
                    1 -> calendar.add(Calendar.DATE, 3)
                    2 -> calendar.add(Calendar.DATE, 7)
                    else -> {
                        calendar[Calendar.YEAR] = calendarDate.year
                        calendar[Calendar.MONTH] = calendarDate.monthValue - 1
                        calendar[Calendar.DATE] = calendarDate.dayOfMonth
                    }
                }
                onConfirm(calendar.time)
            }) {
                Text(stringResource(id = R.string.dialog_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.dialog_cancel))
            }
        }
    )
}

@Composable
fun DaysOfWeekTitle(daysOfWeek: List<DayOfWeek>) {
    Row(modifier = Modifier.fillMaxWidth()) {
        for (dayOfWeek in daysOfWeek) {
            Text(
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                text = dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
            )
        }
    }
}

@Composable
fun Day(day: CalendarDay, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day.date.dayOfMonth.toString(),
            color = if (day.position == DayPosition.MonthDate)
                MaterialTheme.colorScheme.onSurface
            else
                MaterialTheme.colorScheme.onSurface.copy(alpha = .3f)
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewSchedulePostponeDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        SchedulePostponeDialog(
            date = Date(),
            onDismiss = {},
            onConfirm = {}
        )
    }
}
