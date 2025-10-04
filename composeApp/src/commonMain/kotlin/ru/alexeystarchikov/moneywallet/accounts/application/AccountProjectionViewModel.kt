package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.format.char
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.domain.ProjectionModel
import ru.alexeystarchikov.moneywallet.accounts.domain.ProjectionUiModel
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getNextPayDate
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNothingToExecute
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.sumBigDecimal
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class, FormatStringsInDatetimeFormats::class)
class AccountProjectionViewModel(
    private val database: IMoneyWalletDatabase,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor,
    private val platform: Platform
) : ViewModel() {
    private val _accountIdFlow = MutableStateFlow(emptyGuid())
    private val _monthsCountFlow = MutableStateFlow(2)
    val monthsCount = _monthsCountFlow.asStateFlow()

    private val _schedules = combine(
        _accountIdFlow
            .filter { it.isNotEmpty() }
            .flatMapLatest { database.scheduledTransactionDao.getProjectionFlow(it) },
        _monthsCountFlow.debounce(500)
//            .map { if (it < 12) it + 1 else (it - 10) * 12 }
            .distinctUntilChanged()
    ) { schedules, months ->
        val today = currentLocalDateTime().date
        val maxDate = LocalDate(today.year, today.month, 1)
            .plus(months, DateTimeUnit.MONTH)
            .atTime(0, 0, 0)
        val list = mutableListOf<ScheduleDetails>()
        for (schedule in schedules) {
            val item = schedule.copy(transaction = schedule.transaction.copy())
            if (item.transaction.type == ScheduleType.None || item.transaction.type == ScheduleType.Once) {
                list.add(item.copy(transaction = item.transaction.copy(date = item.transaction.nextPayDate)))
                continue
            }
            var first = true
            while (item.transaction.nextPayDate < maxDate && !item.transaction.isNothingToExecute()) {
                list.add(item.copy(transaction = item.transaction.copy(date = item.transaction.nextPayDate)))
                item.transaction.apply {
                    ++payedCount
                    nextPayDate = if (first) {
                        val history =
                            database.historyScheduledTransactionDao.getLastHistory(schedule.transaction.id)
                                .first()
                        history?.let { this.getNextPayDate(it.nextPayDate) }
                            ?: this.getNextPayDate()
                    } else
                        this.getNextPayDate()
                }
                first = false
            }
        }
        list.sortedBy { it.transaction.date }
    }

    private val _currency =
        _accountIdFlow.map { database.currencyDao.getForAccount(it) }.filterNotNull()

    private val _accountBalance = _accountIdFlow.flatMapLatest {
        database.accountDao.getBalanceBeforeDate(
            it, currentLocalDateTime().date.atTime(0, 0, 0)
        )
    }

    val accountName = _accountIdFlow
        .flatMapLatest { database.accountDao.getLive(it) }
        .map { it?.name ?: "" }
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    val projection =
        combine(
            _schedules,
            _accountBalance,
            _currency,
            transactionPreferenceAccessor.preserveDecimalsFlow
        ) { list, accountBalance, currency, preserveDecimals ->
            list.forEach { x -> x.currency.setPreserveDecimals(preserveDecimals) }
            val data = list.map {
                ProjectionModel.ProjectionData(
                    it.transaction.date,
                    it.transaction.amount,
                    it.currency,
                    it.accountName ?: "",
                    it.projectName,
                    it.categoryName,
                    it.receiverName,
                    it.otherAccountName,
                    it.transaction.memo
                )
            }
            val groups = data.groupBy {
                it.date.date.minus(it.date.date.day - 1, DateTimeUnit.DAY)
            }
            var balance = accountBalance

            val dateFormat = transactionPreferenceAccessor.dateFormatFlow.first().let { fmt ->
                LocalDateTime.Format { byUnicodePattern(fmt) }
            }
            val timeFormat =
                LocalDateTime.Format { byUnicodePattern(transactionPreferenceAccessor.timeFormat) }
            val dateProvider: ((LocalDateTime) -> String) = { it.format(dateFormat) }
            val timeProvider: ((LocalDateTime) -> String) =
                if (transactionPreferenceAccessor.showTimeFlow.first()) { date ->
                    timeFormat.format(date)
                } else { _ -> "" }
            val currentYear = currentLocalDateTime().year
            val yearProvider: ((LocalDateTime) -> Int?) = {
                val yearValue = it.year
                if (yearValue != currentYear)
                    yearValue
                else
                    null
            }
            val dateFormatter = LocalDate.Format {
                monthName(MonthNames(platform.getMonthNames()))
                char(' ')
                year()
            }
            val fields = transactionPreferenceAccessor.transactionTemplateFieldsFlow.first()
            val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
            val hasProjectField = fields.contains(TransactionTemplateFields.Project)
            val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
//            val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

            val projection = groups.map {
                var transactionBalance = balance
                val amount = it.value.sumBigDecimal { x -> x.amount }
                balance += amount

                ProjectionModel.ProjectionHeader(
                    dateFormatter.format(it.key),
                    currency.amountToText(amount),
                    currency.amountToText(balance)
                ) to it.value
                    .map { item ->
                        transactionBalance += item.amount
                        ProjectionUiModel(
                            id = Uuid.new(),
                            date = TransactionDate(
                                year = yearProvider(item.date),
                                dateText = dateProvider(item.date),
                                timeText = timeProvider(item.date),
                                value = item.date
                            ),
                            amount = if (item.amount.isPositive)
                                Amount.IncomeAmount(
                                    item.currency.amountToText(item.amount),
                                    item.amount
                                )
                            else
                                Amount.ExpenseAmount(
                                    item.currency.amountToText(item.amount),
                                    item.amount
                                ),
                            memo = if (hasMemoField) memoProcessor.processTemplates(
                                item.memo,
                                item.date
                            ) else null,
//                            hasSplits = item.hasSplits,
                            accountName = item.account,
                            receiverName = if (hasReceiverField) item.receiver else null,
                            categoryName = item.category,
                            projectName = if (hasProjectField) item.project else null,
                            otherAccountName = item.otherAccount,
//                            tags = if (hasTagsField) item..tags?.split('|') else null,
                            balanceAfter = if (transactionBalance.isPositive)
                                Amount.IncomeAmount(
                                    item.currency.amountToText(transactionBalance),
                                    transactionBalance
                                )
                            else
                                Amount.ExpenseAmount(
                                    item.currency.amountToText(transactionBalance),
                                    transactionBalance
                                )
                        )
                    }
                    .toImmutableList()
            }
            projection.toImmutableList()
        }

    fun setAccountId(value: Uuid) = _accountIdFlow.update { value }

    fun setFactor(value: Float) = _monthsCountFlow.update {
        val length = value.toInt()
        val count = if (length < 12) length + 1 else (length - 10) * 12
        count
    }
}
