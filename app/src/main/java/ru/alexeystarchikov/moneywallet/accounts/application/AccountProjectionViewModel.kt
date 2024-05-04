package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.accounts.domain.ProjectionModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getNextPayDate
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNothingToExecute
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class AccountProjectionViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor
) : ViewModel() {
    private val _accountIdFlow = MutableStateFlow(emptyGuid())
    private val _monthsCountFlow = MutableStateFlow(2)
    val monthsCount = _monthsCountFlow.asStateFlow()

    private val _schedules = combine(
        _accountIdFlow
            .filter { it.isNotEmpty() }
            .flatMapLatest { database.scheduledTransactionDao.getProjectionFlow(it) },
        _monthsCountFlow.debounce(500)
            .map { if (it < 12) it + 1 else (it - 10) * 12 }
            .distinctUntilChanged(),
        database.accountRepo.allWithCurrency
    ) { schedules, months, accounts ->
        schedules.forEach {
            it.currency = accounts.find { c -> c.account.id == it.account?.id }?.currency
            if (it.otherTransaction != null) {
                it.otherAccount =
                    accounts.find { c -> c.account.id == it.otherTransaction?.accountId }?.account
            }
        }

        val maxDate = Calendar.getInstance(Locale.getDefault()).apply {
            resetTime()
            set(Calendar.DATE, 1)
            add(Calendar.MONTH, months)
        }.time
        val list = mutableListOf<ScheduledTransactionDetails>()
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
        _accountIdFlow.flatMapLatest { database.currencyRepo.getForAccountFlow(it) }

    private val _accountBalance = _accountIdFlow.flatMapLatest {
        database.accountDao.getBalanceBeforeDate(
            it, Calendar.getInstance(Locale.getDefault()).apply { resetTime() }.time
        )
    }

    val accountName = _accountIdFlow
        .flatMapLatest { database.accountDao.getLive(it) }
        .map { it?.name ?: "" }
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    val projection =
        combine(_schedules, _accountBalance, _currency) { list, accountBalance, currency ->
            list.forEach { x -> x.currency?.setPreserveDecimals(preferenceAccessor.preserveDecimals) }
            val data = list.map {
                ProjectionModel.ProjectionData(
                    it.transaction.date,
                    it.transaction.amount,
                    it.currency ?: currency,
                    it.account!!.name,
                    it.project?.fullName,
                    it.category?.fullName,
                    it.receiver?.name,
                    it.otherAccount?.name,
                    it.transaction.memo
                )
            }
            val groups = data.groupBy {
                Calendar.getInstance().apply {
                    time = it.date
                    resetTime()
                    set(Calendar.DATE, 1)
                }.time
            }
            var balance = accountBalance

            val dateFormat = SimpleDateFormat(
                transactionPreferenceAccessor.dateFormat,
                Locale.getDefault()
            )
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            val dateProvider: ((Date) -> String) = { dateFormat.format(it) }
            val timeProvider: ((Date) -> String) =
                if (transactionPreferenceAccessor.showTime) { date ->
                    timeFormat.format(date)
                } else { _ -> "" }
            val currentYear = YearMonth.now().year
            val yearProvider: ((LocalDate) -> Int?) = {
                val yearValue = it.year
                if (yearValue != currentYear)
                    yearValue
                else
                    null
            }
            val dayMonthProvider: ((Date) -> LocalDate) = {
                val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                    time = it
                }

                LocalDate.of(calendar[Calendar.YEAR], calendar[Calendar.MONTH] + 1, calendar[Calendar.DAY_OF_MONTH])
            }
            val dateFormatter = SimpleDateFormat("LLLL yyyy", Locale.getDefault())
            val fields = transactionPreferenceAccessor.transactionTemplateFields
            val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
            val hasProjectField = fields.contains(TransactionTemplateFields.Project)
            val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
//            val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

            val projection = groups.map {
                val amount = it.value.sumOf { x -> x.amount }
                balance += amount

                ProjectionModel.ProjectionHeader(
                    dateFormatter.format(it.key),
                    currency.amountToText(amount),
                    currency.amountToText(balance)
                ) to it.value
                    .map {item ->
                        val dayMonth = dayMonthProvider(item.date)
                        TransactionUiModel.DataUiModel(
                            id = UUID.randomUUID(),
                            date = TransactionDate(
                                year = yearProvider(dayMonth),
                                dayMonth = dayMonth,
                                dateText = dateProvider(item.date),
                                timeText = timeProvider(item.date),
                                value = item.date
                            ),
                            amount = Amount.ExpenseAmount(item.currency.amountToText(item.amount), item.amount),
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
//                            tags = if (hasTags) details.tags?.split('|') else null
                        )
                    }
                    .toImmutableList()
            }
            projection.toImmutableList()
        }
            .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    fun setAccountId(value: UUID) = _accountIdFlow.update { value }

    fun setFactor(value: Float) = _monthsCountFlow.update {
        val length = value.toInt()
        val count = if (length < 12) length + 1 else (length - 10) * 12
        count
    }
}
