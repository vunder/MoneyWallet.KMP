package ru.alexeystarchikov.moneywallet.reports.application

import androidx.sqlite.db.SupportSQLiteQuery
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
class ReceiversReportCalculator(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor
) : ReportCalculatorBase(configuration, database, preferenceAccessor), ReportCalculator {
    override suspend fun calculate(progress: (Int) -> Unit): ReportCalculationResult {
        if (database.transactionDao.noTransactions())
            return ReportCalculationResult()

        val currency = getCurrency()
        //Receivers
        val receivers =
            (configuration.receivers?.mapNotNull { database.receiverDao[it] }
                ?: database.receiverDao.all())
                .toMutableList()
        //Date range
        val dates = getDateRange()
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
            val value = database.query(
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
            val item = ChartItem(
                Id = receiver.id,
                Title = receiver.name,
                Value = value,
                ValueText = currency.amountToText(value)
            )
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
            progress((i.toDouble() / receivers.size * 100).toInt())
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

        //Calculating total value
        val totalValue = items.sumOf { x -> x.Value }

        return ReportCalculationResult(items, currency.amountToText(totalValue))
    }

    override fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery {
        val transactionsConditions = StringBuilder("(t.ReceiverReceiverID=?)")
        transactionsConditions.append(" AND (t.Date>=?) AND (t.Date<?)")
        applyAccountsFilter(transactionsConditions, "t")
        applyCategoriesFilter(transactionsConditions, "t")
        applyProjectsFilter(transactionsConditions, "t")
        applyConfirmationFilter(transactionsConditions, "t")
        applyTagsFilter(transactionsConditions, "t")

        //Date range
        val dates = getDateRange()
        return database.transactionDao.createTransactionsDetailsQuery(
            "SELECT TransactionID FROM `Transaction` t WHERE $transactionsConditions",
            listOf(
                chartItem.Id.asString(),
                DateTypeConverter.toString(dates[0]),
                DateTypeConverter.toString(dates[1])
            )
        )
    }
}