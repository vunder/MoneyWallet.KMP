package ru.alexeystarchikov.moneywallet.reports.application

import androidx.room3.RoomRawQuery
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.SqlParameters
import ru.alexeystarchikov.moneywallet.dao.createTransactionsDetailsQuery
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.sumBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toInt
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilderFactory
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.TagChartItem

class TagsReportCalculator(
    configuration: ReportConfiguration,
    private val reportQueryConditionBuilderFactory: ReportQueryConditionBuilderFactory,
    database: IMoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    platform: Platform
) : ReportCalculatorBase(configuration, database, preferenceAccessor, platform), ReportCalculator {
    override val defaultDateRange: ReportDateRange = ReportDateRange.Months1

    override suspend fun calculate(progress: (Int) -> Unit): ReportCalculationResult {
        if (database.transactionDao.noTransactions())
            return ReportCalculationResult()

        val currency = getCurrency()
        val preserveDecimals = preferenceAccessor.preserveDecimalsFlow.first()
        //Tags
        val tags = (
                configuration.tags?.mapNotNull { database.tagDao.get(it) }
                    ?: database.tagDao.all()
                )
            .sortedBy { it.name }
            .toMutableList()
        //Date range
        val dates = getDateRange()
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(TagTransaction.TagId=?)")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Transaction")
            .applyProjectsFilter("Transaction")
            .applyConfirmationFilter()
        val currencyStatement =
            if (currency.isMain)
                currencyRateStatement
            else
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        val transactionsQuery =
            "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID INNER JOIN TagTransaction ON TagTransaction.TransactionId=`Transaction`.TransactionID WHERE ${transactionsQueryBuilder.build()}"
        val transactionsCountQuery =
            "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` INNER JOIN TagTransaction ON TagTransaction.TransactionId=`Transaction`.TransactionID WHERE ${transactionsQueryBuilder.build()}"
        val items = ArrayList<TagChartItem>()
        for (i in tags.indices) {
            val tag = tags[i]
            //Transactions
            val value = database.transactionDao.sumTransactions(
                RoomRawQuery(transactionsQuery) {
                    it.bindBlob(1, tag.id.toByteArray())
                    it.bindText(2, DateTypeConverter.toString(dates[0]))
                    it.bindText(3, DateTypeConverter.toString(dates[1]))
                }
            )
            val item = TagChartItem(
                id = tag.id,
                title = tag.name,
                value = value,
                valueText = value.formatWith(platform, currency, preserveDecimals)
            )
            item.count = database.transactionDao.sumTransactions(
                RoomRawQuery(transactionsCountQuery) {
                    it.bindBlob(1, tag.id.toByteArray())
                    it.bindText(2, DateTypeConverter.toString(dates[0]))
                    it.bindText(3, DateTypeConverter.toString(dates[1]))
                }
            ).toInt()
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
        val totalValue = items.sumBigDecimal { x -> x.Value }

        return ReportCalculationResult(
            items,
            totalValue.formatWith(platform, currency, preserveDecimals)
        )
    }

    override suspend fun createTransactionsQuery(chartItem: ChartItem): RoomRawQuery {
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(TagTransaction.TagId=?)")
            .append(" AND (`t`.Date>=?) AND (`t`.Date<?)")
            .applyAccountsFilter("t")
            .applyReceiversFilter("t")
            .applyCategoriesFilter("t")
            .applyProjectsFilter("t")
            .applyConfirmationFilter("t")

        val dates = getDateRange()

        return database.transactionDao.createTransactionsDetailsQuery(
            "SELECT t.TransactionID FROM `Transaction` t JOIN TagTransaction ON TagTransaction.TransactionId=t.TransactionID WHERE ${transactionsQueryBuilder.build()}",
            SqlParameters().apply {
                add(chartItem.Id.toByteArray())
                add(DateTypeConverter.toString(dates[0]))
                add(DateTypeConverter.toString(dates[1]))
            }
        )
    }
}
