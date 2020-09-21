package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Receiver
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class ReceiversReportViewModel @Inject constructor(database: MoneyWalletDatabase?) : CustomReportViewModel(database!!), ReportItemTransaction {
    override fun getReportSettings(): Array<ReportSettings?>? {
        return arrayOf(
                ReportSettings.AtLeastOneReceiver, ReportSettings.Dates, ReportSettings.Accounts,
                ReportSettings.Categories, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
                ReportSettings.Tags
        )
    }

    override fun updateInternal() {
        if (database.transactionDao.noTransactions()) return

        //Receivers
        val receiverIds = configuration.receivers
        val receivers: MutableList<Receiver>
        if (receiverIds == null) {
            receivers = database.receiverDao.all().toMutableList()
        } else {
            receivers = ArrayList()
            for (receiverId in receiverIds) {
                val receiver = database.receiverDao[receiverId]
                if (receiver != null) {
                    receivers.add(receiver)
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
        val transactionsConditions = StringBuilder("`Transaction`.ReceiverReceiverID=?")
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        applyAccountsFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        val currencyStatement = if (currency.isMain) currencyRateStatement else String.format(
                "(%s) / (%s)",
                currencyRateStatement,
                getCurrencyRateStatementForCurrency(currency.id.toString()))
        val transactionsQuery = String.format("SELECT TOTAL(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", currencyStatement, transactionsConditions)
        val transactionsCountQuery = String.format("SELECT COUNT(*) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", transactionsConditions)
        val items: MutableList<ChartItem> = ArrayList()
        for (i in receivers.indices) {
            val receiver = receivers[i]
            val item = ChartItem()
            item.Id = receiver.id
            item.Title = receiver.name
            item.Value = database.query(transactionsQuery, arrayOf(receiver.id, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1]))).use { cursor ->
                var sum = BigDecimal.ZERO
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)))
                }
                sum
            }
            item.ValueText = currency.amountToText(item.Value)
            item.count = database.query(transactionsCountQuery, arrayOf(receiver.id, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1]))).use { cursor ->
                if (cursor.moveToNext())
                    cursor.getInt(0)
                else
                    0
            }
            items.add(item)
            setProgress((i.toDouble() / receivers.size * 100).toInt())
        }

        //Removing items with zero values
        var i = 0
        while (i < items.size) {
            val item = items[i]
            if (item.count == 0) {
                items.removeAt(i)
                receivers.removeAt(i)
            } else {
                ++i
            }
        }

//        Collections.sort(items) { i1: ChartItem, i2: ChartItem -> i2.Value.abs().compareTo(i1.Value.abs()) }
        items.sortByDescending { x -> x.Value.abs() }
        setResults(items)

        //Calculating total value
        val totalValue = items.sumOf { x -> x.Value }
        updateTotalValueText(currency.amountToText(totalValue))
    }

    override fun hasListView(): Boolean {
        return true
    }

    override fun hasPieView(): Boolean {
        return true
    }

    override fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery {
        val transactionsConditions = StringBuilder("(`Transaction`.ReceiverReceiverID=?)")
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        applyAccountsFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        val transactionsQuery = String.format("SELECT `Transaction`.* FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", transactionsConditions)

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