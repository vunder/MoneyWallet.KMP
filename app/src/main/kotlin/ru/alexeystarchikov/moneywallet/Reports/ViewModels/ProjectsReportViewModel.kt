package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.IntegerUtils.valueChanged
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ProjectChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Project
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class ProjectsReportViewModel @Inject constructor(database: MoneyWalletDatabase?) : CustomReportViewModel(database!!), ReportItemTransaction {
    override fun getReportSettings(): Array<ReportSettings?>? {
        return arrayOf(
                ReportSettings.AtLeastOneProject, ReportSettings.SplitProjects, ReportSettings.Dates,
                ReportSettings.Accounts, ReportSettings.Receivers, ReportSettings.Categories,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
                ReportSettings.Tags
        )
    }

    override fun updateInternal() {
        if (database.transactionDao.noTransactions()) return

        //Projects
        val projectIds = configuration.projects
        val projects: MutableList<Project>
        if (projectIds == null) {
            projects = database.projectDao.all().toMutableList()
        } else {
            projects = ArrayList()
            for (projectId in projectIds) {
                val project = database.projectDao[projectId]
                if (project != null) {
                    projects.add(project)
                }
            }
        }
        val splitProjects = configuration.splitProjects()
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
        val transactionsConditions = StringBuilder("`Transaction`.ProjectProjectID=?")
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        transactionsConditions.append(" AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsConditions = StringBuilder("(Split.ProjectProjectID=?)")
        splitsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        splitsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        applyAccountsFilter(splitsConditions)
        applyReceiversFilter(splitsConditions)
        applyCategoriesFilter(splitsConditions, "Split")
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
        val items: MutableList<ProjectChartItem> = ArrayList()
        for (i in projects.indices) {
            val project = projects[i]
            //Transactions
            var sum = database.query(transactionsQuery, arrayOf(project.id, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1]))).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            val tCount = database.query(transactionsCountQuery, arrayOf(project.id, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1]))).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            //Splits
            sum += database.query(splitsQuery, arrayOf(project.id, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1]))).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            val sCount = database.query(splitsCountQuery, arrayOf(project.id, DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1]))).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }

            val item = ProjectChartItem(project.id)
            item.Title = project.name
            item.Value = sum
            item.count = tCount + sCount
            items.add(item)
            setProgress((i.toDouble() / projects.size * 100).toInt())
        }

        //Summing subprojects
        for (i in items.indices) {
            val item = items[i]
            item.ValueWithChildren = sumSubprojects(projects[i], items, projects, 0)
            item.countWithChildren = countSubprojects(projects[i], items, projects, 0)
            if (!splitProjects) {
                //Only root projects. To view sum with children reassigning value
                item.Value = item.ValueWithChildren
                item.count = item.countWithChildren
            }
            item.ValueText = currency.amountToText(item.Value)
        }

        //Removing items with zero values
        var i = 0
        while (i < items.size) {
            val item = items[i]
            if (item.count == 0 && (!splitProjects || item.countWithChildren == 0)) {
                items.removeAt(i)
                projects.removeAt(i)
            } else {
                ++i
            }
        }
        val rootIds: MutableSet<Int> = HashSet()
        for (project in projects) {
            var isChild = false
            for (item in projects) {
                if (project !== item && !valueChanged(project.parentId, item.id)) {
                    isChild = true
                }
            }
            if (!isChild) rootIds.add(project.id)
        }
        if (!splitProjects) {
            //Removing subprojects
            i = 0
            while (i < projects.size) {
                val (id) = projects[i]
                if (!rootIds.contains(id)) {
                    items.removeAt(i)
                    projects.removeAt(i)
                } else {
                    ++i
                }
            }
        }
        //Reordering projects as a tree
        val newList: MutableList<Project> = ArrayList()
        for (project in projects) {
            if (rootIds.contains(project.id) || project.parentId == null) {
                newList.add(project)
            }
        }
        newList.sortBy { x -> x.name }
        val index = intArrayOf(0)
        for (project in newList) {
            reorderProject(project, index, items)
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

    private fun findItem(categoryId: Int, items: List<ProjectChartItem>): ProjectChartItem? {
        for (i in items.indices) {
            val item = items[i]
            if (item.Id == categoryId) {
                return item
            }
        }
        return null
    }

    private fun sumSubprojects(project: Project?, items: List<ProjectChartItem>, projects: List<Project>, level: Int): BigDecimal {
        var result = BigDecimal.ZERO
        if (project != null && level < MAX_PARENT_LEVEL) {
            val item = findItem(project.id, items)
            if (item != null) {
                result = item.Value
                for (i in items.indices) {
                    if (!valueChanged(projects[i].parentId, project.id)) {
                        result += sumSubprojects(projects[i], items, projects, level + 1)
                    }
                }
            }
        }
        return result
    }

    private fun countSubprojects(project: Project?, items: List<ProjectChartItem>, projects: List<Project>, level: Int): Int {
        var result = 0
        if (project != null && level < MAX_PARENT_LEVEL) {
            val item = findItem(project.id, items)
            if (item != null) {
                result = item.count
                for (i in items.indices) {
                    if (!valueChanged(projects[i].parentId, project.id)) {
                        result += countSubprojects(projects[i], items, projects, level + 1)
                    }
                }
            }
        }
        return result
    }

    private fun reorderProject(project: Project, index: IntArray, list: MutableList<ProjectChartItem>) {
        val item = findItem(project.id, list)
        if (item != null) {
            list.remove(item)
            list.add(index[0]++, item)
            val level = database.projectDao.getLevel(project.id)
            val prefix = CharArray(5 * level)
            Arrays.fill(prefix, ' ')
            item.Title = String(prefix) + item.Title
            val subProjects = database.projectDao.getSubProjects(project.id)
            for (subProject in subProjects) {
                reorderProject(subProject, index, list)
            }
        }
    }

    override fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery {
        val projects: IntArray
        if (configuration.splitProjects()) {
            projects = intArrayOf(chartItem.Id)
        } else {
            val ids: MutableList<Int> = ArrayList()
            fillProjects(chartItem.Id, ids)
            projects = IntArray(ids.size)
            for (i in ids.indices) {
                projects[i] = ids[i]
            }
        }

        val formatted = projects.joinToString(",")
        val transactionsConditions = StringBuilder("(`Transaction`.ProjectProjectID IN ($formatted))")
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        applyCategoriesFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        transactionsConditions.append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsConditions = StringBuilder("(Split.ProjectProjectID IN ($formatted))")
        splitsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
        splitsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)")
        applyAccountsFilter(splitsConditions)
        applyReceiversFilter(splitsConditions)
        applyCategoriesFilter(splitsConditions, "Split")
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
                arrayOf<Any>(DateTypeConverter.toString(dates[0]),
                        DateTypeConverter.toString(dates[1]),
                        DateTypeConverter.toString(dates[0]),
                        DateTypeConverter.toString(dates[1])
                )
        )
    }

    private fun fillProjects(parentId: Int, ids: MutableList<Int>) {
        ids.add(parentId)
        val projects = database.projectDao.getSubProjects(parentId)
        for ((id) in projects) {
            fillProjects(id, ids)
        }
    }
}
