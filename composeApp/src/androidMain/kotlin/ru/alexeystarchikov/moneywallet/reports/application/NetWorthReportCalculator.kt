package ru.alexeystarchikov.moneywallet.reports.application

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
class NetWorthReportCalculator(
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
        val hasCategories = applyCategoriesFilter(transactionsConditions, "Transaction")
        val hasProjects = applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        val splitsConditions = StringBuilder()
        if (hasCategories || hasProjects) {
            transactionsConditions.append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
                .append("\n")
        }
        val currencyStatement =
            if (currency.isMain)
                currencyRateStatement
            else
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        //Getting initial value
        var sum = database.query(
            "SELECT TOTAL(`Transaction`.Amount * (${currencyStatement})) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date<?) $transactionsConditions",
            arrayOf(DateTypeConverter.toString(dates[0]))
        ).use { cursor ->
            if (cursor.moveToNext())
                BigDecimal.valueOf(cursor.getDouble(0))
            else
                BigDecimal.ZERO
        }
        if (hasCategories || hasProjects) {
            applyAccountsFilter(splitsConditions)
            applyReceiversFilter(splitsConditions)
            applyCategoriesFilter(splitsConditions, "Split")
            applyProjectsFilter(splitsConditions, "Split")
            applyConfirmationFilter(splitsConditions)
            sum = sum.add(database.query(
                "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date<?) $splitsConditions",
                arrayOf(DateTypeConverter.toString(dates[0]))
            ).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            })
        }
        val items = ArrayList<ChartItem>()
        val total = dates[0].date.daysUntil(dates[1].date).toFloat()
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
            sum = sum.add(database.query(
                "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date>=?) AND (Date<?) $transactionsConditions",
                arrayOf(
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(calendar)
                )
            ).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            })
            //Splits
            if (hasCategories || hasProjects) {
                sum += database.query(
                    "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date>=?) AND (Date<?) $splitsConditions",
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
            }
            //Creating chart item
            if (sum.compareTo(BigDecimal.ZERO) != 0) {
                val item = ChartItem(
                    Id = Uuid.new(),
                    Date = dates[0],
                    Value = sum,
                    Title = sdf.format(dates[0].toDate()),
                    ValueText = currency.amountToText(sum),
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
        return ReportCalculationResult(items)
    }
}