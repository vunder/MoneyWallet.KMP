package ru.alexeystarchikov.moneywallet.calendar

import android.util.Log
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.calendar.domain.TransactionsCollection
import ru.alexeystarchikov.moneywallet.calendar.useCases.CalendarUseCases
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.getDateYear
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val useCases: CalendarUseCases,
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor
) : ViewModel() {
    private val _currentMonthFlow = MutableStateFlow(YearMonth.now())
    private val _currentDateFlow = MutableStateFlow(LocalDate.now())

    val infos
        get() = _currentMonthFlow
            .flatMapLatest { useCases.getMonthlyEventUseCase(it) }

    val listOfTransactionsCollections
        get() = _currentDateFlow
            .flatMapLatest { day ->
                val date = Date.from(
                    day.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
                )
                val dateFormat = SimpleDateFormat(
                    preferenceAccessor.dateFormat,
                    Locale.getDefault()
                )
                val timeFormat = SimpleDateFormat(
                    preferenceAccessor.timeFormat,
                    Locale.getDefault()
                )
                val dateProvider: ((Date) -> String) = { dateFormat.format(it) }
                val timeProvider: ((Date) -> String) =
                    if (preferenceAccessor.showTime) { d -> timeFormat.format(d) } else { _ -> "" }
                val currentYear = DateTimeHelper.year
                val yearProvider: ((Date) -> Int?) = {
                    val yearValue = it.getDateYear()
                    if (yearValue != currentYear)
                        yearValue
                    else
                        null
                }
                val preserveDecimals = preferenceAccessor.preserveDecimals

                combine(
                    database.scheduledTransactionDao
                        .getScheduleOnDate(date)
                        .map { list ->
                            list.map {
                                it.currency.setPreserveDecimals(preserveDecimals)
                                ScheduleUiModel.from(it, yearProvider, dateProvider, memoProcessor)
                            }
                        },
                    database.transactionDao
                        .getTransactionsDetails(date)
                        .map { list ->
                            val fields = preferenceAccessor.transactionTemplateFields
                            val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
                            val hasProjectField = fields.contains(TransactionTemplateFields.Project)
                            val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
                            val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

                            list.map {
                                it.currency.setPreserveDecimals(preserveDecimals)
                                TransactionUiModel.DataUiModel.from(
                                    it,
                                    yearProvider,
                                    dateProvider,
                                    timeProvider,
                                    memoProcessor,
                                    hasReceiver = hasReceiverField,
                                    hasProject = hasProjectField,
                                    hasMemo = hasMemoField,
                                    hasTags = hasTagsField
                                )
                            }
                        }
                ) { a, b -> TransactionsCollection(a, b) }
            }

    fun onEvent(event: CalendarEvent) {
        Log.d("CalendarViewModel", "CalendarViewModel.onEvent $event")
        when (event) {
            is CalendarEvent.SelectDay ->
                _currentDateFlow.update { event.value }

            is CalendarEvent.MonthScroll ->
                _currentMonthFlow.update { event.value }
        }
    }
}
