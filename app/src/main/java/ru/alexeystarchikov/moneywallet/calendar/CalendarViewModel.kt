package ru.alexeystarchikov.moneywallet.calendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.calendar.useCases.CalendarUseCases
import java.time.LocalDate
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
        when (event) {
            is CalendarEvent.SelectDay -> state = state.copy(currentDate = event.value)
            is CalendarEvent.MonthScroll -> {
                preserveDecimals = event.preserveDecimals
                viewModelScope.launch {
                    infos = useCases.getMonthlyEventUseCase(event.value)
                    val transactionsDate = Date.from(
                        state.currentDate.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
                    )
                    state = state.copy(
                        scheduledTransactions = useCases.getScheduledTransactionsUseCase(
                            transactionsDate,
                            event.preserveDecimals
                        ),
                        transactions = useCases.getTransactionsUseCase(
                            transactionsDate,
                            event.preserveDecimals
                        ),
                        currentMonth = event.value
                    )
                }
            }

            is CalendarEvent.Refresh -> onEvent(
                CalendarEvent.MonthScroll(
                    state.currentMonth,
                    preserveDecimals
                )
            )
        }
    }
}
