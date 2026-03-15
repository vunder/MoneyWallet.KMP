package ru.alexeystarchikov.moneywallet.calendar.application

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.calendar.CalendarEvent
import ru.alexeystarchikov.moneywallet.calendar.domain.TransactionsCollection
import ru.alexeystarchikov.moneywallet.calendar.useCases.CalendarUseCases
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.getTransactionsDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdueCalculator
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime

@OptIn(ExperimentalCoroutinesApi::class, FormatStringsInDatetimeFormats::class)
class CalendarViewModel(
    private val useCases: CalendarUseCases,
    private val database: IMoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor,
    private val overdueCalculator: ScheduleOverdueCalculator,
    private val platform: Platform
) : ViewModel() {
    private val _currentMonthFlow = MutableStateFlow(currentLocalDateTime().date)
    private val _currentDateFlow = MutableStateFlow(currentLocalDateTime().date)

    val infos = _currentMonthFlow
        .flatMapLatest { useCases.getMonthlyEventUseCase(it) }

    val listOfTransactionsCollections = _currentDateFlow
        .flatMapLatest { day ->
            val dateFormat = preferenceAccessor.dateFormatFlow.first().let { fmt ->
                LocalDateTime.Format { byUnicodePattern(fmt) }
            }
            val timeFormat =
                LocalDateTime.Format { byUnicodePattern(preferenceAccessor.timeFormat) }
            val dateProvider: ((LocalDateTime) -> String) = { it.format(dateFormat) }
            val showTime = preferenceAccessor.showTimeFlow.first()
            val timeProvider: ((LocalDateTime) -> String) =
                if (showTime) { d ->
                    timeFormat.format(d)
                } else { _ -> "" }
            val currentYear = currentLocalDateTime().year
            val yearProvider: ((LocalDateTime) -> Int?) = {
                val yearValue = it.year
                if (yearValue != currentYear)
                    yearValue
                else
                    null
            }

            preferenceAccessor.preserveDecimalsFlow.flatMapLatest { preserveDecimals ->
                combine(
                    database.scheduledTransactionDao
                        .getScheduleOnDate(day.atTime(0, 0))
                        .map { list ->
                            val today = currentLocalDateTime().date
                            val overdueProvider: ((LocalDate) -> ScheduleOverdue) =
                                { overdueCalculator(today, it) }

                            list.map {
                                it.currency.setPreserveDecimals(preserveDecimals)
                                ScheduleUiModel.from(
                                    it,
                                    it.transaction.amount.formatWith(
                                        platform,
                                        it.currency,
                                        preserveDecimals
                                    ),
                                    yearProvider,
                                    dateProvider,
                                    overdueProvider,
                                    memoProcessor
                                )
                            }
                        },
                    database.transactionDao
                        .getTransactionsDetails(day.atTime(0, 0))
                        .map { list ->
                            val fields = preferenceAccessor.transactionTemplateFieldsFlow.first()
                            val hasReceiverField =
                                fields.contains(TransactionTemplateFields.Receiver)
                            val hasProjectField =
                                fields.contains(TransactionTemplateFields.Project)
                            val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
                            val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

                            list.map {
                                it.currency.setPreserveDecimals(preserveDecimals)
                                TransactionUiModel.DataUiModel.from(
                                    it,
                                    it.transaction.amount.formatWith(
                                        platform,
                                        it.currency,
                                        preserveDecimals
                                    ),
                                    yearProvider,
                                    dateProvider,
                                    timeProvider,
                                    hasReceiver = hasReceiverField,
                                    hasProject = hasProjectField,
                                    hasMemo = hasMemoField,
                                    hasTags = hasTagsField
                                )
                            }
                        }
                ) { a, b -> TransactionsCollection(a, b) }
            }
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

    val noAccountsFlow = database.accountRepo.all.map { it.isEmpty() }
}
