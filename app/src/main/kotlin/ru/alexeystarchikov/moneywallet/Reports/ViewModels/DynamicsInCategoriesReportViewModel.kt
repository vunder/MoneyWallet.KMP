package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Reports.Models.*
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class DynamicsInCategoriesReportViewModel @Inject constructor(database: MoneyWalletDatabase?) : CustomReportViewModel(database!!) {
    override fun updateInternal() {
        if (database.transactionDao.noTransactions()) return

        //Categories
        val categoryIds = configuration.categories
        val categories: List<Category>
        if (categoryIds == null) {
            //Getting top frequent categories
            categories = database.categoryDao.getTopFrequentCategories(5)
            if (categories.isEmpty()) return
        } else {
            categories = ArrayList()
            for (categoryId in categoryIds) {
                val category = database.categoryDao[categoryId]
                if (category != null) {
                    categories.add(category)
                }
            }
        }
        //Date range
        val dates = arrayOfNulls<Date>(2)
        if (!configuration.isAllTheTime(dateRange)) {
            configuration.getDateRange(dates, dateRange)
        } else {
            getAllDateRange(dates)
        }
        //Currency
        val currencyId = configuration.currencyId
        val currency = if (currencyId > -1) database.currencyDao[currencyId] else database.currencyDao.mainCurrency
        currency!!.setPreserveDecimals(preserveDecimals)
        val currencyStatement = if (currency.isMain) currencyRateStatement else String.format(
                "(%s) / (%s)",
                currencyRateStatement,
                getCurrencyRateStatementForCurrency(currency.id.toString()))
        val transactionsConditions = StringBuilder()
        transactionsConditions.append("(`Transaction`.CategoryCategoryID IN (%s))")
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        transactionsConditions.append(" AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitConditions = StringBuilder()
        splitConditions.append("(Split.CategoryCategoryID IN (%s))")
        splitConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        splitConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        applyAccountsFilter(splitConditions)
        applyReceiversFilter(splitConditions)
        applyProjectsFilter(splitConditions, "Split.ProjectProjectID")
        applyConfirmationFilter(splitConditions)
        val items: MutableList<ChartItem> = ArrayList()
        var sdf = SimpleDateFormat.getDateInstance(SimpleDateFormat.SHORT, Locale.getDefault())
        sdf = when (frequency) {
            ReportFrequency.Day, ReportFrequency.Week -> //                sdf = new SimpleDateFormat("d MMMM", Locale.getDefault());
                DateFormat.getDateInstance(DateFormat.SHORT)
            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year -> SimpleDateFormat("yyyy", Locale.getDefault())
        }
        for (i in categories.indices) {
            val (id, name) = categories[i]
            val transactionsQuery = "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${String.format(transactionsConditions.toString(), id)}"
            val splitsQuery = "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${String.format(splitConditions.toString(), id)}"
            if (!configuration.isAllTheTime(dateRange)) {
                configuration.getDateRange(dates, dateRange)
            } else {
                getAllDateRange(dates)
            }
            val totalDate = dates[1]!!.time.toFloat() - dates[0]!!.time
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.time = dates[0]!!
            val chartItem = DynamicsInCategoryChartItem()
            chartItem.Id = id
            chartItem.Title = name
            while (dates[0]!! < dates[1]) {
                when (frequency) {
                    ReportFrequency.Day -> calendar.add(Calendar.DATE, 1)
                    ReportFrequency.Week -> calendar.add(Calendar.DATE, 7)
                    ReportFrequency.Month -> calendar.add(Calendar.MONTH, 1)
                    ReportFrequency.Year -> calendar.add(Calendar.YEAR, 1)
                }
                val date = calendar.time
                var sum = database.query(
                        transactionsQuery,
                        arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date)))
                        .use { cursor ->
                            if (cursor.moveToNext())
                                BigDecimal.valueOf(cursor.getDouble(0))
                            else
                                BigDecimal.ZERO
                        }
                sum = sum.add(database.query(
                        splitsQuery,
                        arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date)))
                        .use { cursor ->
                            if (cursor.moveToNext())
                                BigDecimal.valueOf(cursor.getDouble(0))
                            else
                                BigDecimal.ZERO
                        })
                val item = ChartItem()
                item.Id = chartItem.months.size + 1
                item.Date = dates[0]
                item.Value = sum
                item.Title = sdf.format(dates[0]!!)
                item.ValueText = currency.amountToText(sum)
                chartItem.months.add(item)
                dates[0] = date
                val dateProgress = 1 - (dates[1]!!.time - date.time) / totalDate
                val categoryProgress = i.toFloat() / categories.size
                setProgress((100 * (categoryProgress + dateProgress / categories.size)).toInt())
            }
            items.add(chartItem)
        }
        setResults(items)
    }

    override fun getReportSettings(): Array<ReportSettings?>? {
        return arrayOf(
                ReportSettings.SeveralCategories,
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
                ReportSettings.Receivers, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
                ReportSettings.Tags
        )
    }

    override val defaultDateRange: ReportDateRange
        get() = ReportDateRange.HalfYear

    override fun hasBarView(): Boolean {
        return true
    }
}