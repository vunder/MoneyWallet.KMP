package ru.alexeystarchikov.moneywallet.reports.application

import androidx.compose.ui.util.fastCoerceAtMost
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
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilderFactory
import ru.alexeystarchikov.moneywallet.reports.models.CategoryChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import kotlin.uuid.Uuid

abstract class CategoriesReportCalculatorBase(
    configuration: ReportConfiguration,
    private val reportQueryConditionBuilderFactory: ReportQueryConditionBuilderFactory,
    database: IMoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    platform: Platform
) : ReportCalculatorBase(configuration, database, preferenceAccessor, platform), ReportCalculator {
    override val defaultDateRange: ReportDateRange = ReportDateRange.Months1

    protected abstract suspend fun getDefaultCategories(): List<Category>

    override suspend fun calculate(progress: (Int) -> Unit): ReportCalculationResult {
        if (database.transactionDao.noTransactions())
            return ReportCalculationResult()

        val currency = getCurrency()
        val preserveDecimals = preferenceAccessor.preserveDecimalsFlow.first()
        //Categories
        val categories =
            (configuration.categories?.let { database.categoryDao.getList(it).first() }
                ?: getDefaultCategories())
                .toMutableList()
        val splitCategories = configuration.splitCategories()
        //Date range
        val dates = getDateRange()
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(`Transaction`.CategoryCategoryID=?)")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyProjectsFilter("Transaction")
            .applyConfirmationFilter()
            .applyTagsFilter()
            .append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(Split.CategoryCategoryID=?)")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyProjectsFilter("Split")
            .applyTagsFilter()
            .applyConfirmationFilter()
        val currencyStatement =
            if (currency.isMain)
                currencyRateStatement
            else
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        val transactionsQuery =
            "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${transactionsQueryBuilder.build()}"
        val transactionsCountQuery =
            "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${transactionsQueryBuilder.build()}"
        val splitsQuery =
            "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${splitsQueryBuilder.build()}"
        val splitsCountQuery =
            "SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${splitsQueryBuilder.build()}"
        val items = ArrayList<CategoryChartItem>()
        for (i in categories.indices) {
            val category = categories[i]
            //Transactions
            val transactionsSum = database.transactionDao.sumTransactions(
                RoomRawQuery(transactionsQuery) {
                    it.bindBlob(1, category.id.toByteArray())
                    it.bindText(2, DateTypeConverter.toString(dates[0]))
                    it.bindText(3, DateTypeConverter.toString(dates[1]))
                }
            )
            val transactionsCount = database.transactionDao.sumTransactions(
                RoomRawQuery(transactionsCountQuery) {
                    it.bindBlob(1, category.id.toByteArray())
                    it.bindText(2, DateTypeConverter.toString(dates[0]))
                    it.bindText(3, DateTypeConverter.toString(dates[1]))
                }
            ).toInt()
            //Splits
            val splitsSum = database.transactionDao.sumTransactions(
                RoomRawQuery(splitsQuery) {
                    it.bindBlob(1, category.id.toByteArray())
                    it.bindText(2, DateTypeConverter.toString(dates[0]))
                    it.bindText(3, DateTypeConverter.toString(dates[1]))
                }
            )
            val splitsCount = database.transactionDao.sumTransactions(
                RoomRawQuery(splitsCountQuery) {
                    it.bindBlob(1, category.id.toByteArray())
                    it.bindText(2, DateTypeConverter.toString(dates[0]))
                    it.bindText(3, DateTypeConverter.toString(dates[1]))
                }
            ).toInt()

            val item = CategoryChartItem(
                id = category.id, title = category.name,
                value = transactionsSum + splitsSum
            ).apply {
                count = transactionsCount + splitsCount
            }
            items.add(item)
            progress((i.toDouble() / categories.size * 100).toInt())
        }

        //Summing subcategories
        items.forEach { item ->
            item.valueWithChildren = sumSubcategories(item, items, categories, 0)
            item.valueWithChildrenText =
                item.valueWithChildren.formatWith(platform, currency, preserveDecimals)
            item.countWithChildren = countSubcategories(item, items, categories, 0)
            if (!splitCategories) {
                //Only root categories. To view sum with children reassigning value
                item.Value = item.valueWithChildren
                item.count = item.countWithChildren
            }
            item.ValueText = item.Value.formatWith(platform, currency, preserveDecimals)
        }

        //Removing items with zero values
        var i = 0
        while (i < items.size) {
            val item = items[i]
            if (item.count == 0 && (!splitCategories || item.countWithChildren == 0)) {
                items.removeAt(i)
                categories.removeAt(i)
            } else {
                ++i
            }
        }
        val rootIds = HashSet<Uuid>()
        for (category in categories) {
            var isChild = false
            for (item in categories) {
                if (category !== item && category.parentId == item.id) {
                    isChild = true
                }
            }
            if (!isChild) rootIds.add(category.id)
        }
        if (!splitCategories) {
            //Removing subcategories
            i = 0
            while (i < categories.size) {
                val (id) = categories[i]
                if (!rootIds.contains(id)) {
                    categories.removeAt(i)
                    items.removeAt(i)
                } else {
                    ++i
                }
            }
        }
        //Reordering categories as a tree
        val newList = ArrayList<Category>()
        for (category in categories) {
            if (rootIds.contains(category.id) || category.parentId == null) {
                newList.add(category)
            }
        }
        newList.sortBy { x -> x.name }
        val index = intArrayOf(0)
        for (category in newList) {
            reorderCategory(category, index, items)
        }

        //Calculating total value
        val totalValue = items.sumBigDecimal { x -> x.Value }

        return ReportCalculationResult(
            items,
            totalValue.formatWith(platform, currency, preserveDecimals)
        )
    }

    override suspend fun createTransactionsQuery(chartItem: ChartItem): RoomRawQuery {
        val categories = if (configuration.splitCategories()) {
            listOf(chartItem.Id)
        } else {
            val ids = ArrayList<Uuid>()
            fillCategories(chartItem.Id, ids)
            ids
        }
        val formatted = categories.joinToString(",") { "?" }
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(`Transaction`.CategoryCategoryID IN ($formatted))")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyProjectsFilter("Transaction")
            .applyConfirmationFilter()
            .applyTagsFilter()
            .append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(Split.CategoryCategoryID IN ($formatted))")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyProjectsFilter("Split")
            .applyConfirmationFilter()
        val transactionsQuery =
            "SELECT `Transaction`.TransactionID FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${transactionsQueryBuilder.build()}"
        val splitsQuery =
            "SELECT `Transaction`.TransactionID FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${splitsQueryBuilder.build()}"

        //Date range
        val dates = getDateRange()
        return database.transactionDao.createTransactionsDetailsQuery(
            "$transactionsQuery UNION $splitsQuery",
            SqlParameters().apply {
                categories.forEach { add(it.toByteArray()) }
                add(DateTypeConverter.toString(dates[0]))
                add(DateTypeConverter.toString(dates[1]))
                categories.forEach { add(it.toByteArray()) }
                add(DateTypeConverter.toString(dates[0]))
                add(DateTypeConverter.toString(dates[1]))
            }
        )
    }

    private fun sumSubcategories(
        item: CategoryChartItem,
        items: List<CategoryChartItem>,
        categories: List<Category>,
        level: Int
    ): BigDecimal {
        var result = BigDecimal.zero()
        if (level < MAX_PARENT_LEVEL) {
            result = item.Value + categories.filter { it.parentId == item.Id }.sumBigDecimal {
                sumSubcategories(
                    items.first { x -> x.Id == it.id },
                    items,
                    categories,
                    level + 1
                )
            }
        }
        return result
    }

    private fun countSubcategories(
        item: CategoryChartItem,
        items: List<CategoryChartItem>,
        categories: List<Category>,
        level: Int
    ): Int {
        var result = 0
        if (level < MAX_PARENT_LEVEL) {
            result = item.count + categories.filter { it.parentId == item.Id }.sumOf {
                countSubcategories(
                    items.first { x -> x.Id == it.id },
                    items,
                    categories,
                    level + 1
                )
            }
        }
        return result
    }

    private suspend fun reorderCategory(
        category: Category,
        index: IntArray,
        list: MutableList<CategoryChartItem>
    ) {
        list.firstOrNull { it.Id == category.id }?.let { item ->
            list.remove(item)
            list.add(index[0].fastCoerceAtMost(list.size), item)
            ++index[0]
            val level = database.categoryDao.getLevel(category.id)
            item.Title = CharArray(level * 5) { ' ' }.concatToString() + item.Title
            val subCategories = database.categoryDao.getSubcategories(category.id)
            for (subCategory in subCategories) {
                reorderCategory(subCategory, index, list)
            }
        }
    }

    private suspend fun fillCategories(parentId: Uuid, ids: MutableList<Uuid>) {
        ids.add(parentId)
        val categories = database.categoryDao.getSubcategories(parentId)
        val acceptable = configuration.categories
        for (item in categories.filter { acceptable == null || acceptable.contains(it.id) }) {
            fillCategories(item.id, ids)
        }
    }
}
