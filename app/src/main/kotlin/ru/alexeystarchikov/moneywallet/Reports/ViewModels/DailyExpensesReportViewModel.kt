package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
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

class DailyExpensesReportViewModel @Inject constructor(database: MoneyWalletDatabase?) : CustomReportViewModel(database!!), ReportItemTransaction {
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
        val transactionsConditions = StringBuilder("(`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.OtherTransactionTransactionID IS NULL) AND (`Transaction`.Amount<0)")
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        transactionsConditions.append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsConditions = StringBuilder("(`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.OtherTransactionTransactionID IS NULL) AND (Split.Amount<0)")
        applyAccountsFilter(splitsConditions)
        applyReceiversFilter(splitsConditions)
        applyCategoriesFilter(splitsConditions, "Split")
        applyProjectsFilter(splitsConditions, "Split")
        applyConfirmationFilter(splitsConditions)
        val currencyStatement =
                if (currency.isMain)
                    currencyRateStatement
                else
                    "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.toString())})"
        val transactionsQuery = "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val transactionsCountQuery = "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val splitsQuery = "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"
        val splitsCountQuery = "SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"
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
            var sum = database.query(transactionsQuery, arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            val transactionsCount = database.query(transactionsCountQuery, arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            //Splits
            sum += database.query(splitsQuery, arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            val splitsCount = database.query(splitsCountQuery, arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            //Creating chart item
            if ((transactionsCount + splitsCount) > 0) {
                val item = ChartItem()
                item.Date = dates[0]
                item.Value = sum.abs()
                item.Title = sdf.format(item.Date)
                item.ValueText = currency.amountToText(item.Value)
                item.count = transactionsCount + splitsCount
                items.add(item)
                val index = items.size - 3
                if (index > 0 && items[index].Value.compareTo(items[index + 1].Value) == 0 && items[index + 1].Value.compareTo(items[index + 2].Value) == 0) {
                    items.removeAt(index)
                }
            }
            if (total > 0) {
                setProgress(100 - ((dates[1]!!.time - date.time) / total * 100).toInt())
            }
            dates[0] = date
        }
        setResults(items)

        //Calculating total value
        val totalValue = items.sumOf { x -> x.Value }
        updateTotalValueText(currency.amountToText(totalValue))
    }

    override fun getReportSettings(): Array<ReportSettings?>? {
        return arrayOf(
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
                ReportSettings.Receivers, ReportSettings.Categories, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
                ReportSettings.Tags
        )
    }

    override fun hasLineView(): Boolean {
        return true
    }

    override fun hasListView(): Boolean {
        return true
    }

    override val defaultDateRange: ReportDateRange
        get() = ReportDateRange.HalfYear

    override fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery {
        val transactionsConditions = StringBuilder("(`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.OtherTransactionTransactionID IS NULL) AND (`Transaction`.Amount<0)")
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        transactionsConditions.append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsConditions = StringBuilder("(`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.OtherTransactionTransactionID IS NULL) AND (Split.Amount<0)")
        applyAccountsFilter(splitsConditions)
        applyReceiversFilter(splitsConditions)
        applyCategoriesFilter(splitsConditions, "Split")
        applyProjectsFilter(splitsConditions, "Split")
        applyConfirmationFilter(splitsConditions)
        val transactionsQuery = "SELECT `Transaction`.* FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val splitsQuery = "SELECT `Transaction`.* FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = chartItem.Date
        when (frequency) {
            ReportFrequency.Day -> calendar.add(Calendar.DATE, 1)
            ReportFrequency.Week -> calendar.add(Calendar.DATE, 7)
            ReportFrequency.Month -> calendar.add(Calendar.MONTH, 1)
            ReportFrequency.Year -> calendar.add(Calendar.YEAR, 1)
        }
        return SimpleSQLiteQuery(
                "SELECT * FROM ($transactionsQuery UNION $splitsQuery) GROUP BY TransactionID ORDER BY Date DESC",
                arrayOf<Any>(
                        DateTypeConverter.toString(chartItem.Date),
                        DateTypeConverter.toString(calendar.time),
                        DateTypeConverter.toString(chartItem.Date),
                        DateTypeConverter.toString(calendar.time)
                )
        )
    }
}