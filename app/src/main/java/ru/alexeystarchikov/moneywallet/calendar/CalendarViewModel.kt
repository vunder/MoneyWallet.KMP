package ru.alexeystarchikov.moneywallet.calendar

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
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
    var infos by mutableStateOf(emptyMap<LocalDate, List<Pair<Date, Int>>>())

    fun onEvent(event: CalendarEvent) {
        Log.d("CalendarViewModel", "CalendarViewModel.onEvent $event")
        when (event) {
            is CalendarEvent.SelectDay -> {
                preserveDecimals = event.preserveDecimals
                selectDay(event.value, event.preserveDecimals)
            }

            is CalendarEvent.MonthScroll -> {
                if (state.currentMonth == event.value)
                    return
                getMonthData(event.value)
            }

            is CalendarEvent.Refresh -> {
                getMonthData(state.currentMonth ?: YearMonth.now())
                selectDay(state.currentDate, preserveDecimals)
            }
        }
    }

    private fun getMonthData(month: YearMonth) {
        state = state.copy(currentMonth = month)
        viewModelScope.launch {
            infos = useCases.getMonthlyEventUseCase(month)
        }
    }

    private fun selectDay(day: LocalDate, preserveDecimals: Boolean) {
        viewModelScope.launch {
            val transactionsDate = Date.from(
                day.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
            )
            state = state.copy(
                currentDate = day,
                scheduledTransactions = useCases.getScheduledTransactionsUseCase(
                    transactionsDate,
                    preserveDecimals
                ),
                transactions = useCases.getTransactionsUseCase(
                    transactionsDate,
                    preserveDecimals
                )
            )
        }
    }
}
