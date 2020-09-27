package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Reports.Models.ProfitAndLossChartItem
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
            var psum = database.query("SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount>0) $transactionsConditions", arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            var pCount = database.query("SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount>0) $transactionsConditions", arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            psum += database.query("SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount>0) $splitsConditions", arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            pCount += database.query("SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount>0) $splitsConditions", arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            //Loss
            var lsum = database.query("SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount<0) $transactionsConditions", arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            var lCount = database.query("SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount<0) $transactionsConditions", arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            lsum += database.query("SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount<0) $splitsConditions", arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            lCount += database.query("SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount<0) $splitsConditions", arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            //Diff
            if ((pCount + lCount) > 0) {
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
        val totalValue = items.sumOf { x -> x.Value }
        updateTotalValueText(currency.amountToText(totalValue))
    }

    override fun hasBarView(): Boolean {
        return true
    }

    override fun hasListView(): Boolean {
        return true
    }

    override val defaultDateRange: ReportDateRange
        get() = ReportDateRange.Year
}