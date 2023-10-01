package ru.alexeystarchikov.moneywallet.calendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kizitonwose.calendar.core.nextMonth
import com.kizitonwose.calendar.core.previousMonth
import com.kizitonwose.calendar.core.yearMonth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.calendar.useCases.GetMonthlyEventUseCase
import ru.alexeystarchikov.moneywallet.calendar.useCases.GetScheduledTransactionsUseCase
import ru.alexeystarchikov.moneywallet.calendar.useCases.GetTransactionsUseCase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    database: MoneyWalletDatabase
) : ViewModel() {
    private val getMonthlyEventUseCase = GetMonthlyEventUseCase(database)
    private val getScheduledTransactionsUseCase = GetScheduledTransactionsUseCase(database)
    private val getTransactionsUseCase = GetTransactionsUseCase(database)

    var state by mutableStateOf(CalendarUiState())
    var infos by mutableStateOf(emptyMap<LocalDate, List<Pair<Date, Int>>>())

    fun onEvent(event: CalendarEvent) {
        when (event) {
            is CalendarEvent.SelectDay -> state = state.copy(currentDate = event.value)
            is CalendarEvent.MonthScroll ->
                viewModelScope.launch {
                    infos = getMonthlyEventUseCase(event.value)
                    val transactionsDate = Date.from(
                        state.currentDate.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
                    )
                    state = state.copy(
                        scheduledTransactions = getScheduledTransactionsUseCase(transactionsDate),
                        transactions = getTransactionsUseCase(transactionsDate)
                    )
                }
        }
    }
}
