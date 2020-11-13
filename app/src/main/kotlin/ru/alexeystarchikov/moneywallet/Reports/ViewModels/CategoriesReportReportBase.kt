package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.IntegerUtils.valueChanged
import ru.alexeystarchikov.moneywallet.Reports.models.CategoryChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

open class CategoriesReportReportBase @Inject constructor(database: MoneyWalletDatabase?) : CustomReportViewModel(database!!), ReportItemTransaction {
    override fun updateInternal() {
        if (database.transactionDao.noTransactions()) return

        //Categories
        val categoryIds = configuration.categories
        val categories: MutableList<Category>?
        if (categoryIds == null) {
            categories = defaultCategories?.toMutableList()
        } else {
            categories = ArrayList()
            for (categoryId in categoryIds) {
                val category = database.categoryDao[categoryId]
                if (category != null) {
                    categories.add(category)
                }
            }
        }
        val splitCategories = configuration.splitCategories()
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
                    "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.toString())})"
        val transactionsQuery = "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val transactionsCountQuery = "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val splitsQuery = "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"
        val splitsCountQuery = "SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"
        val items: MutableList<CategoryChartItem> = ArrayList()
        for (i in categories!!.indices) {
            val category = categories[i]
            //Transactions
            val transactionsSum = database.query(
                    transactionsQuery,
                    arrayOf(category.id, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1])))
                    .use { cursor ->
                        if (cursor.moveToNext())
                            BigDecimal.valueOf(cursor.getDouble(0))
                        else
                            BigDecimal.ZERO
                    }
            val transactionsCount = database.query(
                    transactionsCountQuery,
                    arrayOf(category.id, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1])))
                    .use { cursor ->
                        if (cursor.moveToNext()) cursor.getInt(0) else 0
                    }
            //Splits
            val splitsSum = database.query(
                    splitsQuery,
                    arrayOf(category.id, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1])))
                    .use { cursor ->
                        if (cursor.moveToNext())
                            BigDecimal.valueOf(cursor.getDouble(0))
                        else
                            BigDecimal.ZERO
                    }
            val splitsCount = database.query(
                    splitsCountQuery,
                    arrayOf(category.id, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1])))
                    .use { cursor ->
                        if (cursor.moveToNext()) cursor.getInt(0) else 0
                    }

            val item = CategoryChartItem(category.id)
            item.Title = category.name
            item.Value = transactionsSum + splitsSum
            item.count = transactionsCount + splitsCount
            items.add(item)
            setProgress((i.toDouble() / categories.size * 100).toInt())
        }

        //Summing subcategories
        for (i in items.indices) {
            val item = items[i]
            item.ValueWithChildren = sumSubcategories(categories[i], items, categories, 0)
            item.countWithChildren = countSubcategories(categories[i], items, categories, 0)
            if (!splitCategories) {
                //Only root categories. To view sum with children reassigning value
                item.Value = item.ValueWithChildren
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
        val rootIds: MutableSet<Int> = HashSet()
        for (category in categories) {
            var isChild = false
            for (item in categories) {
                if (category !== item && !valueChanged(category.parentId, item.id)) {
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
        val newList: MutableList<Category> = ArrayList()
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

    protected open val defaultCategories: List<Category>?
        get() = null

    private fun findItem(categoryId: Int, items: List<CategoryChartItem>): CategoryChartItem? {
        for (i in items.indices) {
            val item = items[i]
            if (item.Id == categoryId) {
                return item
            }
        }
        return null
    }

    private fun sumSubcategories(category: Category?, items: List<CategoryChartItem>, categories: List<Category>?, level: Int): BigDecimal {
        var result = BigDecimal.ZERO
        if (category != null && level < MAX_PARENT_LEVEL) {
            val item: ChartItem? = findItem(category.id, items)
            if (item != null) {
                result = item.Value
                for (i in items.indices) {
                    if (!valueChanged(categories!![i].parentId, category.id)) {
                        result += sumSubcategories(categories[i], items, categories, level + 1)
                    }
                }
            }
        }
        return result
    }

    private fun countSubcategories(category: Category?, items: List<CategoryChartItem>, categories: List<Category>?, level: Int): Int {
        var result = 0
        if (category != null && level < MAX_PARENT_LEVEL) {
            val item: ChartItem? = findItem(category.id, items)
            if (item != null) {
                result = item.count
                for (i in items.indices) {
                    if (!valueChanged(categories!![i].parentId, category.id)) {
                        result += countSubcategories(categories[i], items, categories, level + 1)
                    }
                }
            }
        }
        return result
    }

    private fun reorderCategory(category: Category, index: IntArray, list: MutableList<CategoryChartItem>) {
        val item = findItem(category.id, list)
        if (item != null) {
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
        val categories: IntArray
        if (configuration.splitCategories()) {
            categories = intArrayOf(chartItem.Id)
        } else {
            val ids: MutableList<Int> = ArrayList()
            fillCategories(chartItem.Id, ids)
            categories = IntArray(ids.size)
            for (i in ids.indices) {
                categories[i] = ids[i]
            }
        }
        val formatted = categories.joinToString(",")
        val transactionsConditions = StringBuilder("(`Transaction`.CategoryCategoryID IN ($formatted))")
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
        val transactionsQuery = "SELECT `Transaction`.* FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val splitsQuery = "SELECT `Transaction`.* FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"

        //Date range
        val dates = arrayOfNulls<Date>(2)
        if (!configuration.isAllTheTime(dateRange)) {
            configuration.getDateRange(dates, dateRange)
        } else {
            getAllDateRange(dates)
        }
        return SimpleSQLiteQuery(
                "SELECT * FROM ($transactionsQuery UNION $splitsQuery) GROUP BY TransactionID ORDER BY Date DESC",
                arrayOf<Any>(
                        DateTypeConverter.toString(dates[0]),
                        DateTypeConverter.toString(dates[1]),
                        DateTypeConverter.toString(dates[0]),
                        DateTypeConverter.toString(dates[1])
                )
        )
    }

    private fun fillCategories(parentId: Int, ids: MutableList<Int>) {
        ids.add(parentId)
        val categories = database.categoryDao.getSubcategories(parentId)
        for ((id) in categories) {
            fillCategories(id, ids)
        }
    }
}
