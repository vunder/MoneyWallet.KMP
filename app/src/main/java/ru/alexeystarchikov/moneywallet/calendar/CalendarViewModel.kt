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
    private var currentDate = LocalDate.now()
    private var currentMonth = YearMonth.now()

    var state by mutableStateOf(CalendarUiState())
    var infos by mutableStateOf(emptyMap<LocalDate, List<Int>>())

    fun onEvent(event: CalendarEvent) {
        Log.d("CalendarViewModel", "CalendarViewModel.onEvent $event")
        when (event) {
            is CalendarEvent.SelectDay ->
                selectDay(event.value, preserveDecimals)

            is CalendarEvent.MonthScroll ->
                getMonthData(event.value)

            is CalendarEvent.Refresh -> {
                getMonthData(currentMonth)
                selectDay(currentDate, preserveDecimals)
            }
        }
    }

    fun setPreserveDecimals(value: Boolean) {
        preserveDecimals = value
    }

    private fun getMonthData(month: YearMonth) {
        currentMonth = month
        CoroutineScope(Dispatchers.IO).launch {
            infos = useCases.getMonthlyEventUseCase(month)
        }
    }

    private fun selectDay(day: LocalDate, preserveDecimals: Boolean) {
        currentDate = day
        CoroutineScope(Dispatchers.IO).launch {
            val transactionsDate = Date.from(
                day.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
            )
            state = state.copy(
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
