package ru.alexeystarchikov.moneywallet.reports.application

import androidx.room3.RoomRawQuery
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
import ru.alexeystarchikov.moneywallet.extensions.sumBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toInt
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilderFactory
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency

class ProfitAndLossReportCalculator(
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
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Transaction")
            .applyProjectsFilter("Transaction")
            .applyConfirmationFilter()
            .applyTagsFilter()
            .append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
            .append(" AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Split")
            .applyProjectsFilter("Split")
            .applyConfirmationFilter()
            .append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
            .applyTagsFilter()
        val currencyStatement =
            if (currency.isMain)
                currencyRateStatement
            else
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        val items = ArrayList<ProfitAndLossChartItem>()
        val total = dates[0].date.daysUntil(dates[1].date).toFloat()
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
        while (dates[0] < dates[1]) {
            val calendar = increaseDate(dates[0].date, getFrequency()).atTime(0, 0)
            //Profit
            var psum = database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount>0) ${transactionsQueryBuilder.build()}"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            )
            var pCount = database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount>0) ${transactionsQueryBuilder.build()}"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            ).toInt()
            psum += database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount>0) ${splitsQueryBuilder.build()}"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            )
            pCount += database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount>0) ${splitsQueryBuilder.build()}"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            ).toInt()
            //Loss
            var lsum = database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount<0) ${transactionsQueryBuilder.build()}"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            )
            var lCount = database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount<0) ${transactionsQueryBuilder.build()}"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            ).toInt()
            lsum += database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount<0) ${splitsQueryBuilder.build()}"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            )
            lCount += database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount<0) ${splitsQueryBuilder.build()}"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            ).toInt()
            //Diff
            if ((pCount + lCount) > 0) {
                val totalSum = psum.add(lsum)
                val item = ProfitAndLossChartItem(
                    title = sdf.format(dates[0]),
                    date = dates[0],
                    value = totalSum,
                    valueText = totalSum.formatWith(platform, currency, preserveDecimals),
                    profit = psum,
                    profitText = psum.formatWith(platform, currency, preserveDecimals),
                    loss = lsum,
                    lossText = lsum.formatWith(platform, currency, preserveDecimals),
                )
                items.add(item)
            }
            progress(100 - (calendar.date.daysUntil(dates[1].date) / total * 100).toInt())
            dates[0] = calendar
        }

        //Calculating total value
        val totalValue = items.sumBigDecimal { x -> x.Value }

        return ReportCalculationResult(
            items,
            totalValue.formatWith(platform, currency, preserveDecimals)
        )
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
