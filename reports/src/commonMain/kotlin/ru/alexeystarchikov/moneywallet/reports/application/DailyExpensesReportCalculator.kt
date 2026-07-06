package ru.alexeystarchikov.moneywallet.reports.application

import androidx.room3.RoomRawQuery
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.SqlParameters
import ru.alexeystarchikov.moneywallet.dao.createTransactionsDetailsQuery
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.sumBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.extensions.toInt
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
import ru.alexeystarchikov.moneywallet.reports.models.DailyExpenseChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import kotlin.uuid.Uuid

class DailyExpensesReportCalculator(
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
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.OtherTransactionTransactionID IS NULL) AND (`Transaction`.Amount<0)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Transaction")
            .applyProjectsFilter("Transaction")
            .applyConfirmationFilter()
            .applyTagsFilter()
            .append(" AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val transactionsConditions = transactionsQueryBuilder.build()

        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.OtherTransactionTransactionID IS NULL) AND (Split.Amount<0)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Split")
            .applyProjectsFilter("Split")
            .applyConfirmationFilter()
            .applyTagsFilter()
        val splitsConditions = splitsQueryBuilder.build()

        val currencyStatement =
            if (currency.isMain)
                currencyRateStatement
            else
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        val transactionsQuery =
            "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val transactionsCountQuery =
            "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val splitsQuery =
            "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"
        val splitsCountQuery =
            "SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"
        val items = ArrayList<DailyExpenseChartItem>()
        val total = dates[0].date.daysUntil(dates[1].date).toDouble()
        val sdf = when (getFrequency()) {
            ReportFrequency.Day, ReportFrequency.Week -> LocalDate.Format {
                day()
                char(' ')
                monthName(MonthNames(currentPlatform.getMonthNames()))
            }

            ReportFrequency.Month -> LocalDate.Format {
                monthName(MonthNames(currentPlatform.getShortMonthNames()))
                char(' ')
                yearTwoDigits(2000)
            }

            ReportFrequency.Year, ReportFrequency.CustomYear -> LocalDate.Format {
                year()
            }
        }
        while (dates[0] < dates[1]) {
            val calendar = increaseDate(dates[0].date, getFrequency()).atTime(0, 0)
            //Transactions
            var sum = database.transactionDao.sumTransactions(
                RoomRawQuery(transactionsQuery) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            )
            val transactionsCount = database.transactionDao.sumTransactions(
                RoomRawQuery(transactionsCountQuery) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            ).toInt()
            //Splits
            sum += database.transactionDao.sumTransactions(
                RoomRawQuery(splitsQuery) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            )
            val splitsCount = database.transactionDao.sumTransactions(
                RoomRawQuery(splitsCountQuery) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            ).toInt()
            //Creating chart item
            val change = if (items.isNotEmpty())
                if (items.last().Value.isZero())
                    AmountChange.full(sum.abs().subtract(items.last().Value).negate())
                else
                    AmountChange.from(
                        sum.abs().subtract(items.last().Value).negate(),
                        items.last().Value
                    )
            else
                AmountChange.full(sum)
            val signText = if (change.isPositive) "-" else "+"
            if ((transactionsCount + splitsCount) > 0) {
                val item = DailyExpenseChartItem(
                    id = Uuid.new(),
                    title = sdf.format(dates[0].date),
                    date = dates[0],
                    value = sum.abs(),
                    valueText = sum.abs().formatWith(platform, currency, preserveDecimals),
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
                item.count = transactionsCount + splitsCount
                items.add(item)
                val index = items.size - 3
                if (index > 0 && items[index].Value.compareTo(items[index + 1].Value) == 0 && items[index + 1].Value.compareTo(
                        items[index + 2].Value
                    ) == 0
                ) {
                    items.removeAt(index)
                }
            }
            if (total > 0) {
                progress(100 - (calendar.date.daysUntil(dates[1].date) / total * 100).toInt())
            }
            dates[0] = calendar
        }

        if (items.isNotEmpty() && items[0].Date < reportFirstDate)
            items.removeAt(0)

        //Calculating total value
        val totalValue = items.sumBigDecimal { x -> x.Value }

        return ReportCalculationResult(
            items,
            totalValue.formatWith(platform, currency, preserveDecimals)
        )
    }

    override suspend fun createTransactionsQuery(chartItem: ChartItem): RoomRawQuery {
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.OtherTransactionTransactionID IS NULL) AND (`Transaction`.Amount<0)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Transaction")
            .applyProjectsFilter("Transaction")
            .applyConfirmationFilter()
            .applyTagsFilter()
            .append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.OtherTransactionTransactionID IS NULL) AND (Split.Amount<0)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Split")
            .applyProjectsFilter("Split")
            .applyConfirmationFilter()
        val transactionsQuery =
            "SELECT `Transaction`.TransactionID FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${transactionsQueryBuilder.build()}"
        val splitsQuery =
            "SELECT `Transaction`.TransactionID FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${splitsQueryBuilder.build()}"
        val calendar = increaseDate(chartItem.Date.date, getFrequency())
        return database.transactionDao.createTransactionsDetailsQuery(
            "$transactionsQuery UNION $splitsQuery",
            SqlParameters().apply {
                add(DateTypeConverter.toString(chartItem.Date))
                add(DateTypeConverter.toString(calendar.atTime(0, 0)))
                add(DateTypeConverter.toString(chartItem.Date))
                add(DateTypeConverter.toString(calendar.atTime(0, 0)))
            }
        )
    }
}
