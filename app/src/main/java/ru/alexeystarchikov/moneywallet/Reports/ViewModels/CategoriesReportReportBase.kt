package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import ru.alexeystarchikov.moneywallet.Reports.models.CategoryChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.util.Arrays
import java.util.Date
import java.util.UUID
import javax.inject.Inject

open class CategoriesReportReportBase @Inject constructor(
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor
) : CustomReportViewModel(database, preferenceAccessor), ReportItemTransaction {
    override suspend fun updateInternal(currency: Currency) {
        if (database.transactionDao.noTransactions()) return

        //Categories
        val categories =
            (configuration.categories?.mapNotNull { database.categoryDao[it] }
                ?: defaultCategories)
                .toMutableList()
        val splitCategories = configuration.splitCategories()
        //Date range
        val dates = arrayOfNulls<Date>(2)
        getDateRange(dates)
        val transactionsConditions = StringBuilder("(`Transaction`.CategoryCategoryID=?)")
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        transactionsConditions.append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsConditions = StringBuilder("(Split.CategoryCategoryID=?)")
        splitsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        splitsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        applyAccountsFilter(splitsConditions)
        applyReceiversFilter(splitsConditions)
        applyProjectsFilter(splitsConditions, "Split")
        applyConfirmationFilter(splitsConditions)
        val currencyStatement =
            if (currency.isMain)
                currencyRateStatement
            else
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        val transactionsQuery =
            "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val transactionsCountQuery =
            "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val splitsQuery =
            "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"
        val splitsCountQuery =
            "SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"
        val items = ArrayList<CategoryChartItem>()
        for (i in categories.indices) {
            val category = categories[i]
            //Transactions
            val transactionsSum = database.query(
                transactionsQuery,
                arrayOf(
                    category.id.asString(),
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(dates[1])
                )
            )
                .use { cursor ->
                    if (cursor.moveToNext())
                        BigDecimal.valueOf(cursor.getDouble(0))
                    else
                        BigDecimal.ZERO
                }
            val transactionsCount = database.query(
                transactionsCountQuery,
                arrayOf(
                    category.id.asString(),
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(dates[1])
                )
            )
                .use { cursor ->
                    if (cursor.moveToNext()) cursor.getInt(0) else 0
                }
            //Splits
            val splitsSum = database.query(
                splitsQuery,
                arrayOf(
                    category.id.asString(),
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(dates[1])
                )
            )
                .use { cursor ->
                    if (cursor.moveToNext())
                        BigDecimal.valueOf(cursor.getDouble(0))
                    else
                        BigDecimal.ZERO
                }
            val splitsCount = database.query(
                splitsCountQuery,
                arrayOf(
                    category.id.asString(),
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(dates[1])
                )
            )
                .use { cursor ->
                    if (cursor.moveToNext()) cursor.getInt(0) else 0
                }

            val item = CategoryChartItem(category.id).apply {
                Title = category.name
                Value = transactionsSum + splitsSum
                count = transactionsCount + splitsCount
            }
            items.add(item)
            setProgress((i.toDouble() / categories.size * 100).toInt())
        }

        //Summing subcategories
        items.forEach { item ->
            item.valueWithChildren = sumSubcategories(item, items, categories, 0)
            item.countWithChildren = countSubcategories(item, items, categories, 0)
            if (!splitCategories) {
                //Only root categories. To view sum with children reassigning value
                item.Value = item.valueWithChildren
                item.count = item.countWithChildren
            }
            item.ValueText = currency.amountToText(item.Value)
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
        val rootIds = HashSet<UUID>()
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

    protected open val defaultCategories: List<Category>
        get() = emptyList()

    private fun sumSubcategories(
        item: CategoryChartItem,
        items: List<CategoryChartItem>,
        categories: List<Category>,
        level: Int
    ): BigDecimal {
        var result = BigDecimal.ZERO
        if (level < MAX_PARENT_LEVEL) {
            result = item.Value + categories.filter { it.parentId == item.Id }.sumOf {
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

    private fun reorderCategory(
        category: Category,
        index: IntArray,
        list: MutableList<CategoryChartItem>
    ) {
        list.firstOrNull { it.Id == category.id }?.let { item ->
            list.remove(item)
            list.add(index[0]++, item)
            val level = database.categoryDao.getLevel(category.id)
            val prefix = CharArray(5 * level)
            Arrays.fill(prefix, ' ')
            item.Title = String(prefix) + item.Title
            val subCategories = database.categoryDao.getSubcategories(category.id)
            for (subCategory in subCategories) {
                reorderCategory(subCategory, index, list)
            }
        }
    }

    override fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery {
        val categories = if (configuration.splitCategories()) {
            listOf(chartItem.Id)
        } else {
            val ids = ArrayList<UUID>()
            fillCategories(chartItem.Id, ids)
            ids
        }
        val formatted = categories.joinToString(",") { "'${it.asString()}'" }
        val transactionsConditions =
            StringBuilder("(`Transaction`.CategoryCategoryID IN ($formatted))")
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        transactionsConditions.append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsConditions = StringBuilder("(Split.CategoryCategoryID IN ($formatted))")
        splitsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        splitsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        applyAccountsFilter(splitsConditions)
        applyReceiversFilter(splitsConditions)
        applyProjectsFilter(splitsConditions, "Split")
        applyConfirmationFilter(splitsConditions)
        val transactionsQuery =
            "SELECT `Transaction`.TransactionID FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val splitsQuery =
            "SELECT `Transaction`.TransactionID FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"

        //Date range
        val dates = arrayOfNulls<Date>(2)
        getDateRange(dates)
        return SimpleSQLiteQuery(
            "WITH TrdIds AS (SELECT DISTINCT TransactionID FROM ($transactionsQuery UNION $splitsQuery)) " +
                    "SELECT t.*, EXISTS(SELECT 1 FROM Split WHERE ParentTransactionTransactionID=t.TransactionID) as HasSplits, (TransactionLocation.TransactionLocationID IS NOT NULL) as HasLocation, EXISTS(SELECT 1 FROM TransactionImage WHERE ParentTransactionTransactionID=t.TransactionID) as HasImages, Account.Name AS AccountName, Account.Type AS AccountType, Account.CurrencyCurrencyID AS AccountCurrencyID, Receiver.Name AS ReceiverName, Category.FullName AS CategoryName, Project.FullName AS ProjectName, OtherAccount.Name AS OtherAccountName, OtherAccount.Type AS OtherAccountType FROM `Transaction` t " +
                    "JOIN TrdIds ON TrdIds.TransactionID=t.TransactionID " +
                    "LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=t.TransactionID JOIN Account ON Account.AccountID=t.AccountAccountID LEFT JOIN Receiver ON Receiver.ReceiverID=t.ReceiverReceiverID LEFT JOIN Category ON Category.CategoryID=t.CategoryCategoryID LEFT JOIN Project ON Project.ProjectID=t.ProjectProjectID LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID LEFT JOIN Account OtherAccount ON OtherAccount.AccountID=ot.AccountAccountID " +
                    "ORDER BY t.Date DESC",
            arrayOf<Any>(
                DateTypeConverter.toString(dates[0]),
                DateTypeConverter.toString(dates[1]),
                DateTypeConverter.toString(dates[0]),
                DateTypeConverter.toString(dates[1])
            )
        )
    }

    private fun fillCategories(parentId: UUID, ids: MutableList<UUID>) {
        ids.add(parentId)
        val categories = database.categoryDao.getSubcategories(parentId)
        val acceptable = configuration.categories
        for (item in categories.filter { acceptable == null || acceptable.contains(it.id) }) {
            fillCategories(item.id, ids)
        }
    }
}
