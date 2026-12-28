package ru.alexeystarchikov.moneywallet.reports.application

import androidx.room3.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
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
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilderFactory
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReceiverChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import kotlin.uuid.Uuid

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
        val receivers = selectedReceivers()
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
        val amounts = receivers.withIndex().associate { (i, receiver) ->
            suspend fun scalar(query: String) = database.transactionDao.sumTransactions(
                RoomRawQuery(query) {
                    it.bindBlob(1, receiver.id.toByteArray())
                    it.bindText(2, DateTypeConverter.toString(dates[0]))
                    it.bindText(3, DateTypeConverter.toString(dates[1]))
                }
            )
            val value = scalar(transactionsQuery) + scalar(splitsQuery)
            val count = (scalar(transactionsCountQuery) + scalar(splitsCountQuery)).toInt()
            progress((i.toDouble() / receivers.size * 100).toInt())
            receiver.id to Amount(value, count)
        }

        val children = receivers.childrenByParent()
        fun buildNodes(parentId: Uuid?): List<ReceiverNode> =
            children[parentId].orEmpty()
                .map { ReceiverNode(it, amounts.getValue(it.id), buildNodes(it.id)) }
                .filter { it.total.count > 0 }
                .sortedByDescending { it.total.value.abs() }

        val splitReceivers = configuration.splitReceivers()
        val items = ArrayList<ChartItem>()
        fun addItems(nodes: List<ReceiverNode>, level: Int) {
            for (node in nodes) {
                val amount = if (splitReceivers) node.own else node.total
                val title =
                    if (level == 0) node.receiver.fullName.orEmpty()
                    else " ".repeat(level * 5) + node.receiver.name
                items.add(
                    ReceiverChartItem(
                        id = node.receiver.id,
                        title = title,
                        value = amount.value,
                        valueText = amount.value.formatWith(platform, currency, preserveDecimals),
                        secondaryValue = node.total.value,
                        secondaryValueText = node.total.value.formatWith(platform, currency, preserveDecimals)
                    ).apply { count = amount.count }
                )
                if (splitReceivers) addItems(node.children, level + 1)
            }
        }
        addItems(buildNodes(null), 0)

        //Calculating total value
        val totalValue = items.sumBigDecimal { x -> x.Value }

        return ReportCalculationResult(
            items,
            totalValue.formatWith(platform, currency, preserveDecimals)
        )
    }

    override suspend fun createTransactionsQuery(chartItem: ChartItem): RoomRawQuery {
        val receiverIds =
            if (configuration.splitReceivers()) listOf(chartItem.Id)
            else selectedReceivers().childrenByParent().branchIds(chartItem.Id)
        val placeholders = receiverIds.joinToString(",") { "?" }
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(t.ReceiverReceiverID IN ($placeholders))")
            .append(" AND (t.Date>=?) AND (t.Date<?)")
            .applyAccountsFilter("t")
            .applyCategoriesFilter("t")
            .applyProjectsFilter("t")
            .applyConfirmationFilter("t")
            .applyTagsFilter("t")
            .append(" AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=t.TransactionID)=0)")
        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(t.ReceiverReceiverID IN ($placeholders))")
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
                    receiverIds.forEach { add(it.toByteArray()) }
                    add(DateTypeConverter.toString(dates[0]))
                    add(DateTypeConverter.toString(dates[1]))
                }
            }
        )
    }

    private suspend fun selectedReceivers(): List<Receiver> =
        configuration.receivers?.mapNotNull { database.receiverDao.get(it) }
            ?: database.receiverDao.all()

    /** Children by parent ID. Receivers whose parent is not in the list are roots, under the null key. */
    private fun List<Receiver>.childrenByParent(): Map<Uuid?, List<Receiver>> {
        val ids = mapTo(HashSet()) { it.id }
        return groupBy { receiver -> receiver.parentId?.takeIf { it in ids } }
    }

    private fun Map<Uuid?, List<Receiver>>.branchIds(id: Uuid): List<Uuid> =
        listOf(id) + this[id].orEmpty().flatMap { branchIds(it.id) }

    private class Amount(val value: BigDecimal, val count: Int)

    private class ReceiverNode(
        val receiver: Receiver,
        val own: Amount,
        val children: List<ReceiverNode>
    ) {
        /** Own transactions and those of all descendants */
        val total: Amount = Amount(
            own.value + children.sumBigDecimal { it.total.value },
            own.count + children.sumOf { it.total.count }
        )
    }
}
