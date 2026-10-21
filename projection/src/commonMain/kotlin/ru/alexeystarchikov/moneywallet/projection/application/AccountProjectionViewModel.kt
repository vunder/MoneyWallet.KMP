package ru.alexeystarchikov.moneywallet.projection.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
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
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.sumBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getNextPayDate
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNothingToExecute
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.projection.domain.Period
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionBudgetContribution
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionModel
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionUiModel
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class, FormatStringsInDatetimeFormats::class)
class AccountProjectionViewModel(
    private val database: IMoneyWalletDatabase,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor,
    private val platform: Platform,
    private val timeService: TimeService
) : ViewModel() {
    private val _monthsCountFlow = MutableStateFlow(2)
    val period = _monthsCountFlow
        .map {
            if (it <= 12)
                Period.Months(it)
            else
                Period.Years(it / 12)
        }

    fun setFactor(value: Float) = _monthsCountFlow.update {
        val length = value.toInt()
        val count = if (length < 12) length + 1 else (length - 10) * 12
        count
    }

    private val _accountIdFlow = MutableStateFlow(emptyGuid())

    private val _schedules = combine(
        _accountIdFlow
            .filter { it.isNotEmpty() }
            .flatMapLatest { database.scheduledTransactionDao.getProjectionFlow(it) },
        _monthsCountFlow.debounce(500.milliseconds)
//            .map { if (it < 12) it + 1 else (it - 10) * 12 }
            .distinctUntilChanged()
    ) { schedules, months ->
        val today = timeService.getLocalDate()
        val maxDate = LocalDate(today.year, today.month, 1)
            .plus(months, DateTimeUnit.MONTH)
            .atTime(0, 0, 0)
        val list = mutableListOf<ScheduleDetails>()
        for (schedule in schedules) {
            val item = schedule.copy(transaction = schedule.transaction.copy())
            if (item.transaction.type == ScheduleType.Once && item.transaction.nextPayDate < maxDate) {
                list.add(item.copy(transaction = item.transaction.copy(date = item.transaction.nextPayDate)))
            } else {
                if (item.transaction.type == ScheduleType.None) {
                    database.scheduledTransactionDao.getOther(schedule.transaction.id)
                        ?.let { otherItem ->
                            item.transaction.id = otherItem.id
                            item.transaction.type = otherItem.type
                            item.transaction.repeatCount = otherItem.repeatCount
                            item.transaction.repeatPeriod = otherItem.repeatPeriod
                            item.transaction.nextPayDate = otherItem.nextPayDate
                            item.transaction.payedCount = otherItem.payedCount
                            item.transaction.isBusinessDaysOnly =
                                otherItem.isBusinessDaysOnly
                        }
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
        }
        list.sortedBy { it.transaction.date } to months
    }

    private val _currency =
        _accountIdFlow.mapNotNull { database.currencyDao.getForAccount(it) }

    val accountName = _accountIdFlow
        .flatMapLatest { database.accountDao.getLive(it) }
        .map { it?.name ?: "" }
            .stateIn(viewModelScope, SharingStarted.Lazily, "")

    val projection =
        combine(
            _accountIdFlow,
            _schedules,
            _accountIdFlow
                .filter { it.isNotEmpty() }
                .flatMapLatest { database.budgetDao.getProjectionBudgetsForAccount(it) },
            _currency,
            transactionPreferenceAccessor.preserveDecimalsFlow
        ) { accountId, (list, monthsCount), budgets, currency, preserveDecimals ->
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
                    it.transaction.memo,
                    it.tags.map { tag -> tag.name }
                )
            }
            val groups = data.groupBy {
                it.date.date.minus(it.date.date.day - 1, DateTimeUnit.DAY)
            }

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
            val currentYear = timeService.getLocalDate().year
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
            val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

            val currentDate = timeService.getLocalDate()
            // Months without scheduled items still get a group when budgets contribute to them
            val months = if (budgets.isEmpty())
                groups.keys
            else
                (groups.keys + ProjectionBudgetCalculator.getProjectionMonths(currentDate, monthsCount)).sorted()
            if (months.isEmpty())
                return@combine persistentListOf()

            var prevDate = groups.keys.minOrNull()?.atTime(0, 0)
                ?: currentDate.plus(1, DateTimeUnit.DAY).atTime(0, 0)
            var accountBalance = database.accountDao.getBalanceBeforeDate(accountId, prevDate)

            val projection = months.mapNotNull { month ->
                val groupDate = month.atTime(0, 0)
                val monthBudgetBreakdown = ProjectionBudgetCalculator.getMonthlyBudgetBreakdown(
                    budgets = budgets,
                    monthDate = groupDate,
                    currentDate = currentDate
                )
                val monthBudgetAmount = monthBudgetBreakdown.sumBigDecimal { x -> x.amount }
                val monthItems = groups[month].orEmpty()
                if (monthItems.isEmpty() && monthBudgetAmount.isZero())
                    return@mapNotNull null
                val budgetContributions = monthBudgetBreakdown.map { budget ->
                    ProjectionBudgetContribution(
                        name = budget.name,
                        type = budget.type,
                        amount = budget.amount.formatWith(platform, currency, preserveDecimals),
                        limitAmount = if (budget.type == BudgetType.Monthly)
                            null
                        else
                            budget.limitAmount.formatWith(platform, currency, preserveDecimals)
                    )
                }

                val groupItems = monthItems
                    .map { item ->
                        val itemAccountBalanceDifference =
                            database.accountDao.getBalanceBetweenDates(
                                accountId, prevDate, item.date
                            )
                        prevDate = item.date

                        accountBalance += itemAccountBalanceDifference + item.amount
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
                                    item.amount.formatWith(
                                        platform,
                                        item.currency,
                                        preserveDecimals
                                    ),
                                    item.amount
                                )
                            else
                                Amount.ExpenseAmount(
                                    item.amount.formatWith(platform, currency, preserveDecimals),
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
                            tags = if (hasTagsField) item.tags else null,
                            balanceAfter = if (accountBalance.isPositive)
                                Amount.IncomeAmount(
                                    accountBalance.formatWith(
                                        platform,
                                        item.currency,
                                        preserveDecimals
                                    ),
                                    accountBalance
                                )
                            else
                                Amount.ExpenseAmount(
                                    accountBalance.formatWith(
                                        platform,
                                        item.currency,
                                        preserveDecimals
                                    ),
                                    accountBalance
                                )
                        )
                    }
                    .toImmutableList()

                val groupAmount = monthItems.sumBigDecimal { x -> x.amount }
                val groupHeader = ProjectionModel.ProjectionHeader(
                    dateFormatter.format(month),
                    groupAmount
                        .add(monthBudgetAmount)
                        .formatWith(platform, currency, preserveDecimals),
                    monthBudgetAmount.formatWith(platform, currency, preserveDecimals),
                    budgetContributions,
                    accountBalance.formatWith(platform, currency, preserveDecimals)
                )

                groupHeader to groupItems
            }
            projection.toImmutableList()
        }

    fun setAccountId(value: Uuid) = _accountIdFlow.update { value }
}
