package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

class ProfitAndLossReportViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor
) : CustomReportViewModel(database, preferenceAccessor), ReportItemTransaction {
    override fun getReportSettings(): Array<ReportSettings> {
        return arrayOf(
            ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
            ReportSettings.Receivers, ReportSettings.Categories, ReportSettings.Projects,
            ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
            ReportSettings.Tags
        )
    }

    override suspend fun updateInternal(currency: Currency) {
        if (database.transactionDao.noTransactions()) return

        //Date range
        val dates = arrayOfNulls<Date>(2)
        getDateRange(dates)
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
            getCurrencyRateStatementForCurrency(currency.id.asString())
        )
        val items = ArrayList<ProfitAndLossChartItem>()
        val total = dates[1]!!.time - dates[0]!!.time.toDouble()
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = dates[0]!!
        val sdf = when (frequency) {
            ReportFrequency.Day, ReportFrequency.Week ->
                SimpleDateFormat("d MMMM", Locale.getDefault())

            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year, ReportFrequency.CustomYear ->
                SimpleDateFormat("yyyy", Locale.getDefault())
        }
        while (dates[0]!! < dates[1]) {
            increaseDate(calendar, frequency)
            val date = calendar.time
            //Profit
            var psum = database.query(
                "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount>0) $transactionsConditions",
                arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))
            ).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            var pCount = database.query(
                "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount>0) $transactionsConditions",
                arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))
            ).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            psum += database.query(
                "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount>0) $splitsConditions",
                arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))
            ).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            pCount += database.query(
                "SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount>0) $splitsConditions",
                arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))
            ).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            //Loss
            var lsum = database.query(
                "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount<0) $transactionsConditions",
                arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))
            ).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            var lCount = database.query(
                "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (`Transaction`.Amount<0) $transactionsConditions",
                arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))
            ).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            lsum += database.query(
                "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount<0) $splitsConditions",
                arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))
            ).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            lCount += database.query(
                "SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Split.Amount<0) $splitsConditions",
                arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))
            ).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            //Diff
            if ((pCount + lCount) > 0) {
                val item = ProfitAndLossChartItem()
                item.Date = dates[0]!!
                item.Title = sdf.format(item.Date)
                item.profit = psum
                item.profitText = currency.amountToText(psum)
                item.loss = lsum
                item.lossText = currency.amountToText(lsum)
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

    override fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery {
        val transactionsConditions = StringBuilder()
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        val splitsConditions = StringBuilder()
        applyAccountsFilter(splitsConditions)
        applyReceiversFilter(splitsConditions)
        applyCategoriesFilter(splitsConditions, "Split")
        applyProjectsFilter(splitsConditions, "Split")
        applyConfirmationFilter(splitsConditions)
        splitsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        val startDate = chartItem.Date
        val calendar = Calendar.getInstance(Locale.getDefault()).apply { time = startDate }
        when (frequency) {
            ReportFrequency.Day -> calendar.add(Calendar.DATE, 1)
            ReportFrequency.Week -> calendar.add(Calendar.DATE, 7)
            ReportFrequency.Month -> calendar.add(Calendar.MONTH, 1)
            ReportFrequency.Year, ReportFrequency.CustomYear ->
                calendar.add(Calendar.YEAR, 1)
        }
        val endDate = calendar.time
        val transactionsQuery =
            "SELECT `Transaction`.TransactionID FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) $transactionsConditions"
        val splitsQuery =
            "SELECT `Transaction`.TransactionID FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) $splitsConditions"
        return SimpleSQLiteQuery(
            "WITH TrdIds AS (SELECT DISTINCT TransactionID FROM ($transactionsQuery UNION $splitsQuery)) " +
                    "SELECT t.*, EXISTS(SELECT 1 FROM Split WHERE ParentTransactionTransactionID=t.TransactionID) as HasSplits, (TransactionLocation.TransactionLocationID IS NOT NULL) as HasLocation, EXISTS(SELECT 1 FROM TransactionImage WHERE ParentTransactionTransactionID=t.TransactionID) as HasImages, Account.Name AS AccountName, Account.Type AS AccountType, Account.CurrencyCurrencyID AS AccountCurrencyID, Receiver.Name AS ReceiverName, Category.FullName AS CategoryName, Project.FullName AS ProjectName, OtherAccount.Name AS OtherAccountName, OtherAccount.Type AS OtherAccountType FROM `Transaction` t " +
                    "JOIN TrdIds ON TrdIds.TransactionID=t.TransactionID " +
                    "LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=t.TransactionID JOIN Account ON Account.AccountID=t.AccountAccountID LEFT JOIN Receiver ON Receiver.ReceiverID=t.ReceiverReceiverID LEFT JOIN Category ON Category.CategoryID=t.CategoryCategoryID LEFT JOIN Project ON Project.ProjectID=t.ProjectProjectID LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID LEFT JOIN Account OtherAccount ON OtherAccount.AccountID=ot.AccountAccountID " +
                    "ORDER BY t.Date DESC",
            arrayOf<Any>(
                DateTypeConverter.toString(startDate),
                DateTypeConverter.toString(endDate),
                DateTypeConverter.toString(startDate),
                DateTypeConverter.toString(endDate)
            )
        )
    }
}
