package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import androidx.sqlite.db.SupportSQLiteQuery
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class TagsReportViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    configLoader: ReportConfigLoader
) : CustomReportViewModel(database, preferenceAccessor, configLoader), ReportItemTransaction {
    override suspend fun updateInternal(currency: Currency) {
        if (database.transactionDao.noTransactions()) return

        //Tags
        val tags = (
                configuration.tags?.mapNotNull { database.tagDao[it] }
                    ?: database.tagDao.all()
                )
            .sortedBy { it.name }
            .toMutableList()
        //Date range
        val dates = arrayOfNulls<Date>(2)
        getDateRange(dates)
        val transactionsConditions = StringBuilder("(TagTransaction.TagId=?)")
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        val currencyStatement = if (currency.isMain) currencyRateStatement else String.format(
            "(%s) / (%s)",
            currencyRateStatement,
            getCurrencyRateStatementForCurrency(currency.id.asString())
        )
        val transactionsQuery =
            "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID INNER JOIN TagTransaction ON TagTransaction.TransactionId=`Transaction`.TransactionID WHERE $transactionsConditions"
        val transactionsCountQuery =
            "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` INNER JOIN TagTransaction ON TagTransaction.TransactionId=`Transaction`.TransactionID WHERE $transactionsConditions"
        val items = ArrayList<ChartItem>()
        for (i in tags.indices) {
            val tag = tags[i]
            //Transactions
            val item = ChartItem(
                Id = tag.id,
                Title = tag.name
            )
            item.Value = database.query(
                transactionsQuery,
                arrayOf(
                    tag.id.asString(),
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(dates[1])
                )
            ).use { cursor ->
                var sum = BigDecimal.ZERO
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)))
                }
                sum
            }
            item.ValueText = currency.amountToText(item.Value)
            item.count = database.query(
                transactionsCountQuery,
                arrayOf(
                    tag.id.asString(),
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(dates[1])
                )
            ).use { cursor ->
                if (cursor.moveToNext())
                    cursor.getInt(0)
                else
                    0
            }
            items.add(item)
            setProgress((i.toDouble() / tags.size * 100).toInt())
        }

        //Removing items with zero values
        var i = 0
        while (i < items.size) {
            val item = items[i]
            if (item.count == 0) {
                items.removeAt(i)
                tags.removeAt(i)
            } else {
                ++i
            }
        }
        setResults(items)

        //Calculating total value
        val totalValue = items.sumOf { x -> x.Value }
        updateTotalValueText(currency.amountToText(totalValue))
    }

    override fun getReportSettings(): Array<ReportSettings> {
        return arrayOf(
            ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.AtLeastOneTag,
            ReportSettings.Accounts, ReportSettings.Receivers, ReportSettings.Categories,
            ReportSettings.Projects, ReportSettings.TransactionConfirmStatus,
            ReportSettings.ReportCurrency
        )
    }

    override fun hasBarView(): Boolean {
        return true
    }

    override fun hasListView(): Boolean {
        return true
    }

    override fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery {
        val transactionsConditions = StringBuilder("(TagTransaction.TagId=?)")
        transactionsConditions.append(" AND (`t`.Date>=?) AND (`t`.Date<?)")
        applyAccountsFilter(transactionsConditions, "t")
        applyReceiversFilter(transactionsConditions, "t")
        applyCategoriesFilter(transactionsConditions, "t")
        applyProjectsFilter(transactionsConditions, "t")
        applyConfirmationFilter(transactionsConditions, "t")

        val dates = arrayOfNulls<Date>(2)
        getDateRange(dates)

        return database.transactionDao.createTransactionsDetailsQuery(
            "SELECT t.TransactionID FROM `Transaction` t JOIN TagTransaction ON TagTransaction.TransactionId=t.TransactionID WHERE $transactionsConditions",
            listOf(
                chartItem.Id.asString(),
                DateTypeConverter.toString(dates[0]),
                DateTypeConverter.toString(dates[1])
            )
        )
    }
}
