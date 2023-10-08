package ru.alexeystarchikov.moneywallet.calendar

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.calendar.domain.ScheduledTransactionsCollection
import ru.alexeystarchikov.moneywallet.calendar.domain.TransactionsCollection
import ru.alexeystarchikov.moneywallet.calendar.useCases.CalendarUseCases
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val useCases: CalendarUseCases
) : ViewModel() {
    private var preserveDecimals: Boolean = false

    var state by mutableStateOf(CalendarUiState())
    var infos by mutableStateOf(emptyMap<LocalDate, List<Int>>())

    fun onEvent(event: CalendarEvent) {
        Log.d("CalendarViewModel", "CalendarViewModel.onEvent $event")
        when (event) {
            is CalendarEvent.SelectDay -> {
                if (state.hasCurrentDate && state.currentDate == event.value) {
                    Log.d(
                        "CalendarViewModel",
                        "CalendarViewModel.onEvent SelectDay - nothing to select"
                    )
                    return
                }
                selectDay(event.value, preserveDecimals)
            }

            is CalendarEvent.MonthScroll -> {
                if (state.currentMonth == event.value) {
                    Log.d(
                        "CalendarViewModel",
                        "CalendarViewModel.onEvent MonthScroll - nothing to scroll"
                    )
                    return
                }
                getMonthData(event.value)
            }

            is CalendarEvent.Refresh -> {
                getMonthData(state.currentMonth ?: YearMonth.now())
                selectDay(state.currentDate, preserveDecimals)
            }
        }
    }

    fun setPreserveDecimals(value: Boolean) {
        preserveDecimals = value
    }

    private fun getMonthData(month: YearMonth) {
        state = state.copy(currentMonth = month)
        CoroutineScope(Dispatchers.IO).launch {
            infos = useCases.getMonthlyEventUseCase(month)
        }
    }

    private fun selectDay(day: LocalDate, preserveDecimals: Boolean) {
        CoroutineScope(Dispatchers.IO).launch {
            val transactionsDate = Date.from(
                day.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
            )
            state = state.copy(
                hasCurrentDate = true,
                currentDate = day,
                scheduledTransactions = ScheduledTransactionsCollection(
                    useCases.getScheduledTransactionsUseCase(
                        transactionsDate,
                        preserveDecimals
                    )
                ),
                transactions = TransactionsCollection(
                    useCases.getTransactionsUseCase(
                        transactionsDate,
                        preserveDecimals
                    )
                )
            )
        }
    }
}
