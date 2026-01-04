package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import com.kizitonwose.calendar.compose.CalendarState
import com.kizitonwose.calendar.core.minusMonths
import com.kizitonwose.calendar.core.plusMonths
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_back_24
import moneywallet.composeapp.generated.resources.baseline_keyboard_arrow_left_24
import moneywallet.composeapp.generated.resources.baseline_keyboard_arrow_right_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarToolbar(
    calendarState: CalendarState,
    onGoBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    CenterAlignedTopAppBar(
        title = {
            val format = remember {
                LocalDate.Format {
                    monthName(MonthNames(currentPlatform.getMonthNames()))
                    char(' ')
                    year()
                }
            }
            val monthYearText = remember(calendarState.firstVisibleMonth.yearMonth) {
                calendarState.firstVisibleMonth.yearMonth.let {
                    format.format(it.firstDay)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    coroutineScope.launch {
                        calendarState.animateScrollToMonth(
                            calendarState.firstVisibleMonth.yearMonth.minusMonths(
                                1
                            )
                        )
                    }
                }) {
                    Icon(
                        painterResource(Res.drawable.baseline_keyboard_arrow_left_24),
                        contentDescription = null
                    )
                }

                Text(
                    text = monthYearText,
                    maxLines = 1
                )

                IconButton(onClick = {
                    coroutineScope.launch {
                        calendarState.animateScrollToMonth(
                            calendarState.firstVisibleMonth.yearMonth.plusMonths(
                                1
                            )
                        )
                    }
                }) {
                    Icon(
                        painterResource(Res.drawable.baseline_keyboard_arrow_right_24),
                        contentDescription = null
                    )
                }
            }
        },
        colors = topAppBarColorsDefault(),
        navigationIcon = {
            IconButton(onClick = onGoBack) {
                Icon(
                    painterResource(Res.drawable.baseline_arrow_back_24),
                    contentDescription = null
                )
            }
        }
    )
}
