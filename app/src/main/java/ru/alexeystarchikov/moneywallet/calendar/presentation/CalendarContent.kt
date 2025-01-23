package ru.alexeystarchikov.moneywallet.calendar.presentation

import android.util.Log
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kizitonwose.calendar.compose.CalendarState
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.core.DayPosition
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toKotlinLocalDate
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.helpers.toLocalDate
import ru.alexeystarchikov.moneywallet.persistentListOf

@Composable
fun CalendarContent(
    calendarState: CalendarState,
    infos: State<Map<java.time.LocalDate, ImmutableList<Int>>>,
    onMonthChange: (LocalDate) -> Unit,
    onSelectedDateChange: (LocalDate) -> Unit
) {
    LaunchedEffect(calendarState.firstVisibleMonth.yearMonth) {
        Log.d(
            "calendar",
            "LaunchedEffect - calendarState.firstVisibleMonth.yearMonth (${calendarState.firstVisibleMonth.yearMonth})"
        )
        onMonthChange(calendarState.firstVisibleMonth.yearMonth.toLocalDate())
    }

    val today = remember { java.time.LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }

    val textColorActive = MaterialTheme.colorScheme.onSurface
    val textColorInactive = MaterialTheme.colorScheme.inverseOnSurface
    val selectionColor = MaterialTheme.colorScheme.primary.copy(alpha = 20 / 255f)
    val todayColor = MaterialTheme.colorScheme.onSurface

    val infosValue = infos.value

    HorizontalCalendar(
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
                    onSelectedDateChange(clickedDay.date.toKotlinLocalDate())
                }
            }
        }
    )
}