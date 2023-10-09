package ru.alexeystarchikov.moneywallet.calendar

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.calendar.domain.TransactionsCollection
import ru.alexeystarchikov.moneywallet.calendar.useCases.CalendarUseCases
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val useCases: CalendarUseCases,
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private var preserveDecimals: Boolean = false
    private val _currentMonthFlow = MutableStateFlow(YearMonth.now())
    private val _currentDateFlow = MutableStateFlow(LocalDate.now())

    var infos by mutableStateOf(emptyMap<LocalDate, List<Int>>())

    val listOfTransactionsCollections
        get() = _currentDateFlow
            .flatMapLatest { day ->
                val date = Date.from(
                    day.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
                )
                combine(
                    database.scheduledTransactionDao
                        .getScheduleOnDate(date)
                        .onEach { details ->
                            details.forEach { it.currency.setPreserveDecimals(preserveDecimals) }
                        },
                    database.transactionDao
                        .getTransactionsDetails(date)
                        .onEach { transactions ->
                            transactions.forEach { it.currency.setPreserveDecimals(preserveDecimals) }
                        }
                ) { a, b -> TransactionsCollection(a, b) }
            }

    fun onEvent(event: CalendarEvent) {
        Log.d("CalendarViewModel", "CalendarViewModel.onEvent $event")
        when (event) {
            is CalendarEvent.SelectDay ->
                _currentDateFlow.update { event.value }

            is CalendarEvent.MonthScroll -> {
                _currentMonthFlow.update { event.value }
                getMonthData(event.value)
            }

            is CalendarEvent.Refresh -> {
                getMonthData(_currentMonthFlow.value)
            }
        }
    }

    fun setPreserveDecimals(value: Boolean) {
        preserveDecimals = value
    }

    private fun getMonthData(month: YearMonth) {
        CoroutineScope(Dispatchers.IO).launch {
            infos = useCases.getMonthlyEventUseCase(month)
        }
    }
}
