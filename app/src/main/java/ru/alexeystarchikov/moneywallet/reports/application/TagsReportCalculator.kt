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
class TagsReportCalculator(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor
) : ReportCalculatorBase(configuration, database, preferenceAccessor), ReportCalculator {
    override suspend fun calculate(progress: (Int) -> Unit): ReportCalculationResult {
        if (database.transactionDao.noTransactions())
            return ReportCalculationResult()

        val currency = getCurrency()
        //Tags
        val tags = (
                configuration.tags?.mapNotNull { database.tagDao[it] }
                    ?: database.tagDao.all()
                )
            .sortedBy { it.name }
            .toMutableList()
        //Date range
        val dates = getDateRange()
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
            val value = database.query(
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
            val item = ChartItem(
                Id = tag.id,
                Title = tag.name,
                Value = value,
                ValueText = currency.amountToText(value)
            )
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
            progress((i.toDouble() / tags.size * 100).toInt())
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

        //Calculating total value
        val totalValue = items.sumOf { x -> x.Value }

        return ReportCalculationResult(items, currency.amountToText(totalValue))
    }

    override fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery {
        val transactionsConditions = StringBuilder("(TagTransaction.TagId=?)")
        transactionsConditions.append(" AND (`t`.Date>=?) AND (`t`.Date<?)")
        applyAccountsFilter(transactionsConditions, "t")
        applyReceiversFilter(transactionsConditions, "t")
        applyCategoriesFilter(transactionsConditions, "t")
        applyProjectsFilter(transactionsConditions, "t")
        applyConfirmationFilter(transactionsConditions, "t")

        val dates = getDateRange()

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