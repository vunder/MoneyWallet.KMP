package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.kizitonwose.calendar.compose.CalendarState
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.atStartOfMonth
import com.kizitonwose.calendar.core.now
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.persistentListOf

@Composable
fun CalendarContent(
    modifier: Modifier = Modifier,
    calendarState: CalendarState,
    infos: State<Map<LocalDate, ImmutableList<Int>>>,
    onMonthChange: (LocalDate) -> Unit,
    onSelectedDateChange: (LocalDate) -> Unit
) {
    LaunchedEffect(calendarState.firstVisibleMonth.yearMonth) {
        Log.d(
            "calendar",
            "LaunchedEffect - calendarState.firstVisibleMonth.yearMonth (${calendarState.firstVisibleMonth.yearMonth})"
        )
        onMonthChange(calendarState.firstVisibleMonth.yearMonth.atStartOfMonth())
    }

    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }

    val textColorActive = MaterialTheme.colorScheme.onSurface
    val textColorInactive = MaterialTheme.colorScheme.inverseOnSurface
    val selectionColor = MaterialTheme.colorScheme.primary.copy(alpha = 20 / 255f)
    val todayColor = MaterialTheme.colorScheme.onSurface

    val infosValue = infos.value

    HorizontalCalendar(
        modifier = modifier,
        state = calendarState,
        dayContent = { day ->
            Day(
                day,
                isSelected = selectedDate == day.date,
                selectedBackgroundColor = selectionColor,
                isToday = today == day.date,
                todayColor = todayColor,
                dayTextColor = if (day.position == DayPosition.MonthDate) textColorActive else textColorInactive,
                { infosValue[day.date] ?: persistentListOf() }
            ) { clickedDay ->
                if (selectedDate != clickedDay.date) {
                    selectedDate = clickedDay.date
                    onSelectedDateChange(clickedDay.date)
                }
            }
        }
    )
}