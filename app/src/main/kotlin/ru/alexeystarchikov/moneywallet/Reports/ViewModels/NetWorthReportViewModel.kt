package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportFrequency
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class NetWorthReportViewModel @Inject constructor(database: MoneyWalletDatabase?) : CustomReportViewModel(database!!) {
    override fun updateInternal() {
        if (database.transactionDao.noTransactions()) return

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
        val transactionsConditions = StringBuilder()
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        val hasCategories = applyCategoriesFilter(transactionsConditions, "Transaction")
        val hasProjects = applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        val splitsConditions = StringBuilder()
        if (hasCategories || hasProjects) {
            transactionsConditions.append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)").append("\n")
        }
        val currencyStatement = if (currency.isMain) currencyRateStatement else String.format(
                "(%s) / (%s)",
                currencyRateStatement,
                getCurrencyRateStatementForCurrency(currency.id.toString()))

        //Getting initial value
        var sum = database.query(
                String.format(
                        "SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date<?) %s",
                        currencyStatement, transactionsConditions),
                arrayOf(DateTypeConverter.toString(dates[0]))).use { cursor ->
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
                    String.format(
                            "SELECT total(Split.Amount * (%s)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date<?) %s",
                            currencyStatement, splitsConditions),
                    arrayOf(DateTypeConverter.toString(dates[0]))).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            })
        }
        val items: MutableList<ChartItem> = ArrayList()
        val total = dates[1]!!.time - dates[0]!!.time.toDouble()
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = dates[0]!!
        var sdf = SimpleDateFormat.getDateInstance(SimpleDateFormat.SHORT, Locale.getDefault())
        sdf = when (frequency) {
            ReportFrequency.Day, ReportFrequency.Week -> SimpleDateFormat("d MMMM", Locale.getDefault())
            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year -> SimpleDateFormat("yyyy", Locale.getDefault())
        }
        while (dates[0]!! < dates[1]) {
            when (frequency) {
                ReportFrequency.Day -> calendar.add(Calendar.DATE, 1)
                ReportFrequency.Week -> calendar.add(Calendar.DATE, 7)
                ReportFrequency.Month -> calendar.add(Calendar.MONTH, 1)
                ReportFrequency.Year -> calendar.add(Calendar.YEAR, 1)
            }
            val date = calendar.time
            //Transactions
            sum = sum.add(database.query(
                    String.format(
                            "SELECT TOTAL(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date>=?) AND (Date<?) %s",
                            currencyStatement, transactionsConditions),
                    arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            })
            //Splits
            if (hasCategories || hasProjects) {
                sum = sum.add(database.query(
                        String.format(
                                "SELECT TOTAL(Split.Amount * (%s)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date>=?) AND (Date<?) %s",
                                currencyStatement, splitsConditions),
                        arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                    if (cursor.moveToNext())
                        BigDecimal.valueOf(cursor.getDouble(0))
                    else
                        BigDecimal.ZERO
                })
            }
            //Creating chart item
            if (sum.compareTo(BigDecimal.ZERO) != 0) {
                val item = ChartItem()
                item.Id = items.size
                item.Date = dates[0]
                item.Value = sum
                item.Title = sdf.format(item.Date)
                item.ValueText = currency.amountToText(item.Value)
                items.add(item)
                val index = items.size - 3
                if (index > 0 && items[index].Value.compareTo(items[index + 1].Value) == 0 && items[index + 1].Value.compareTo(items[index + 2].Value) == 0) {
                    items.removeAt(index)
                }
            }
            setProgress(100 - ((dates[1]!!.time - date.time) / total * 100).toInt())
            dates[0] = date
        }
        setResults(items)
    }

    override fun getReportSettings(): Array<ReportSettings?>? {
        return arrayOf(
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
                ReportSettings.Receivers, ReportSettings.Categories, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
                ReportSettings.Tags
        )
    }

    override val defaultDateRange: ReportDateRange
        get() = ReportDateRange.Year

    override fun hasLineView(): Boolean {
        return true
    }

    override fun hasListView(): Boolean {
        return true
    }
}