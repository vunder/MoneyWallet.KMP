package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Tag
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class TagsReportViewModel @Inject constructor(database: MoneyWalletDatabase?) : CustomReportViewModel(database!!), ReportItemTransaction {
    override fun updateInternal() {
        if (database.transactionDao.noTransactions()) return

        //Receivers
        val tagIds = configuration.tags
        val tags: MutableList<Tag>
        if (tagIds == null) {
            tags = database.tagDao.all().toMutableList()
        } else {
            tags = ArrayList()
            for (tagId in tagIds) {
                val tag = database.tagDao[tagId]
                if (tag != null) {
                    tags.add(tag)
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
                getCurrencyRateStatementForCurrency(currency.id.toString()))
        val transactionsQuery = String.format("SELECT TOTAL(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID INNER JOIN TagTransaction ON TagTransaction.TransactionId=`Transaction`.TransactionID WHERE %s", currencyStatement, transactionsConditions)
        val transactionsCountQuery = String.format("SELECT COUNT(*) FROM `Transaction` INNER JOIN TagTransaction ON TagTransaction.TransactionId=`Transaction`.TransactionID WHERE %s", transactionsConditions)
        val items = ArrayList<ChartItem>()
        for (i in tags.indices) {
            val tag = tags[i]
            //Transactions
            val item = ChartItem()
            item.Id = tag.id
            item.Title = tag.name
            item.Value = database.query(transactionsQuery, arrayOf(tag.id, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1]))).use { cursor ->
                var sum = BigDecimal.ZERO
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)))
                }
                sum
            }
            item.ValueText = currency.amountToText(item.Value)
            item.count = database.query(transactionsCountQuery, arrayOf(tag.id, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1]))).use { cursor ->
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

    override fun getReportSettings(): Array<ReportSettings?>? {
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
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        val transactionsQuery = String.format("SELECT `Transaction`.* FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID INNER JOIN TagTransaction ON TagTransaction.TransactionId=`Transaction`.TransactionID WHERE %s", transactionsConditions)

        //Date range
        val dates = arrayOfNulls<Date>(2)
        if (!configuration.isAllTheTime(dateRange)) {
            configuration.getDateRange(dates, dateRange)
        } else {
            getAllDateRange(dates)
        }
        return SimpleSQLiteQuery(
                transactionsQuery, arrayOf<Any>(
                chartItem.Id,
                DateTypeConverter.toString(dates[0]),
                DateTypeConverter.toString(dates[1])
        ))
    }
}