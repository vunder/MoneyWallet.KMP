package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Reports.models.*
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class AccountBalanceReportViewModel @Inject constructor(database: MoneyWalletDatabase) : CustomReportViewModel(database) {
    override fun updateInternal() {
        if (database.transactionDao.noTransactions()) return

        //Date range
        val dates = arrayOfNulls<Date>(2)
        if (!configuration.isAllTheTime(dateRange)) {
            configuration.getDateRange(dates, dateRange)
        } else {
            getAllDateRange(dates)
        }
        //Accounts
        val accounts = configuration.accounts
                ?: database.accountDao.all().filter { it.isOpen }.take(3).map { it.id }.toIntArray()
        if (accounts.isEmpty()) return
        //Currency
        val currencyId = configuration.currencyId
        val currency = if (currencyId > -1) database.currencyDao[currencyId] else database.currencyDao.mainCurrency
        currency!!.setPreserveDecimals(preserveDecimals)
        val transactionsConditions = StringBuilder()
        val splitsConditions = StringBuilder()
        applyReceiversFilter(transactionsConditions)
        val hasCategories = applyCategoriesFilter(transactionsConditions, "Transaction")
        val hasProjects = applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        if (hasCategories || hasProjects) {
            transactionsConditions.append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)").append("\n")
            applyReceiversFilter(splitsConditions)
            applyCategoriesFilter(splitsConditions, "Split")
            applyProjectsFilter(splitsConditions, "Split")
            applyConfirmationFilter(splitsConditions)
        }
        val currencyStatement =
                if (currency.isMain)
                    currencyRateStatement
                else
                    "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.toString())})"
        val sdf = when (frequency) {
            ReportFrequency.Day, ReportFrequency.Week -> SimpleDateFormat("d MMMM", Locale.getDefault())
            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year -> SimpleDateFormat("yyyy", Locale.getDefault())
        }
        val items: MutableList<AccountChartItem> = ArrayList()
        val sd = dates[0]
        for (accountId in accounts) {
            val (_, name) = database.accountDao[accountId] ?: continue
            dates[0] = sd
            val chartItem = AccountChartItem(accountId, name)
            var sum = database.query(
                    "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (AccountAccountID=?) AND (Date<?) $transactionsConditions",
                    arrayOf(accountId, DateTypeConverter.toString(dates[0]))).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            if (hasCategories || hasProjects) {
                sum = sum.add(database.query(
                        "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.AccountAccountID=?) AND (Date<?) $splitsConditions",
                        arrayOf(accountId, DateTypeConverter.toString(dates[0]))).use { cursor ->
                    if (cursor.moveToNext())
                        BigDecimal.valueOf(cursor.getDouble(0))
                    else
                        BigDecimal.ZERO
                })
            }
            val total = dates[1]!!.time - dates[0]!!.time.toDouble()
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.time = dates[0]!!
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
                        "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (AccountAccountID=?) AND (Date>=?) AND (Date<?) $transactionsConditions",
                        arrayOf(accountId, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                    if (cursor.moveToNext())
                        BigDecimal.valueOf(cursor.getDouble(0))
                    else
                        BigDecimal.ZERO
                })
                //Splits
                if (hasCategories || hasProjects) {
                    sum = sum.add(database.query(
                            "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.AccountAccountID=?) AND (Date>=?) AND (Date<?) $splitsConditions",
                            arrayOf(accountId, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                        if (cursor.moveToNext())
                            BigDecimal.valueOf(cursor.getDouble(0))
                        else
                            BigDecimal.ZERO
                    })
                }
                // Creating chart item
                // Do not adding zero values, except chart already have some data
                if (sum.compareTo(BigDecimal.ZERO) != 0 || chartItem.data.isNotEmpty()) {
                    val item = ChartItem()
                    item.Date = dates[0]!!
                    item.Value = sum
                    item.Title = sdf.format(item.Date)
                    item.ValueText = currency.amountToText(item.Value)
                    chartItem.data.add(item)
                    val index = chartItem.data.size - 3
                    if (index > 0 && chartItem.data[index].Value.compareTo(chartItem.data[index + 1].Value) == 0 && chartItem.data[index + 1].Value.compareTo(chartItem.data[index + 2].Value) == 0) {
                        // If three last point in a row have the same values - removing middle one
                        chartItem.data.removeAt(index + 1)
                    }
                }
                setProgress(100 - ((dates[1]!!.time - date.time) / total / accounts.size * 100).toInt())
                dates[0] = date
            }
            items.add(chartItem)
        }
        setResults(items)
    }

    override fun getReportSettings(): Array<ReportSettings> {
        return arrayOf(
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.SeveralAccounts,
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
}
