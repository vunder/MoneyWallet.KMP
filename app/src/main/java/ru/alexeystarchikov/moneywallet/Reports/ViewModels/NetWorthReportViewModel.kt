package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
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
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class NetWorthReportViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    configLoader: ReportConfigLoader
) : CustomReportViewModel(database, preferenceAccessor, configLoader) {
    override suspend fun updateInternal(currency: Currency) {
        if (database.transactionDao.noTransactions()) return

        //Date range
        val dates = arrayOfNulls<Date>(2)
        getDateRange(dates)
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
        val total = dates[1]!!.time - dates[0]!!.time.toDouble()
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = dates[0]!!
        val sdf = when (frequency) {
            ReportFrequency.Day, ReportFrequency.Week -> SimpleDateFormat(
                "d MMMM",
                Locale.getDefault()
            )

            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year, ReportFrequency.CustomYear ->
                SimpleDateFormat("yyyy", Locale.getDefault())
        }
        while (dates[0]!! < dates[1]) {
            increaseDate(calendar, frequency)
            val date = calendar.time
            //Transactions
            sum = sum.add(database.query(
                "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date>=?) AND (Date<?) $transactionsConditions",
                arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))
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
                    arrayOf(DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(date))
                ).use { cursor ->
                    if (cursor.moveToNext())
                        BigDecimal.valueOf(cursor.getDouble(0))
                    else
                        BigDecimal.ZERO
                }
            }
            //Creating chart item
            if (sum.compareTo(BigDecimal.ZERO) != 0) {
                val item = ChartItem(Id = UUID.randomUUID())
                item.Id = UUID.randomUUID()
                item.Date = dates[0]!!
                item.Value = sum
                item.Title = sdf.format(item.Date)
                item.ValueText = currency.amountToText(item.Value)
                items.add(item)
                val index = items.size - 3
                if (index > 0 && items[index].Value.compareTo(items[index + 1].Value) == 0 && items[index + 1].Value.compareTo(
                        items[index + 2].Value
                    ) == 0
                ) {
                    items.removeAt(index)
                }
            }
            setProgress(100 - ((dates[1]!!.time - date.time) / total * 100).toInt())
            dates[0] = date
        }
        setResults(items)
    }

    override fun getReportSettings(): Array<ReportSettings> {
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
