package ru.alexeystarchikov.moneywallet.reports.application

import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.toDate
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class DailyExpensesReportCalculator(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor
) : ReportCalculatorBase(configuration, database, preferenceAccessor), ReportCalculator {
    override val defaultDateRange: ReportDateRange = ReportDateRange.HalfYear

    override suspend fun calculate(progress: (Int) -> Unit): ReportCalculationResult {
        if (database.transactionDao.noTransactions())
            return ReportCalculationResult()

        val currency = getCurrency()
        //Date range
        val dates = getDateRange()
        val transactionsConditions =
            StringBuilder("(`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.OtherTransactionTransactionID IS NULL) AND (`Transaction`.Amount<0)")
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        transactionsConditions.append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsConditions =
            StringBuilder("(`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.OtherTransactionTransactionID IS NULL) AND (Split.Amount<0)")
        applyAccountsFilter(splitsConditions)
        applyReceiversFilter(splitsConditions)
        applyCategoriesFilter(splitsConditions, "Split")
        applyProjectsFilter(splitsConditions, "Split")
        applyConfirmationFilter(splitsConditions)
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
        val items = ArrayList<ChartItem>()
        val total = dates[0].date.daysUntil(dates[1].date).toDouble()
        val sdf = when (frequency) {
            ReportFrequency.Day, ReportFrequency.Week -> SimpleDateFormat(
                "d MMMM",
                Locale.getDefault()
            )

            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year, ReportFrequency.CustomYear ->
                SimpleDateFormat("yyyy", Locale.getDefault())
        }
        while (dates[0] < dates[1]) {
            val calendar = increaseDate(dates[0].date, frequency).atTime(0, 0)
            //Transactions
            var sum = database.query(
                transactionsQuery,
                arrayOf(
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(calendar)
                )
            ).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            val transactionsCount = database.query(
                transactionsCountQuery,
                arrayOf(
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(calendar)
                )
            ).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            //Splits
            sum += database.query(
                splitsQuery,
                arrayOf(
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(calendar)
                )
            ).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            val splitsCount = database.query(
                splitsCountQuery,
                arrayOf(
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(calendar)
                )
            ).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            //Creating chart item
            if ((transactionsCount + splitsCount) > 0) {
                val item = ChartItem(
                    Id = Uuid.new(),
                    Title = sdf.format(dates[0].toDate()),
                    Date = dates[0],
                    Value = sum.abs(),
                    ValueText = currency.amountToText(sum.abs())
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

        //Calculating total value
        val totalValue = items.sumOf { x -> x.Value }

        return ReportCalculationResult(items, currency.amountToText(totalValue))
    }

    override fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery {
        val transactionsConditions =
            StringBuilder("(`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.OtherTransactionTransactionID IS NULL) AND (`Transaction`.Amount<0)")
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        transactionsConditions.append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsConditions =
            StringBuilder("(`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.OtherTransactionTransactionID IS NULL) AND (Split.Amount<0)")
        applyAccountsFilter(splitsConditions)
        applyReceiversFilter(splitsConditions)
        applyCategoriesFilter(splitsConditions, "Split")
        applyProjectsFilter(splitsConditions, "Split")
        applyConfirmationFilter(splitsConditions)
        val transactionsQuery =
            "SELECT `Transaction`.TransactionID FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val splitsQuery =
            "SELECT `Transaction`.TransactionID FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"
        val calendar = increaseDate(chartItem.Date.date, frequency)
        return database.transactionDao.createTransactionsDetailsQuery(
            "$transactionsQuery UNION $splitsQuery",
            listOf(
                DateTypeConverter.toString(chartItem.Date),
                DateTypeConverter.toString(calendar.atTime(0, 0)),
                DateTypeConverter.toString(chartItem.Date),
                DateTypeConverter.toString(calendar.atTime(0, 0))
            )
        )
    }
}