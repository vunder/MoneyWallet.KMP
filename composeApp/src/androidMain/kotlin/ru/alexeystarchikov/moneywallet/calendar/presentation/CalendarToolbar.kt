package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.kizitonwose.calendar.compose.CalendarState
import com.kizitonwose.calendar.core.atStartOfMonth
import com.kizitonwose.calendar.core.nextMonth
import com.kizitonwose.calendar.core.previousMonth
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import java.text.SimpleDateFormat
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarToolbar(calendarState: CalendarState) {
    val coroutineScope = rememberCoroutineScope()

    CenterAlignedTopAppBar(
        title = {
            val format = remember { SimpleDateFormat("LLLL yyyy", Locale.getDefault()) }
            val monthYearText = remember(calendarState.firstVisibleMonth.yearMonth) {
                calendarState.firstVisibleMonth.yearMonth.let {
                    format.format(
                        Date.from(
                            it.atStartOfMonth()
                                .atStartOfDay()
                                .atZone(ZoneOffset.systemDefault())
                                .toInstant()
                        )
                    )
                }
            }
            Text(
                text = monthYearText,
                maxLines = 1
            )
        },
        colors = topAppBarColorsDefault(),
        navigationIcon = {
            IconButton(onClick = {
                coroutineScope.launch {
                    calendarState.animateScrollToMonth(calendarState.firstVisibleMonth.yearMonth.previousMonth)
                }
            }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
            }
        },
        actions = {
            IconButton(onClick = {
                coroutineScope.launch {
                    calendarState.animateScrollToMonth(calendarState.firstVisibleMonth.yearMonth.nextMonth)
                }
            }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }
    )
}
