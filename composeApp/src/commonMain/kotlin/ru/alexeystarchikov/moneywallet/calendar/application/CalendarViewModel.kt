package ru.alexeystarchikov.moneywallet.calendar.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import kotlinx.datetime.atTime
import kotlinx.datetime.format
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.yearMonth
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.calendar.CalendarEvent
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarAccount
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarDay
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarDayUiModel
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarFilter
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarMonth
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarPayment
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarPaymentStatus
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarRow
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarSummary
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarUiState
import ru.alexeystarchikov.moneywallet.calendar.domain.toShortText
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.getTransactionsDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdueCalculator
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextDaysRow
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextSevenDays
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

/** Calendar page (#214); the day of [selectedDate] is selected, its list is shown, and payments are added on it */
@OptIn(ExperimentalCoroutinesApi::class, FormatStringsInDatetimeFormats::class)
class CalendarViewModel(
    initialFilter: CalendarFilter,
    private val database: IMoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor,
    private val overdueCalculator: ScheduleOverdueCalculator,
    private val timeService: TimeService,
    private val platform: Platform
) : ViewModel() {
    private val _today = MutableStateFlow(timeService.getLocalDate())
    private val _selectedDate = MutableStateFlow(_today.value)
    private val _filter = MutableStateFlow(initialFilter)

    val today = _today.asStateFlow()
    val selectedDate = _selectedDate.asStateFlow()
    val filter = _filter.asStateFlow()

    /** Null until it is loaded */
    val accounts = database.accountRepo.all
        .map { list -> list.map { CalendarAccount(it.id, it.name) }.toImmutableList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private class Schedules(val details: Map<Uuid, ScheduleDetails>, val items: List<CalendarMonth.Schedule>)

    /** The latest rates, as on the schedule tab */
    private val schedules = combine(
        database.scheduledTransactionDao.getProjectionFlow(),
        database.currencyRateDao.latestRates()
    ) { all, rates ->
        // The other side of a scheduled transfer has no type
        val accounts = all.associate { it.transaction.id to it.transaction.accountId }
        val details = all.filter { it.transaction.type != ScheduleType.None }
        Schedules(
            details = details.associateBy { it.transaction.id },
            items = details.map {
                val schedule = it.transaction
                CalendarMonth.Schedule(
                    entry = NextSevenDays.Entry(
                        schedule,
                        database.historyScheduledTransactionDao.getLastHistory(schedule.id).first()?.nextPayDate
                    ),
                    amount = schedule.amount.toMain(it.currency, rates),
                    accounts = setOfNotNull(schedule.accountId, accounts[schedule.otherTransactionId])
                )
            }
        )
    }

    private class Transactions(val details: Map<Uuid, TransactionDetails>, val items: List<CalendarMonth.Done>)

    /** The actual rates, as on the dashboard */
    private fun transactions(month: YearMonth): Flow<Transactions> = combine(
        database.transactionDao.getTransactionsDetails(month.firstDay.atTime(0, 0), month.lastDay.atTime(0, 0)),
        database.currencyRateDao.actualRates()
    ) { details, rates ->
        Transactions(
            details = details.associateBy { it.transaction.id },
            items = details.map {
                CalendarMonth.Done(it.transaction, it.transaction.amount.toMain(it.currency, rates))
            }
        )
    }

    private val format = combine(
        database.currencyRepo.mainCurrency,
        preferenceAccessor.preserveDecimalsFlow,
        preferenceAccessor.transactionTemplateFieldsFlow,
        preferenceAccessor.dateFormatFlow,
        preferenceAccessor.showTimeFlow
    ) { mainCurrency, preserveDecimals, fields, dateFormat, showTime ->
        RowFormat(mainCurrency, preserveDecimals, fields, dateFormat, showTime)
    }

    val source: Flow<CalendarUiState> = _selectedDate
        .map { it.yearMonth }
        .distinctUntilChanged()
        .flatMapLatest { month ->
            combine(schedules, transactions(month), format, _today, _filter) { schedules, transactions, format, today, filter ->
                val calendar = CalendarMonth.of(month, today, schedules.items, transactions.items, filter)
                CalendarUiState(
                    month = month,
                    today = today,
                    summary = format.summary(calendar),
                    days = calendar.days.mapValues { (_, day) ->
                        format.day(day) { payment ->
                            when (payment.status) {
                                CalendarPaymentStatus.Done -> format.done(transactions.details.getValue(payment.id))
                                else -> format.planned(schedules.details.getValue(payment.id), payment, today)
                            }
                        }
                    }
                )
            }
        }
        .flowOn(Dispatchers.Default)

    /** Null until it is loaded; the previous month while the one of [selectedDate] is loading */
    val state = source.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun onEvent(event: CalendarEvent) {
        when (event) {
            is CalendarEvent.SelectDay -> _selectedDate.value = event.value
            is CalendarEvent.SelectMonth ->
                if (event.value != _selectedDate.value.yearMonth)
                    _selectedDate.value = _today.value.takeIf { it.yearMonth == event.value } ?: event.value.firstDay

            CalendarEvent.SelectToday -> _selectedDate.value = _today.value
            is CalendarEvent.ApplyFilter -> _filter.value = event.value
            CalendarEvent.Refresh -> _today.value = timeService.getLocalDate()
        }
    }

    private fun BigDecimal.toMain(currency: Currency, rates: List<CurrencyRate>): BigDecimal =
        multiply(BigDecimal.fromDouble(rates.find { it.parentCurrencyId == currency.id }?.rate ?: 1.0))

    private inner class RowFormat(
        private val mainCurrency: Currency,
        private val preserveDecimals: Boolean,
        private val fields: TransactionTemplateFields,
        dateFormat: String,
        private val showTime: Boolean
    ) {
        private val dateFormat = LocalDateTime.Format { byUnicodePattern(dateFormat) }
        private val timeFormat = LocalDateTime.Format { byUnicodePattern(preferenceAccessor.timeFormat) }
        private val currentYear = timeService.getLocalDate().year
        private val hasReceiver = TransactionTemplateFields.Receiver in fields
        private val hasProject = TransactionTemplateFields.Project in fields
        private val hasMemo = TransactionTemplateFields.Memo in fields
        private val hasTags = TransactionTemplateFields.Tags in fields

        private fun BigDecimal.text() = formatWith(platform, mainCurrency, preserveDecimals)
        private fun BigDecimal.signedText() = if (this > BigDecimal.ZERO) "+" + text() else text()
        private fun year(date: LocalDateTime) = date.year.takeIf { it != currentYear }

        fun summary(month: CalendarMonth) = CalendarSummary(
            income = month.income.text(),
            expenses = month.expenses.text(),
            net = month.net.signedText(),
            plannedIncome = month.plannedIncome.takeIf { !it.isZero() }?.text(),
            plannedExpenses = month.plannedExpenses.takeIf { !it.isZero() }?.text()
        )

        suspend fun day(day: CalendarDay, model: suspend (CalendarPayment) -> ScheduleUiModel): CalendarDayUiModel {
            val (done, planned) = day.payments
                .map { payment ->
                    payment to CalendarRow(
                        row = NextDaysRow(model(payment), payment.isNearest),
                        isOverdue = payment.status == CalendarPaymentStatus.Overdue
                    )
                }
                .partition { (payment, _) -> payment.status == CalendarPaymentStatus.Done }
            return CalendarDayUiModel(
                total = if (day.hasOnlyTransfers) null else day.net.signedText(),
                shortTotal = if (day.hasOnlyTransfers) null else day.net.toShortText(platform),
                sign = day.net.signum(),
                planned = planned.map { (_, row) -> row }.toImmutableList(),
                done = done.map { (_, row) -> row }.toImmutableList()
            )
        }

        suspend fun planned(details: ScheduleDetails, payment: CalendarPayment, today: LocalDate) = ScheduleUiModel.from(
            // The date, the overdue type and the memo are of this occurrence
            details.copy(transaction = details.transaction.copy(nextPayDate = payment.date)),
            details.transaction.amount.formatWith(platform, details.currency, preserveDecimals),
            ::year,
            { it.format(dateFormat) },
            { overdueCalculator(today, it) },
            memoProcessor,
            hasReceiver = hasReceiver,
            hasProject = hasProject,
            hasMemo = hasMemo,
            hasTags = hasTags
        )

        fun done(details: TransactionDetails): ScheduleUiModel {
            val model = TransactionUiModel.DataUiModel.from(
                details,
                details.transaction.amount.formatWith(platform, details.currency, preserveDecimals),
                ::year,
                { it.format(dateFormat) },
                { if (showTime) it.format(timeFormat) else "" },
                hasReceiver = hasReceiver,
                hasProject = hasProject,
                hasMemo = hasMemo,
                hasTags = hasTags
            )
            return ScheduleUiModel(
                id = model.id,
                date = model.date,
                amount = model.amount,
                isConfirmed = model.isConfirmed,
                number = model.number,
                memo = model.memo,
                contact = model.contact,
                hasSplits = model.hasSplits,
                accountName = model.accountName,
                accountType = model.accountType,
                receiverName = model.receiverName,
                categoryName = model.categoryName,
                projectName = model.projectName,
                otherAccountName = model.otherAccountName,
                otherAccountType = model.otherAccountType,
                tags = model.tags.orEmpty()
            )
        }
    }
}
