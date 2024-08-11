package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.Reports.models.AccountChartItem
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
import javax.inject.Inject

@HiltViewModel
class AccountBalanceReportViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    configLoader: ReportConfigLoader
) : CustomReportViewModel(database, preferenceAccessor, configLoader) {
    override suspend fun updateInternal(currency: Currency) {
        if (database.transactionDao.noTransactions()) return

        //Date range
        val dates = arrayOfNulls<Date>(2)
        getDateRange(dates)
        //Accounts
        val accounts = configuration.accounts
            ?: database.accountDao.all().filter { it.isOpen }.take(3).map { it.id }
        if (accounts.isEmpty()) return
        //Currency
        val transactionsConditions = StringBuilder()
        val splitsConditions = StringBuilder()
        applyReceiversFilter(transactionsConditions)
        val hasCategories = applyCategoriesFilter(transactionsConditions, "Transaction")
        val hasProjects = applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        if (hasCategories || hasProjects) {
            transactionsConditions.append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
                .append("\n")
            applyReceiversFilter(splitsConditions)
            applyCategoriesFilter(splitsConditions, "Split")
            applyProjectsFilter(splitsConditions, "Split")
            applyConfirmationFilter(splitsConditions)
        }
        val currencyStatement =
            if (currency.isMain)
                currencyRateStatement
            else
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        val sdf = when (frequency) {
            ReportFrequency.Day, ReportFrequency.Week ->
                SimpleDateFormat("d MMMM", Locale.getDefault())

            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year, ReportFrequency.CustomYear ->
                SimpleDateFormat("yyyy", Locale.getDefault())
        }
        val items: MutableList<AccountChartItem> = ArrayList()
        val sd = dates[0]
        for (accountId in accounts) {
            val (_, name) = database.accountDao[accountId] ?: continue
            dates[0] = sd
            val chartItem = AccountChartItem(accountId, name)
            var sum = database.query(
                "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (AccountAccountID=?) AND (Date<?) $transactionsConditions",
                arrayOf(accountId.asString(), DateTypeConverter.toString(dates[0]))
            ).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            if (hasCategories || hasProjects) {
                sum = sum.add(database.query(
                    "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.AccountAccountID=?) AND (Date<?) $splitsConditions",
                    arrayOf(accountId.asString(), DateTypeConverter.toString(dates[0]))
                ).use { cursor ->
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
                increaseDate(calendar, frequency)
                val date = calendar.time
                //Transactions
                sum = sum.add(database.query(
                    "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (AccountAccountID=?) AND (Date>=?) AND (Date<?) $transactionsConditions",
                    arrayOf(
                        accountId.asString(),
                        DateTypeConverter.toString(dates[0]),
                        DateTypeConverter.toString(date)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext())
                        BigDecimal.valueOf(cursor.getDouble(0))
                    else
                        BigDecimal.ZERO
                })
                //Splits
                if (hasCategories || hasProjects) {
                    sum = sum.add(database.query(
                        "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (`Transaction`.AccountAccountID=?) AND (Date>=?) AND (Date<?) $splitsConditions",
                        arrayOf(
                            accountId.asString(),
                            DateTypeConverter.toString(dates[0]),
                            DateTypeConverter.toString(date)
                        )
                    ).use { cursor ->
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
                    if (index > 0 && chartItem.data[index].Value.compareTo(chartItem.data[index + 1].Value) == 0 && chartItem.data[index + 1].Value.compareTo(
                            chartItem.data[index + 2].Value
                        ) == 0
                    ) {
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
