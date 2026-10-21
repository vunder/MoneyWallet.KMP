package ru.alexeystarchikov.moneywallet.projection.application

import androidx.lifecycle.ViewModel
import androidx.room3.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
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
import kotlinx.datetime.plus
import moneywallet.transactions_kit.generated.resources.Res
import moneywallet.transactions_kit.generated.resources.has_splits_text
import moneywallet.transactions_kit.generated.resources.transfer_dest
import moneywallet.transactions_kit.generated.resources.transfer_from_account_to_debt_negative
import moneywallet.transactions_kit.generated.resources.transfer_from_account_to_debt_positive
import moneywallet.transactions_kit.generated.resources.transfer_from_debt_to_account_negative
import moneywallet.transactions_kit.generated.resources.transfer_from_debt_to_account_positive
import moneywallet.transactions_kit.generated.resources.transfer_source
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.UIText
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.sumBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.fromEpochMilliseconds
import ru.alexeystarchikov.moneywallet.helpers.getNextPayDate
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.projection.domain.Period
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionBudgetContribution
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionGroup
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionSummaryModel
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionTransactionUiModel
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, FormatStringsInDatetimeFormats::class)
class ProjectionViewModel(
    private val database: IMoneyWalletDatabase,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor,
    private val platform: Platform,
    private val timeService: TimeService
) : ViewModel() {
    private val _monthsCountFlow = MutableStateFlow(6)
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

    private val _projectionData = _monthsCountFlow
        .flatMapLatest { months ->
            combine(
                database.scheduledTransactionDao.getProjectionFlow(),
                database.budgetDao.allObservable
            ) { schedules, budgets ->
                Triple(months, schedules, budgets)
            }
        }
        .map { (monthsCount, items, budgets) ->
            val maxDate = timeService.getLocalDate().let {
                LocalDate(it.year, it.month, 1)
                    .plus(monthsCount, DateTimeUnit.MONTH)
                    .atTime(0, 0)
            }
            Triple(expandProjection(items, maxDate), budgets, monthsCount)
        }

    private suspend fun expandProjection(
        scheduledTransactions: List<ScheduleDetails>,
        maxDate: LocalDateTime
    ): List<ScheduleDetails> {
        val forecast = mutableListOf<ScheduleDetails>()
        for (schedule in scheduledTransactions) {
            if (schedule.transaction.type >= ScheduleType.None && schedule.transaction.nextPayDate < maxDate) {
                if (schedule.transaction.type == ScheduleType.Once) {
                    forecast.add(schedule)
                } else {
                    if (schedule.transaction.type == ScheduleType.None) {
                        database.scheduledTransactionDao.getOther(schedule.transaction.id)
                            ?.let { otherSchedule ->
                                schedule.transaction.id = otherSchedule.id
                                schedule.transaction.type = otherSchedule.type
                                schedule.transaction.repeatCount = otherSchedule.repeatCount
                                schedule.transaction.repeatPeriod = otherSchedule.repeatPeriod
                                schedule.transaction.nextPayDate = otherSchedule.nextPayDate
                                schedule.transaction.payedCount = otherSchedule.payedCount
                                schedule.transaction.isBusinessDaysOnly =
                                    otherSchedule.isBusinessDaysOnly
                            }
                    }
                    var first = true
                    var lastNextPayDate: LocalDateTime? = null
                    while (schedule.transaction.nextPayDate < maxDate && (schedule.transaction.repeatCount == null || schedule.transaction.payedCount < schedule.transaction.repeatCount!!)) {
                        forecast.add(schedule.copy(transaction = schedule.transaction.copy(date = schedule.transaction.nextPayDate)))
                        ++schedule.transaction.payedCount
                        if (first) {
                            val historyItem =
                                database.historyScheduledTransactionDao.getLastHistory(schedule.transaction.id)
                                    .first()
                            schedule.transaction.nextPayDate =
                                if (historyItem != null)
                                    schedule.transaction.getNextPayDate(historyItem.nextPayDate)
                                else
                                    schedule.transaction.getNextPayDate()
                        } else {
                            schedule.transaction.nextPayDate = schedule.transaction.getNextPayDate()
                            if (lastNextPayDate == schedule.transaction.nextPayDate) {
                                break
                            }
                            lastNextPayDate = schedule.transaction.nextPayDate
                        }
                        first = false
                    }
                }
            }
        }
        return forecast
    }

    private suspend fun getProjectedTransactions(
        scheduledTransactions: List<ScheduleDetails>,
        budgets: List<Budget>,
        monthsCount: Int
    ): List<Pair<ProjectionGroup, List<ProjectionTransactionUiModel>>> {
        val dateFormat = transactionPreferenceAccessor.dateFormatFlow.first().let { fmt ->
            LocalDateTime.Format { byUnicodePattern(fmt) }
        }
        val groupDateFormat = LocalDateTime.Format {
            monthName(MonthNames(platform.getMonthNames()))
            char(' ')
            year()
        }
        val dateProvider: ((LocalDateTime) -> String) = { it.format(dateFormat) }
        val currentYear = currentLocalDateTime().year
        val yearProvider: ((LocalDateTime) -> String) = {
            val yearValue = it.year
            if (yearValue != currentYear)
                yearValue.toString()
            else
                ""
        }

        val currencies = mutableMapOf<Uuid, Currency>()
        val rates = mutableMapOf<Uuid, Double>()
        val mainCurrency = database.currencyRepo.mainCurrency.first()
        val preserveDecimals = transactionPreferenceAccessor.preserveDecimalsFlow.first()

        var prevDate =
            scheduledTransactions.minOfOrNull { it.transaction.nextPayDate }?.date?.atTime(0, 0)
                ?: timeService.getLocalDate().plus(1, DateTimeUnit.DAY).atTime(0, 0)
        val balanceQuery = "SELECT total(Amount * (" +
                SQLQueryHelper.getCurrencyRateStatementForCurrency(
                    "CurrencyCurrencyID",
                    "'now'"
                ) +
                ")) FROM `Transaction`" +
                "LEFT JOIN Account ON Account.ConsiderBalance=1 AND Account.AccountID=`Transaction`.AccountAccountID " +
                "WHERE `Transaction`.Date<?"
        var balance = database.transactionDao.sumTransactions(RoomRawQuery(balanceQuery) {
            it.bindText(
                1,
                DateTypeConverter.toString(prevDate)
            )
        })
        val balanceBetweenQuery = "SELECT total(Amount * (" +
                SQLQueryHelper.getCurrencyRateStatementForCurrency(
                    "CurrencyCurrencyID",
                    "'now'"
                ) +
                ")) FROM `Transaction` " +
                "LEFT JOIN Account ON Account.ConsiderBalance=1 AND Account.AccountID=`Transaction`.AccountAccountID " +
                "WHERE `Transaction`.Date>=? AND `Transaction`.Date<?"

        val currentDate = timeService.getLocalDate()
        val groups = scheduledTransactions
            .onEach { item ->
                if (!currencies.containsKey(item.transaction.accountId)) {
                    val currency = database.currencyDao.getForAccount(item.transaction.accountId)!!
                    currencies[item.transaction.accountId] = currency
                    if (!rates.containsKey(currency.id)) {
                        val rate = database.currencyRateDao.getRateForCurrency(currency.id)
                        rates[currency.id] = rate
                    }
                }
            }
            .sortedBy { it.transaction.nextPayDate }
            .groupBy { x -> x.transaction.nextPayDate.date.let { LocalDate(it.year, it.month, 1) } }
        // Months without scheduled items still get a group when budgets contribute to them
        val months = if (budgets.isEmpty())
            groups.keys
        else
            (groups.keys + ProjectionBudgetCalculator.getProjectionMonths(currentDate, monthsCount)).sorted()
        return months
            .mapNotNull { month ->
                val groupItems = groups[month].orEmpty()
                val monthBudgetBreakdown = ProjectionBudgetCalculator.getMonthlyBudgetBreakdown(
                    budgets = budgets,
                    monthDate = month.atTime(0, 0),
                    currentDate = currentDate
                )
                val monthBudgetAmount = monthBudgetBreakdown.sumBigDecimal { it.amount }
                if (groupItems.isEmpty() && monthBudgetAmount.isZero())
                    return@mapNotNull null
                val budgetContributions = monthBudgetBreakdown.map {
                    ProjectionBudgetContribution(
                        name = it.name,
                        type = it.type,
                        amount = it.amount.formatWith(platform, mainCurrency, preserveDecimals),
                        limitAmount = if (it.type == BudgetType.Monthly)
                            null
                        else
                            it.limitAmount.formatWith(platform, mainCurrency, preserveDecimals)
                    )
                }
                val projectionTransactions = groupItems.map { item ->
                    val nextDate = item.transaction.date.date.plus(1, DateTimeUnit.DAY).atTime(0, 0)
                    val itemBalanceDifference =
                        database.transactionDao.sumTransactions(RoomRawQuery(balanceBetweenQuery) {
                            it.bindText(1, DateTypeConverter.toString(prevDate))
                            it.bindText(2, DateTypeConverter.toString(nextDate))
                        })
                    prevDate = nextDate

                    val currency = currencies[item.transaction.accountId]!!
                    val rate = rates[currency.id]!!
                    balance += itemBalanceDifference +
                            item.transaction.amount.multiply(BigDecimal.fromDouble(rate))
                    ProjectionTransactionUiModel(
                        date = dateProvider(item.transaction.nextPayDate),
                        year = yearProvider(item.transaction.nextPayDate),
                        source = if (item.transaction.otherTransactionId != null) {
                            if (item.accountType == AccountType.Loan)
                                UIText.Resource(if (item.transaction.amount.isPositive) Res.string.transfer_from_debt_to_account_positive else Res.string.transfer_from_debt_to_account_negative)
                            else if (item.otherAccountType == AccountType.Loan)
                                UIText.Resource(if (item.transaction.amount.isPositive) Res.string.transfer_from_account_to_debt_positive else Res.string.transfer_from_account_to_debt_negative)
                            else
                                UIText.Resource(
                                    if (!item.transaction.amount.isPositive) Res.string.transfer_dest else Res.string.transfer_source,
                                    listOf(item.otherAccountName ?: "<unknown>")
                                )
                        } else if (item.hasSplits)
                            UIText.Resource(Res.string.has_splits_text)
                        else if (!item.categoryName.isNullOrBlank())
                            UIText.Text(item.categoryName ?: "")
                        else
                            UIText.None,
                        dest = if (item.transaction.otherTransactionId != null) {
                            if (item.accountType == AccountType.Loan)
                                UIText.Text("[${item.accountName ?: "<unknown>"}]")
                            else if (item.otherAccountType == AccountType.Loan)
                                UIText.Text("[${item.otherAccountName ?: "<unknown>"}]")
                            else
                                UIText.Resource(
                                    if (!item.transaction.amount.isPositive) Res.string.transfer_source else Res.string.transfer_dest,
                                    listOf(item.accountName ?: "<unknown>")
                                )
                        } else
                            UIText.None,
                        receiver = item.receiverName ?: "",
                        project = item.projectName ?: "",
                        memo = memoProcessor.processTemplates(
                            item.transaction.memo,
                            item.transaction.nextPayDate
                        ) ?: "",
                        amount = item.transaction.amount.formatWith(
                            platform,
                            mainCurrency,
                            preserveDecimals
                        ),
                        account = item.accountName ?: "[unknown]",
                        balance = balance.formatWith(platform, mainCurrency, preserveDecimals)
                    )
                }
                val groupAmount = groupItems.sumBigDecimal {
                    val currency = currencies[it.transaction.accountId]!!
                    val rate = rates[currency.id]!!
                    it.transaction.amount.multiply(BigDecimal.fromDouble(rate))
                }
                val projectionGroup = ProjectionGroup(
                    monthTitle = groupDateFormat.format(month.atTime(0, 0)),
                    amount = groupAmount
                        .add(monthBudgetAmount)
                        .formatWith(platform, mainCurrency, preserveDecimals),
                    budgetAmount = monthBudgetAmount
                        .formatWith(platform, mainCurrency, preserveDecimals),
                    budgetContributions = budgetContributions,
                    balance = balance.formatWith(platform, mainCurrency, preserveDecimals)
                )
                projectionGroup to projectionTransactions
            }
    }

    val summary = _projectionData
        .map { (schedules, _, _) -> getSummary(schedules) }

    private suspend fun getSummary(scheduledTransactions: List<ScheduleDetails>): ProjectionSummaryModel {
        val balanceQuery = "SELECT total(Amount * (" +
                SQLQueryHelper.getCurrencyRateStatementForCurrency(
                    "CurrencyCurrencyID",
                    "'now'"
                ) +
                ")) FROM \"Transaction\" " +
                "LEFT JOIN Account ON Account.ConsiderBalance=1 AND Account.AccountID=\"Transaction\".AccountAccountID " +
                "WHERE Date<?"
        val initialDate = DateTypeConverter.toString(
            timeService.getLocalDate().plus(1, DateTimeUnit.DAY).atTime(0, 0)
        )
        val balance = database.transactionDao.sumTransactions(RoomRawQuery(balanceQuery) {
            it.bindText(
                1,
                initialDate
            )
        })
        val currencies = mutableMapOf<Uuid, Currency>()
        val rates = mutableMapOf<Uuid, Double>()
        val mainCurrency = database.currencyRepo.mainCurrency.first()
        val preserveDecimals = transactionPreferenceAccessor.preserveDecimalsFlow.first()

        val total = scheduledTransactions
            .onEach { item ->
                if (!currencies.containsKey(item.transaction.accountId)) {
                    val currency = database.currencyDao.getForAccount(item.transaction.accountId)!!
                    currencies[item.transaction.accountId] = currency
                    if (!rates.containsKey(currency.id)) {
                        val rate = database.currencyRateDao.getRateForCurrency(currency.id)
                        rates[currency.id] = rate
                    }
                }
            }
            .sumBigDecimal {
                val currency = currencies[it.transaction.accountId]!!
                val rate = rates[currency.id]!!
                it.transaction.amount.multiply(BigDecimal.fromDouble(rate))
            }

        return ProjectionSummaryModel(
            total = total.formatWith(platform, mainCurrency, preserveDecimals),
            balance = balance.add(total).formatWith(platform, mainCurrency, preserveDecimals)
        )
    }

    val uiState = _projectionData
        .map { (schedules, budgets, monthsCount) ->
            val summary = getSummary(schedules)
            val projection = getProjectedTransactions(schedules, budgets, monthsCount)
            summary to projection
        }
}
