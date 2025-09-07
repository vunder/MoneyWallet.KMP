package ru.alexeystarchikov.moneywallet.projection.application

import androidx.lifecycle.ViewModel
import androidx.room.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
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
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.has_splits_text
import moneywallet.composeapp.generated.resources.transfer_dest
import moneywallet.composeapp.generated.resources.transfer_from_account_to_debt_negative
import moneywallet.composeapp.generated.resources.transfer_from_account_to_debt_positive
import moneywallet.composeapp.generated.resources.transfer_from_debt_to_account_negative
import moneywallet.composeapp.generated.resources.transfer_from_debt_to_account_positive
import moneywallet.composeapp.generated.resources.transfer_source
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.getNextPayDate
import ru.alexeystarchikov.moneywallet.helpers.sumBigDecimal
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.projection.domain.Period
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionGroup
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionSummaryModel
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionTransactionUiModel
import ru.alexeystarchikov.moneywallet.reports.models.UIText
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
    val monthsCount = _monthsCountFlow.asStateFlow()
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

    private val _schedules = _monthsCountFlow
        .flatMapLatest { months ->
            database.scheduledTransactionDao
                .getProjectionFlow()
                .map { months to it }
        }
        .map { (monthsCount, items) ->
            val maxDate = timeService.getLocalDate().let {
                LocalDate(it.year, it.month, 1)
                    .plus(monthsCount, DateTimeUnit.MONTH)
                    .atTime(0, 0)
            }
            expandProjection(items, maxDate)
        }

    private suspend fun expandProjection(
        scheduledTransactions: List<ScheduleDetails>,
        maxDate: LocalDateTime
    ): List<ScheduleDetails> {
        val forecast = mutableListOf<ScheduleDetails>()
        for (schedule in scheduledTransactions) {
            if (schedule.transaction.type != ScheduleType.None && schedule.transaction.nextPayDate < maxDate) {
                if (schedule.transaction.type == ScheduleType.Once) {
                    forecast.add(schedule)
                } else {
                    var first = true
                    while (schedule.transaction.nextPayDate < maxDate && (schedule.transaction.repeatCount == null || schedule.transaction.payedCount < schedule.transaction.repeatCount!!)) {
                        forecast.add(schedule.copy(transaction = schedule.transaction.copy()))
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
                        }
                        first = false
                    }
                }
            }
        }
        return forecast
    }

    private suspend fun getProjectedTransactions(scheduledTransactions: List<ScheduleDetails>): List<Pair<ProjectionGroup, List<ProjectionTransactionUiModel>>> {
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

        val groupingDateFormat = LocalDateTime.Format {
            monthNumber()
            year()
        }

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
        var balance = database.transactionDao.sumTransactions(RoomRawQuery(balanceQuery) {
            it.bindText(
                1,
                initialDate
            )
        })
        val currencies = mutableMapOf<Uuid, Currency>()
        val rates = mutableMapOf<Uuid, Double>()
        val mainCurrency = database.currencyRepo.mainCurrency.first()

        return scheduledTransactions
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
            .groupBy { x -> groupingDateFormat.format(x.transaction.nextPayDate) }
            .map { group ->
                val projectionTransactions = group.value.map {
                    val currency = currencies[it.transaction.accountId]!!
                    val rate = rates[currency.id]!!
                    balance += it.transaction.amount.multiply(BigDecimal.fromDouble(rate))
                    ProjectionTransactionUiModel(
                        date = dateProvider(it.transaction.nextPayDate),
                        year = yearProvider(it.transaction.nextPayDate),
                        source = if (it.transaction.otherTransactionId != null) {
                            if (it.accountType == AccountType.Loan)
                                UIText.Resource(if (it.transaction.amount.isPositive) Res.string.transfer_from_debt_to_account_positive else Res.string.transfer_from_debt_to_account_negative)
                            else if (it.otherAccountType == AccountType.Loan)
                                UIText.Resource(if (it.transaction.amount.isPositive) Res.string.transfer_from_account_to_debt_positive else Res.string.transfer_from_account_to_debt_negative)
                            else
                                UIText.Resource(
                                    if (!it.transaction.amount.isPositive) Res.string.transfer_dest else Res.string.transfer_source,
                                    listOf(it.otherAccountName ?: "<unknown>")
                                )
                        } else if (it.hasSplits)
                            UIText.Resource(Res.string.has_splits_text)
                        else if (!it.categoryName.isNullOrBlank())
                            UIText.Text(it.categoryName)
                        else
                            UIText.None,
                        dest = if (it.transaction.otherTransactionId != null) {
                            if (it.accountType == AccountType.Loan)
                                UIText.Text("[${it.accountName ?: "<unknown>"}]")
                            else if (it.otherAccountType == AccountType.Loan)
                                UIText.Text("[${it.otherAccountName ?: "<unknown>"}]")
                            else
                                UIText.Resource(
                                    if (!it.transaction.amount.isPositive) Res.string.transfer_source else Res.string.transfer_dest,
                                    listOf(it.accountName ?: "<unknown>")
                                )
                        } else
                            UIText.None,
                        receiver = it.receiverName ?: "",
                        project = it.projectName ?: "",
                        memo = memoProcessor.processTemplates(
                            it.transaction.memo,
                            it.transaction.nextPayDate
                        ) ?: "",
                        amount = mainCurrency.amountToText(it.transaction.amount),
                        account = it.accountName ?: "[unknown]",
                        balance = mainCurrency.amountToText(balance)
                    )
                }
                val groupAmount = group.value.sumBigDecimal {
                    val currency = currencies[it.transaction.accountId]!!
                    val rate = rates[currency.id]!!
                    it.transaction.amount.multiply(BigDecimal.fromDouble(rate))
                }
                val projectionGroup = ProjectionGroup(
                    monthTitle = groupDateFormat.format(group.value[0].transaction.nextPayDate),
                    amount = mainCurrency.amountToText(groupAmount),
                    balance = mainCurrency.amountToText(balance)
                )
                projectionGroup to projectionTransactions
            }
    }

    val summary = _schedules
        .map { getSummary(it) }

    val projections = _schedules
        .map { getProjectedTransactions(it) }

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
            total = mainCurrency.amountToText(total),
            balance = mainCurrency.amountToText(balance.add(total))
        )
    }

    val uiState = _schedules
        .map {
            val summary = getSummary(it)
            val projection = getProjectedTransactions(it)
            summary to projection
        }
}