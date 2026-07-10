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
import ru.alexeystarchikov.moneywallet.dao.SqlParameters
import ru.alexeystarchikov.moneywallet.dao.createTransactionsDetailsQuery
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.AmountChange
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilderFactory
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.NetWorthChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import kotlin.uuid.Uuid

class NetWorthReportCalculator(
    configuration: ReportConfiguration,
    private val reportQueryConditionBuilderFactory: ReportQueryConditionBuilderFactory,
    database: IMoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    platform: Platform
) : ReportCalculatorBase(configuration, database, preferenceAccessor, platform), ReportCalculator {
    override val defaultDateRange: ReportDateRange = ReportDateRange.Year

    override suspend fun calculate(progress: (Int) -> Unit): ReportCalculationResult {
        if (database.transactionDao.noTransactions())
            return ReportCalculationResult()

        val currency = getCurrency()
        val preserveDecimals = preferenceAccessor.preserveDecimalsFlow.first()
        //Date range
        val dates = getDateRange()
        val reportFirstDate = dates[0]
        dates[0] = decreaseDate(dates[0].date, getFrequency()).atTime(0, 0)
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Transaction")
            .applyProjectsFilter("Transaction")
            .applyConfirmationFilter()
            .applyTagsFilter()
        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
        if (transactionsQueryBuilder.hasCategories() || transactionsQueryBuilder.hasProjects()) {
            transactionsQueryBuilder.append(" AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
                .append("\n")
        }
        val currencyStatement =
            if (currency.isMain)
                currencyRateStatement
            else
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        //Getting initial value
        var sum = database.transactionDao.sumTransactions(
            RoomRawQuery(
                "SELECT TOTAL(`Transaction`.Amount * (${currencyStatement})) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date<?) ${transactionsQueryBuilder.build()}"
            ) {
                it.bindText(1, DateTypeConverter.toString(dates[0]))
            }
        )
        if (transactionsQueryBuilder.hasCategories() || transactionsQueryBuilder.hasProjects()) {
            splitsQueryBuilder
                .applyAccountsFilter()
                .applyReceiversFilter()
                .applyCategoriesFilter("Split")
                .applyProjectsFilter("Split")
                .applyConfirmationFilter()
                .applyTagsFilter()
            sum = sum.add(
                database.transactionDao.sumTransactions(
                    RoomRawQuery(
                        "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date<?) ${splitsQueryBuilder.build()}"
                    ) {
                        it.bindText(1, DateTypeConverter.toString(dates[0]))
                    }
                )
            )
        }
        val items = ArrayList<NetWorthChartItem>()
        val total = dates[0].date.daysUntil(dates[1].date).toFloat()
        val sdf = when (getFrequency()) {
            ReportFrequency.Day, ReportFrequency.Week -> LocalDateTime.Format {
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
        while (dates[0] < dates[1]) {
            val calendar = increaseDate(dates[0].date, getFrequency()).atTime(0, 0)
            //Transactions
            sum = sum.add(
                database.transactionDao.sumTransactions(
                    RoomRawQuery(
                        "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date>=?) AND (Date<?) ${transactionsQueryBuilder.build()}"
                    ) {
                        it.bindText(1, DateTypeConverter.toString(dates[0]))
                        it.bindText(2, DateTypeConverter.toString(calendar))
                    }
                )
            )
            //Splits
            if (transactionsQueryBuilder.hasCategories() || transactionsQueryBuilder.hasProjects()) {
                sum += database.transactionDao.sumTransactions(
                    RoomRawQuery(
                        "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date>=?) AND (Date<?) ${splitsQueryBuilder.build()}"
                    ) {
                        it.bindText(1, DateTypeConverter.toString(dates[0]))
                        it.bindText(2, DateTypeConverter.toString(calendar))
                    }
                )
            }
            //Creating chart item
            if (sum.compareTo(BigDecimal.ZERO) != 0) {
                val change = if (items.isNotEmpty())
                    if (items.last().Value.isZero())
                        AmountChange.full(sum.subtract(items.last().Value))
                    else
                        AmountChange.from(
                            sum.subtract(items.last().Value),
                            items.last().Value
                        )
                else
                    AmountChange.full(sum)
                val signText = if (change.isPositive) "+" else "-"
                val item = NetWorthChartItem(
                    id = Uuid.new(),
                    date = dates[0],
                    value = sum,
                    title = sdf.format(dates[0]),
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
                items.add(item)
                val index = items.size - 3
                if (index > 0 && items[index].Value.compareTo(items[index + 1].Value) == 0 && items[index + 1].Value.compareTo(
                        items[index + 2].Value
                    ) == 0
                ) {
                    items.removeAt(index)
                }
            }
            progress(100 - (calendar.date.daysUntil(dates[1].date) / total * 100).toInt())
            dates[0] = calendar
        }
        if (items.isNotEmpty() && items[0].Date < reportFirstDate)
            items.removeAt(0)
        return ReportCalculationResult(items)
    }

    override suspend fun createTransactionsQuery(chartItem: ChartItem): RoomRawQuery {
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Transaction")
            .applyProjectsFilter("Transaction")
            .applyConfirmationFilter()
            .applyTagsFilter()
            .append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Split")
            .applyProjectsFilter("Split")
            .applyConfirmationFilter()
            .append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        val startDate = chartItem.Date
        val endDate = increaseDate(chartItem.Date.date, getFrequency()).atTime(0, 0)
        val transactionsQuery =
            "SELECT `Transaction`.TransactionID FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) ${transactionsQueryBuilder.build()}"
        val splitsQuery =
            "SELECT `Transaction`.TransactionID FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) ${splitsQueryBuilder.build()}"

        return database.transactionDao.createTransactionsDetailsQuery(
            "$transactionsQuery UNION $splitsQuery",
            SqlParameters().apply {
                add(DateTypeConverter.toString(startDate))
                add(DateTypeConverter.toString(endDate))
                add(DateTypeConverter.toString(startDate))
                add(DateTypeConverter.toString(endDate))
            }
        )
    }
}
