package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.daysOfWeek
import com.kizitonwose.calendar.core.minusMonths
import com.kizitonwose.calendar.core.now
import com.kizitonwose.calendar.core.plusMonths
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import kotlinx.datetime.atTime
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_chevron_left_24
import moneywallet.composeapp.generated.resources.baseline_chevron_right_24
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.schedule_postpone_1day
import moneywallet.composeapp.generated.resources.schedule_postpone_3days
import moneywallet.composeapp.generated.resources.schedule_postpone_custom
import moneywallet.composeapp.generated.resources.schedule_postpone_title
import moneywallet.composeapp.generated.resources.schedule_postpone_week
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList

@Composable
fun SchedulePostponeDialog(
    date: LocalDateTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalDateTime) -> Unit
) {
    var option by remember { mutableIntStateOf(0) }
    val sourceDate = remember { date }
    var calendarDate by remember { mutableStateOf(LocalDate.now()) }

    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.schedule_postpone_title)) },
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
                        text = stringResource(Res.string.schedule_postpone_1day),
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
                        text = stringResource(Res.string.schedule_postpone_3days),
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
                        text = stringResource(Res.string.schedule_postpone_week),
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
                        text = stringResource(Res.string.schedule_postpone_custom),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

//                Spacer(Modifier.size(8.dp))

                if (option == 3) {
//                    val calendarState = rememberCalendarState()
                    val currentMonth = remember { mutableStateOf(calendarDate.yearMonth) }

                    val startMonth = remember { YearMonth(2000, 1) } // Adjust as needed
                    val endMonth =
                        remember { calendarDate.yearMonth.plusMonths(100) } // Adjust as needed

                    val calendarState = rememberCalendarState(
                        startMonth = startMonth,
                        endMonth = endMonth,
                        firstVisibleMonth = calendarDate.yearMonth
                    )
                    LaunchedEffect(calendarState.firstVisibleMonth.yearMonth) {
                        currentMonth.value = calendarState.firstVisibleMonth.yearMonth
                    }

                    val coroutineScope = rememberCoroutineScope()
                    val daysOfWeekValue = remember { daysOfWeek().toImmutableList() }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        MonthChangeHeader(
                            month = currentMonth,
                            onPrevMonth = {
                                coroutineScope.launch {
                                    calendarState.animateScrollToMonth(
                                        calendarState.firstVisibleMonth.yearMonth.minusMonths(
                                            1
                                        )
                                    )
                                }
                            },
                            onNextMonth = {
                                coroutineScope.launch {
                                    calendarState.animateScrollToMonth(
                                        calendarState.firstVisibleMonth.yearMonth.plusMonths(
                                            1
                                        )
                                    )
                                }
                            }
                        )

                        HorizontalCalendar(
                            state = calendarState,
                            dayContent = {
                                Day(
                                    day = it,
                                    isSelected = it.date == calendarDate,
                                    onClick = { calendarDate = it.date }
                                )
                            },
                            monthHeader = { DaysOfWeekHeader(daysOfWeekValue) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val calendar = when (option) {
                    0 -> sourceDate.date.plus(1, DateTimeUnit.DAY)
                    1 -> sourceDate.date.plus(3, DateTimeUnit.DAY)
                    2 -> sourceDate.date.plus(7, DateTimeUnit.DAY)
                    else -> calendarDate
                }
                onConfirm(calendar.atTime(sourceDate.time))
            }) {
                Text(stringResource(Res.string.dialog_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_cancel))
            }
        }
    )
}

@Composable
fun MonthChangeHeader(
    month: State<YearMonth>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val format = remember {
        LocalDate.Format {
            monthName(MonthNames(currentPlatform.getMonthNames()))
            char(' ')
            year()
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onPrevMonth) {
            Icon(
                painterResource(Res.drawable.baseline_chevron_left_24),
                null
            )
        }
        Text(format.format(month.value.firstDay))
        IconButton(onNextMonth) {
            Icon(
                painterResource(Res.drawable.baseline_chevron_right_24),
                null
            )
        }
    }
}

@Composable
fun DaysOfWeekHeader(daysOfWeek: ImmutableList<DayOfWeek>) {
    Row(modifier = Modifier.fillMaxWidth()) {
        for (dayOfWeek in daysOfWeek) {
            Text(
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                text = currentPlatform.getShortWeekNames()[dayOfWeek.ordinal],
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
            text = day.date.day.toString(),
            color = if (day.position == DayPosition.MonthDate)
                MaterialTheme.colorScheme.onSurface
            else
                MaterialTheme.colorScheme.onSurface.copy(alpha = .3f)
        )
    }
}

@Preview
@Composable
private fun PreviewSchedulePostponeDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        SchedulePostponeDialog(
            date = currentLocalDateTime(),
            onDismiss = {},
            onConfirm = {}
        )
    }
}
