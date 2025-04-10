package ru.alexeystarchikov.moneywallet.reports.application

import androidx.room.RoomRawQuery
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.SqlParameters
import ru.alexeystarchikov.moneywallet.dao.createTransactionsDetailsQuery
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.sumBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.toDate
import ru.alexeystarchikov.moneywallet.helpers.toInt
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import java.text.SimpleDateFormat
import java.util.Locale

class ProfitAndLossReportCalculator(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor
) : ReportCalculatorBase(configuration, database, preferenceAccessor), ReportCalculator {
    override val defaultDateRange: ReportDateRange = ReportDateRange.Year

    override suspend fun calculate(progress: (Int) -> Unit): ReportCalculationResult {
        if (database.transactionDao.noTransactions())
            return ReportCalculationResult()

        val currency = getCurrency()
        //Date range
        val dates = getDateRange()
        val transactionsConditions = StringBuilder()
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        transactionsConditions.append(" AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsConditions = StringBuilder()
        applyAccountsFilter(splitsConditions)
        applyReceiversFilter(splitsConditions)
        applyCategoriesFilter(splitsConditions, "Split")
        applyProjectsFilter(splitsConditions, "Split")
        applyConfirmationFilter(splitsConditions)
        splitsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        val currencyStatement = if (currency.isMain) currencyRateStatement else String.format(
            "(%s) / (%s)",
            currencyRateStatement,
            getCurrencyRateStatementForCurrency(currency.id.asString())
        )
        val items = ArrayList<ProfitAndLossChartItem>()
        val total = dates[0].date.daysUntil(dates[1].date).toFloat()
        val sdf = when (getFrequency()) {
            ReportFrequency.Day, ReportFrequency.Week ->
                SimpleDateFormat("d MMMM", Locale.getDefault())

            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year, ReportFrequency.CustomYear ->
                SimpleDateFormat("yyyy", Locale.getDefault())
        }
        while (dates[0] < dates[1]) {
            val calendar = increaseDate(dates[0].date, getFrequency()).atTime(0, 0)
            //Profit
            var psum = database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount>0) $transactionsConditions"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            )
            var pCount = database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount>0) $transactionsConditions"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            ).toInt()
            psum += database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount>0) $splitsConditions"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            )
            pCount += database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount>0) $splitsConditions"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            ).toInt()
            //Loss
            var lsum = database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount<0) $transactionsConditions"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            )
            var lCount = database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount<0) $transactionsConditions"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            ).toInt()
            lsum += database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount<0) $splitsConditions"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            )
            lCount += database.transactionDao.sumTransactions(
                RoomRawQuery(
                    "SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount<0) $splitsConditions"
                ) {
                    it.bindText(1, DateTypeConverter.toString(dates[0]))
                    it.bindText(2, DateTypeConverter.toString(calendar))
                }
            ).toInt()
            //Diff
            if ((pCount + lCount) > 0) {
                val totalSum = psum.add(lsum)
                val item = ProfitAndLossChartItem(
                    title = sdf.format(dates[0].toDate()),
                    date = dates[0],
                    value = totalSum,
                    valueText = currency.amountToText(totalSum),
                    profit = psum,
                    profitText = currency.amountToText(psum),
                    loss = lsum,
                    lossText = currency.amountToText(lsum),
                )
                items.add(item)
            }
            progress(100 - (calendar.date.daysUntil(dates[1].date) / total * 100).toInt())
            dates[0] = calendar
        }

        //Calculating total value
        val totalValue = items.sumBigDecimal { x -> x.Value }

        return ReportCalculationResult(items, currency.amountToText(totalValue))
    }

    override suspend fun createTransactionsQuery(chartItem: ChartItem): RoomRawQuery {
        val transactionsConditions = StringBuilder()
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        val splitsConditions = StringBuilder()
        applyAccountsFilter(splitsConditions)
        applyReceiversFilter(splitsConditions)
        applyCategoriesFilter(splitsConditions, "Split")
        applyProjectsFilter(splitsConditions, "Split")
        applyConfirmationFilter(splitsConditions)
        splitsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        val startDate = chartItem.Date
        val endDate = increaseDate(chartItem.Date.date, getFrequency()).atTime(0, 0)
        val transactionsQuery =
            "SELECT `Transaction`.TransactionID FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) $transactionsConditions"
        val splitsQuery =
            "SELECT `Transaction`.TransactionID FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) $splitsConditions"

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