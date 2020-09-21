package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Reports.Models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportFrequency
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class ProfitAndLossReportViewModel @Inject constructor(database: MoneyWalletDatabase?) : CustomReportViewModel(database!!) {
    override fun getReportSettings(): Array<ReportSettings?>? {
        return arrayOf(
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
                ReportSettings.Receivers, ReportSettings.Categories, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
                ReportSettings.Tags
        )
    }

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
                getCurrencyRateStatementForCurrency(currency.id.toString()))
        val items: MutableList<ProfitAndLossChartItem> = ArrayList()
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
            //Profit
            var cursor = database.query(String.format("SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount>0) %s", currencyStatement, transactionsConditions), arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date)))
            var psum = BigDecimal.ZERO
            if (cursor.moveToNext()) {
                psum = psum.add(BigDecimal.valueOf(cursor.getDouble(0)))
            }
            cursor.close()
            cursor = database.query(String.format("SELECT TOTAL(Split.Amount * (%s)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (\"Transaction\".Date<?) AND (Split.Amount>0) %s", currencyStatement, splitsConditions), arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date)))
            if (cursor.moveToNext()) {
                psum = psum.add(BigDecimal.valueOf(cursor.getDouble(0)))
            }
            cursor.close()
            //Loss
            cursor = database.query(String.format("SELECT TOTAL(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount<0) %s", currencyStatement, transactionsConditions), arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date)))
            var lsum = BigDecimal.ZERO
            if (cursor.moveToNext()) {
                lsum = lsum.add(BigDecimal.valueOf(cursor.getDouble(0)))
            }
            cursor.close()
            cursor = database.query(String.format("SELECT TOTAL(Split.Amount * (%s)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (\"Transaction\".Date<?) AND (Split.Amount<0) %s", currencyStatement, splitsConditions), arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date)))
            if (cursor.moveToNext()) {
                lsum = lsum.add(BigDecimal.valueOf(cursor.getDouble(0)))
            }
            //Diff
            if (psum.compareTo(BigDecimal.ZERO) != 0 && lsum.compareTo(BigDecimal.ZERO) != 0) {
                val item = ProfitAndLossChartItem()
                item.Date = dates[0]
                item.Title = sdf.format(item.Date)
                item.Profit = psum
                item.ProfitText = currency.amountToText(psum)
                item.Loss = lsum
                item.LossText = currency.amountToText(lsum)
                item.Value = psum.add(lsum)
                item.ValueText = currency.amountToText(item.Value)
                items.add(item)
            }
            setProgress(100 - ((dates[1]!!.time - date.time) / total * 100).toInt())
            dates[0] = date
        }
        setResults(items)

        //Calculating total value
        var totalValue = BigDecimal.ZERO
        for (i in items.indices) {
            totalValue = totalValue.add(items[i].Value)
        }
        updateTotalValueText(currency.amountToText(totalValue))
    }

    override fun hasBarView(): Boolean {
        return true
    }

    override fun hasListView(): Boolean {
        return true
    }
}