package ru.alexeystarchikov.moneywallet.reports.application

import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.DynamicsInCategoryChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import java.math.BigDecimal
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class DynamicsInCategoriesReportCalculator(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor
) : ReportCalculatorBase(configuration, database, preferenceAccessor), ReportCalculator {
    override val defaultDateRange: ReportDateRange = ReportDateRange.HalfYear

    override fun calculate(progress: (Int) -> Unit): ReportCalculationResult {
        if (database.transactionDao.noTransactions())
            return ReportCalculationResult()

        //Categories
        val categories =
            configuration.categories?.mapNotNull { database.categoryDao[it] }
                ?: database.categoryDao.getTopFrequentCategories(5)

        if (categories.isEmpty())
            return ReportCalculationResult()

        val currency = getCurrency()
        //Date range
        val dates = getDateRange()
        val currencyStatement = if (currency.isMain) currencyRateStatement else String.format(
            "(%s) / (%s)",
            currencyRateStatement,
            getCurrencyRateStatementForCurrency(currency.id.asString())
        )
        val transactionsConditions = StringBuilder()
        transactionsConditions.append("(`Transaction`.CategoryCategoryID IN ('%s'))")
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        transactionsConditions.append(" AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitConditions = StringBuilder()
        splitConditions.append("(Split.CategoryCategoryID IN ('%s'))")
        splitConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        splitConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        applyAccountsFilter(splitConditions)
        applyReceiversFilter(splitConditions)
        applyProjectsFilter(splitConditions, "Split")
        applyConfirmationFilter(splitConditions)
        val items = ArrayList<ChartItem>()
        val sdf = when (frequency) {
            ReportFrequency.Day, ReportFrequency.Week -> //                sdf = new SimpleDateFormat("d MMMM", Locale.getDefault());
                DateFormat.getDateInstance(DateFormat.SHORT)

            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year, ReportFrequency.CustomYear ->
                SimpleDateFormat("yyyy", Locale.getDefault())
        }
        for (i in categories.indices) {
            val (id, name) = categories[i]
            val transactionsQuery =
                "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${
                    String.format(
                        transactionsConditions.toString(),
                        id.asString()
                    )
                }"
            val splitsQuery =
                "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${
                    String.format(
                        splitConditions.toString(),
                        id.asString()
                    )
                }"
            val totalDate = dates[1].time.toFloat() - dates[0].time
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.time = dates[0]
            val chartItem = DynamicsInCategoryChartItem()
            chartItem.Id = id
            chartItem.Title = name
            var itemStartDate = dates[0]
            while (itemStartDate < dates[1]) {
                increaseDate(calendar, frequency)
                val itemEndDate = calendar.time
                var sum = database.query(
                    transactionsQuery,
                    arrayOf(DateTypeConverter.toString(itemStartDate), DateTypeConverter.toString(itemEndDate))
                )
                    .use { cursor ->
                        if (cursor.moveToNext())
                            BigDecimal.valueOf(cursor.getDouble(0))
                        else
                            BigDecimal.ZERO
                    }
                sum += database.query(
                    splitsQuery,
                    arrayOf(DateTypeConverter.toString(itemStartDate), DateTypeConverter.toString(itemEndDate))
                )
                    .use { cursor ->
                        if (cursor.moveToNext())
                            BigDecimal.valueOf(cursor.getDouble(0))
                        else
                            BigDecimal.ZERO
                    }
                val item = ChartItem()
                item.Id = UUID.randomUUID()
                item.Date = itemStartDate
                item.Value = sum
                item.Title = sdf.format(itemStartDate)
                item.ValueText = currency.amountToText(sum)
                chartItem.months.add(item)
                itemStartDate = itemEndDate
                val dateProgress = 1 - (dates[1].time - itemEndDate.time) / totalDate
                val categoryProgress = i.toFloat() / categories.size
                progress((100 * (categoryProgress + dateProgress / categories.size)).toInt())
            }
            items.add(chartItem)
        }

        return ReportCalculationResult(items)
    }
}