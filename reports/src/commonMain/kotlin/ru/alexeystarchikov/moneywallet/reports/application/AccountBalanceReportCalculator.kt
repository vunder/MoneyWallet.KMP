package ru.alexeystarchikov.moneywallet.reports.application

import androidx.room3.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.AmountChange
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilderFactory
import ru.alexeystarchikov.moneywallet.reports.models.AccountChartItem
import ru.alexeystarchikov.moneywallet.reports.models.AccountItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency

class AccountBalanceReportCalculator(
    configuration: ReportConfiguration,
    private val reportQueryConditionBuilderFactory: ReportQueryConditionBuilderFactory,
    database: IMoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    platform: Platform
) : ReportCalculatorBase(configuration, database, preferenceAccessor, platform), ReportCalculator {
    override val defaultDateRange: ReportDateRange = ReportDateRange.Year

    override suspend fun calculate(progress: (Int) -> Unit): ReportCalculationResult {
        if (database.transactionDao.noTransactions())
            return ReportCalculationResult.EMPTY

        val currency = getCurrency()
        val preserveDecimals = preferenceAccessor.preserveDecimalsFlow.first()
        //Date range
        val dates = getDateRange()
        val reportFirstDate = dates[0]
        dates[0] = decreaseDate(dates[0].date, getFrequency()).atTime(0, 0)
        //Accounts
        val accounts = configuration.accounts
            ?: database.accountDao.getAccountIdsByUsageRating(dates[0], dates[1]).take(3)
        if (accounts.isEmpty())
            return ReportCalculationResult.EMPTY

        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .applyReceiversFilter("Transaction")
            .applyCategoriesFilter("Transaction")
            .applyProjectsFilter("Transaction")
            .applyConfirmationFilter()
            .applyTagsFilter()
        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
        if (transactionsQueryBuilder.hasCategories() || transactionsQueryBuilder.hasProjects()) {
            transactionsQueryBuilder.append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)\n")
            splitsQueryBuilder
                .applyReceiversFilter()
                .applyCategoriesFilter("Split")
                .applyProjectsFilter("Split")
                .applyConfirmationFilter()
                .applyTagsFilter()
        }
        val transactionsConditions = transactionsQueryBuilder.build()
        val splitsConditions = splitsQueryBuilder.build()
        val currencyStatement =
            if (currency.isMain)
                currencyRateStatement
            else
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        val sdf = when (getFrequency()) {
            ReportFrequency.Day, ReportFrequency.Week ->
                LocalDateTime.Format {
                    day()
                    char(' ')
                    monthName(MonthNames(platform.getMonthNames()))
                }

            ReportFrequency.Month -> LocalDateTime.Format {
                monthName(MonthNames(platform.getShortMonthNames()))
                char(' ')
                yearTwoDigits(2000)
            }

            ReportFrequency.Year, ReportFrequency.CustomYear ->
                LocalDateTime.Format { year() }
        }
        val items: MutableList<AccountChartItem> = ArrayList()
        val sd = dates[0]
        val total = dates[0].date.daysUntil(dates[1].date).toDouble()
        for (accountIndex in accounts.indices) {
            val accountId = accounts[accountIndex]
            val (_, name) = database.accountDao.get(accountId) ?: continue
            dates[0] = sd
            val chartItem = AccountChartItem(accountId, name)
            var sum = database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (AccountAccountID=?) AND (Date<?) $transactionsConditions",
                ) {
                    it.bindBlob(1, accountId.toByteArray())
                    it.bindText(2, DateTypeConverter.toString(dates[0]))
                }
            )
            if (splitsConditions.isNotBlank()) {
                sum = sum.add(
                    database.transactionDao.sumTransactions(
                        RoomRawQuery(
                            "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.AccountAccountID=?) AND (Date<?) $splitsConditions",
                        ) {
                            it.bindBlob(1, accountId.toByteArray())
                            it.bindText(2, DateTypeConverter.toString(dates[0]))
                        }
                    )
                )
            }
            while (dates[0] < dates[1]) {
                val calendar = increaseDate(dates[0].date, getFrequency()).atTime(0, 0)
                //Transactions
                sum = sum.add(
                    database.transactionDao.sumTransactions(
                        RoomRawQuery(
                            "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (AccountAccountID=?) AND (Date>=?) AND (Date<?) $transactionsConditions",
                        ) {
                            it.bindBlob(1, accountId.toByteArray())
                            it.bindText(2, DateTypeConverter.toString(dates[0]))
                            it.bindText(3, DateTypeConverter.toString(calendar))
                        }
                    )
                )
                //Splits
                if (splitsConditions.isNotBlank()) {
                    sum = sum.add(
                        database.transactionDao.sumTransactions(
                            RoomRawQuery(
                                "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.AccountAccountID=?) AND (Date>=?) AND (Date<?) $splitsConditions",
                            ) {
                                it.bindBlob(1, accountId.toByteArray())
                                it.bindText(2, DateTypeConverter.toString(dates[0]))
                                it.bindText(3, DateTypeConverter.toString(calendar))
                            }
                        )
                    )
                }
                // Creating chart item
                // Do not adding zero values, except chart already have some data
                if (sum.compareTo(BigDecimal.ZERO) != 0 || chartItem.data.isNotEmpty()) {
                    val change = if (chartItem.data.isNotEmpty())
                        if (chartItem.data.last().Value.isZero())
                            AmountChange.full(sum.subtract(chartItem.data.last().Value))
                        else
                            AmountChange.from(
                                sum.subtract(chartItem.data.last().Value),
                                chartItem.data.last().Value
                            )
                    else
                        AmountChange.full(sum)
                    val signText = if (change.isPositive) "+" else "-"
                    val item = AccountItem(
                        date = dates[0],
                        title = sdf.format(dates[0]),
                        value = sum,
                        valueText = sum.formatWith(platform, currency, preserveDecimals),
                        percentageChangeText =
                            if (change.isZero)
                                ""
                            else
                                signText + change.percentage.toDouble().format(2) + "%",
                        amountChangeText =
                            if (change.isZero)
                                ""
                            else
                                signText + change.value.formatWith(
                                    platform,
                                    currency,
                                    preserveDecimals
                                ),
                        isPositive = change.isPositive
                    )
                    chartItem.data.add(item)
                    val index = chartItem.data.size - 3
                    if (index > 0 && chartItem.data[index].Value.compareTo(chartItem.data[index + 1].Value) == 0 && chartItem.data[index + 1].Value.compareTo(
                            chartItem.data[index + 2].Value
                        ) == 0
                    ) {
                        // If three last point in a row have the same values - removing middle one
                        chartItem.data.removeAt(index + 1)
                    }
                }
                val daysToEndDate = total - calendar.date.daysUntil(dates[1].date)
                val daysFromProcessedAccounts = total * accountIndex
                progress(((daysToEndDate + daysFromProcessedAccounts) / (total * accounts.size) * 100).toInt())
                dates[0] = calendar
            }
            if (chartItem.data.isNotEmpty() && chartItem.data[0].Date < reportFirstDate)
                chartItem.data.removeAt(0)
            items.add(chartItem)
        }

        return ReportCalculationResult(items)
    }
}
