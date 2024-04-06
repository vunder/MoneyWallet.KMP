package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.first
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

class ReceiversReportViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor
) : CustomReportViewModel(database, preferenceAccessor), ReportItemTransaction {
    override fun getReportSettings(): Array<ReportSettings> {
        return arrayOf(
            ReportSettings.AtLeastOneReceiver, ReportSettings.Dates, ReportSettings.Accounts,
            ReportSettings.Categories, ReportSettings.Projects,
            ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
            ReportSettings.Tags
        )
    }

    override suspend fun updateInternal(currency: Currency) {
        if (database.transactionDao.noTransactions()) return

        //Receivers
        val receivers =
            (configuration.receivers?.mapNotNull { database.receiverDao[it] }
                ?: database.receiverDao.all.first())
                .toMutableList()
        //Date range
        val dates = arrayOfNulls<Date>(2)
        getDateRange(dates)
        val transactionsConditions = StringBuilder("`Transaction`.ReceiverReceiverID=?")
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        applyAccountsFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        val currencyStatement =
            if (currency.isMain)
                currencyRateStatement
            else
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        val transactionsQuery =
            "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val transactionsCountQuery =
            "SELECT COUNT(*) FROM `Transaction` WHERE $transactionsConditions"
        val items = ArrayList<ChartItem>()
        for (i in receivers.indices) {
            val receiver = receivers[i]
            val item = ChartItem()
            item.Id = receiver.id
            item.Title = receiver.name
            item.Value = database.query(
                transactionsQuery,
                arrayOf(
                    receiver.id.asString(),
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
                    receiver.id.asString(),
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
        val transactionsConditions = StringBuilder("(t.ReceiverReceiverID=?)")
        transactionsConditions.append(" AND (t.Date>=?) AND (t.Date<?)")
        applyAccountsFilter(transactionsConditions, "t")
        applyCategoriesFilter(transactionsConditions, "t")
        applyProjectsFilter(transactionsConditions, "t")
        applyConfirmationFilter(transactionsConditions, "t")
        applyTagsFilter(transactionsConditions, "t")
        val transactionsQuery =
            "SELECT t.*, EXISTS(SELECT 1 FROM Split WHERE ParentTransactionTransactionID=t.TransactionID) as HasSplits, (TransactionLocation.TransactionLocationID IS NOT NULL) as HasLocation, EXISTS(SELECT 1 FROM TransactionImage WHERE ParentTransactionTransactionID=t.TransactionID) as HasImages, Account.Name AS AccountName, Account.Type AS AccountType, Account.CurrencyCurrencyID AS AccountCurrencyID, Receiver.Name AS ReceiverName, Category.FullName AS CategoryName, Project.FullName AS ProjectName, OtherAccount.Name AS OtherAccountName, OtherAccount.Type AS OtherAccountType FROM `Transaction` t " +
                    "LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=t.TransactionID JOIN Account ON Account.AccountID=t.AccountAccountID LEFT JOIN Receiver ON Receiver.ReceiverID=t.ReceiverReceiverID LEFT JOIN Category ON Category.CategoryID=t.CategoryCategoryID LEFT JOIN Project ON Project.ProjectID=t.ProjectProjectID LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID LEFT JOIN Account OtherAccount ON OtherAccount.AccountID=ot.AccountAccountID " +
                    "WHERE $transactionsConditions ORDER BY t.Date DESC"

        //Date range
        val dates = arrayOfNulls<Date>(2)
        getDateRange(dates)
        return SimpleSQLiteQuery(
            transactionsQuery,
            arrayOf<Any>(
                chartItem.Id.asString(),
                DateTypeConverter.toString(dates[0]),
                DateTypeConverter.toString(dates[1])
            )
        )
    }
}
