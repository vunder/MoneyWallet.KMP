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
import ru.alexeystarchikov.moneywallet.models.displayName
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilderFactory
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange

class ReceiversReportCalculator(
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
        //Receivers
        val receivers =
            (configuration.receivers?.mapNotNull { database.receiverDao.get(it) }
                ?: database.receiverDao.all())
                .toMutableList()
        //Date range
        val dates = getDateRange()
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("`Transaction`.ReceiverReceiverID=?")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .applyAccountsFilter()
            .applyCategoriesFilter("Transaction")
            .applyProjectsFilter("Transaction")
            .applyConfirmationFilter()
            .applyTagsFilter()
            .append(" AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("`Transaction`.ReceiverReceiverID=?")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .applyAccountsFilter()
            .applyCategoriesFilter("Split")
            .applyProjectsFilter("Split")
            .applyConfirmationFilter()
            .applyTagsFilter()
        val currencyStatement =
            if (currency.isMain)
                currencyRateStatement
            else
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        val transactionsQuery =
            "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${transactionsQueryBuilder.build()}"
        val transactionsCountQuery =
            "SELECT COUNT(*) FROM `Transaction` WHERE ${transactionsQueryBuilder.build()}"
        val splitsFrom =
            "FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${splitsQueryBuilder.build()}"
        val splitsQuery = "SELECT TOTAL(Split.Amount * ($currencyStatement)) $splitsFrom"
        val splitsCountQuery = "SELECT COUNT(DISTINCT Split.ParentTransactionTransactionID) $splitsFrom"
        val items = ArrayList<ChartItem>()
        for (i in receivers.indices) {
            val receiver = receivers[i]
            suspend fun scalar(query: String) = database.transactionDao.sumTransactions(
                RoomRawQuery(query) {
                    it.bindBlob(1, receiver.id.toByteArray())
                    it.bindText(2, DateTypeConverter.toString(dates[0]))
                    it.bindText(3, DateTypeConverter.toString(dates[1]))
                }
            )
            val value = scalar(transactionsQuery) + scalar(splitsQuery)
            val item = ChartItem(
                Id = receiver.id,
                Title = receiver.displayName,
                Value = value,
                ValueText = value.formatWith(platform, currency, preserveDecimals)
            )
            item.count = (scalar(transactionsCountQuery) + scalar(splitsCountQuery)).toInt()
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
        val totalValue = items.sumBigDecimal { x -> x.Value }

        return ReportCalculationResult(
            items,
            totalValue.formatWith(platform, currency, preserveDecimals)
        )
    }

    override suspend fun createTransactionsQuery(chartItem: ChartItem): RoomRawQuery {
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(t.ReceiverReceiverID=?)")
            .append(" AND (t.Date>=?) AND (t.Date<?)")
            .applyAccountsFilter("t")
            .applyCategoriesFilter("t")
            .applyProjectsFilter("t")
            .applyConfirmationFilter("t")
            .applyTagsFilter("t")
            .append(" AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=t.TransactionID)=0)")
        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(t.ReceiverReceiverID=?)")
            .append(" AND (t.Date>=?) AND (t.Date<?)")
            .applyAccountsFilter("t")
            .applyCategoriesFilter("Split")
            .applyProjectsFilter("Split")
            .applyConfirmationFilter("t")
            .applyTagsFilter("t")

        //Date range
        val dates = getDateRange()
        return database.transactionDao.createTransactionsDetailsQuery(
            "SELECT TransactionID FROM `Transaction` t WHERE ${transactionsQueryBuilder.build()}" +
                " UNION SELECT t.TransactionID FROM Split JOIN `Transaction` t ON t.TransactionID=Split.ParentTransactionTransactionID WHERE ${splitsQueryBuilder.build()}",
            SqlParameters().apply {
                repeat(2) {
                    add(chartItem.Id.toByteArray())
                    add(DateTypeConverter.toString(dates[0]))
                    add(DateTypeConverter.toString(dates[1]))
                }
            }
        )
    }
}
