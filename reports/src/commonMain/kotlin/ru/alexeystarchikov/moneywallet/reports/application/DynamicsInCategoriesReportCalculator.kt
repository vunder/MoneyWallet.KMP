package ru.alexeystarchikov.moneywallet.reports.application

import androidx.room3.RoomRawQuery
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.format.char
import kotlinx.datetime.minus
import ru.alexeystarchikov.moneywallet.Log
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
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.AmountChange
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilderFactory
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.DynamicsInCategoryChartItem
import ru.alexeystarchikov.moneywallet.reports.models.DynamicsInCategoryItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency

@OptIn(FormatStringsInDatetimeFormats::class)
class DynamicsInCategoriesReportCalculator(
    configuration: ReportConfiguration,
    private val reportQueryConditionBuilderFactory: ReportQueryConditionBuilderFactory,
    database: IMoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    platform: Platform
) : ReportCalculatorBase(configuration, database, preferenceAccessor, platform), ReportCalculator {
    override val defaultDateRange: ReportDateRange = ReportDateRange.HalfYear

    override suspend fun calculate(progress: (Int) -> Unit): ReportCalculationResult {
        if (database.transactionDao.noTransactions())
            return ReportCalculationResult()

        //Categories
        val threeMonthAgoDate = currentLocalDateTime().let {
            it.date.minus(90, DateTimeUnit.DAY).atTime(it.time)
        }
        val categories =
            configuration.categories?.let { database.categoryDao.getList(it).first() }
                ?: database.categoryDao.getTopFrequentCategories(threeMonthAgoDate, 5)

        if (categories.isEmpty())
            return ReportCalculationResult()

        val currency = getCurrency()
        val preserveDecimals = preferenceAccessor.preserveDecimalsFlow.first()
        //Date range
        val dates = getDateRange()
        val reportFirstDate = dates[0]
        dates[0] = decreaseDate(dates[0].date, getFrequency()).atTime(0, 0)
        val currencyStatement =
            if (currency.isMain)
                currencyRateStatement
            else
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(`Transaction`.CategoryCategoryID IN ('%s'))")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyProjectsFilter("Transaction")
            .applyConfirmationFilter()
            .applyTagsFilter()
            .append(" AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val transactionsConditions = transactionsQueryBuilder.build()

        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(Split.CategoryCategoryID IN ('%s'))")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyProjectsFilter("Split")
            .applyConfirmationFilter()
            .applyTagsFilter()
        val splitConditions = splitsQueryBuilder.build()

        val items = ArrayList<ChartItem>()
        val sdf = when (getFrequency()) {
            ReportFrequency.Day, ReportFrequency.Week -> //                sdf = new SimpleDateFormat("d MMMM", Locale.getDefault());
                LocalDateTime.Format { byUnicodePattern(platform.shortDateFormat) }

            ReportFrequency.Month -> LocalDateTime.Format {
                monthName(MonthNames(platform.getShortMonthNames()))
                char(' ')
                yearTwoDigits(2000)
            }

            ReportFrequency.Year, ReportFrequency.CustomYear -> LocalDateTime.Format { year() }
        }
        for (i in categories.indices) {
            val (categoryId, categoryName) = categories[i]
            val transactionsQuery =
                "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${
                    transactionsConditions.replace("%s", categoryId.asString())
                }"
            val splitsQuery =
                "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${
                    splitConditions.replace("%s", categoryId.asString())
                }"
            val totalDate = dates[0].date.daysUntil(dates[1].date).toFloat()
            var calendar = dates[0]
            val chartItem = DynamicsInCategoryChartItem(id = categoryId, title = categoryName)
            var itemStartDate = dates[0]
            while (itemStartDate < dates[1]) {
                calendar = increaseDate(calendar.date, getFrequency()).atTime(0, 0)
                val itemEndDate = calendar
                var sum = database.transactionDao.sumTransactions(
                    RoomRawQuery(transactionsQuery) {
                        it.bindText(1, DateTypeConverter.toString(itemStartDate))
                        it.bindText(2, DateTypeConverter.toString(itemEndDate))
                    }
                )
                sum += database.transactionDao.sumTransactions(
                    RoomRawQuery(splitsQuery) {
                        it.bindText(1, DateTypeConverter.toString(itemStartDate))
                        it.bindText(2, DateTypeConverter.toString(itemEndDate))
                    }
                )
                val change = if (chartItem.months.isNotEmpty())
                    if (chartItem.months.last().Value.isZero())
                        AmountChange.full(sum.subtract(chartItem.months.last().Value))
                    else
                        AmountChange.from(
                            sum.subtract(chartItem.months.last().Value).negate(),
                            chartItem.months.last().Value
                        )
                else
                    AmountChange.full(sum)
                val signText = if (change.isPositive) "-" else "+"
                val item = DynamicsInCategoryItem(
                    title = sdf.format(itemStartDate),
                    date = itemStartDate,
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
                    isPositive = change.isPositive,
                    id = categoryId
                )
                chartItem.months.add(item)
                itemStartDate = itemEndDate
                val dateProgress =
                    (1 - itemEndDate.date.daysUntil(dates[1].date) / totalDate).coerceAtMost(1f)
                val currentCategoryProgress = 1.0 / categories.size * dateProgress
                Log.d("", "dateProgress=$dateProgress category=$i")
                progress((100 * (i.toFloat() / categories.size + currentCategoryProgress)).toInt())
            }
            if (chartItem.months.isNotEmpty() && chartItem.months[0].Date < reportFirstDate)
                chartItem.months.removeAt(0)
            items.add(chartItem)
        }

        return ReportCalculationResult(items)
    }

    override suspend fun createTransactionsQuery(chartItem: ChartItem): RoomRawQuery {
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(`Transaction`.CategoryCategoryID=?)")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyProjectsFilter("Transaction")
            .applyConfirmationFilter()
            .applyTagsFilter()
            .append(" AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")

        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(Split.CategoryCategoryID=?)")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyProjectsFilter("Split")
            .applyConfirmationFilter()
            .applyTagsFilter()

        val startDate = chartItem.Date
        val endDate = increaseDate(chartItem.Date.date, getFrequency()).atTime(0, 0)
        val transactionsQuery =
            "SELECT `Transaction`.TransactionID FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${transactionsQueryBuilder.build()}"
        val splitsQuery =
            "SELECT `Transaction`.TransactionID FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${splitsQueryBuilder.build()}"

        return database.transactionDao.createTransactionsDetailsQuery(
            "$transactionsQuery UNION $splitsQuery",
            SqlParameters().apply {
                add(chartItem.Id.asString())
                add(DateTypeConverter.toString(startDate))
                add(DateTypeConverter.toString(endDate))
                add(chartItem.Id.asString())
                add(DateTypeConverter.toString(startDate))
                add(DateTypeConverter.toString(endDate))
            }
        )
    }
}
