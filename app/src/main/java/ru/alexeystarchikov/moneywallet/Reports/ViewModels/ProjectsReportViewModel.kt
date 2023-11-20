package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ProjectChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Project
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class ProjectsReportViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    preferenceAccessor: PreferenceAccessor
) :    CustomReportViewModel(database, preferenceAccessor), ReportItemTransaction {
    override fun getReportSettings(): Array<ReportSettings> {
        return arrayOf(
            ReportSettings.AtLeastOneProject, ReportSettings.SplitProjects, ReportSettings.Dates,
            ReportSettings.Accounts, ReportSettings.Receivers, ReportSettings.Categories,
            ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
            ReportSettings.Tags
        )
    }

    override suspend fun updateInternal(currency: Currency) {
        if (database.transactionDao.noTransactions()) return

        //Projects
        val projects =
            (configuration.projects?.mapNotNull { database.projectDao[it] }
                ?: database.projectDao.all.first())
                .toMutableList()
        val splitProjects = configuration.splitProjects()
        //Date range
        val dates = arrayOfNulls<Date>(2)
        getDateRange(dates)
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
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        val transactionsQuery =
            "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val transactionsCountQuery =
            "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val splitsQuery =
            "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"
        val splitsCountQuery =
            "SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"
        val items = ArrayList<ProjectChartItem>()
        for (i in projects.indices) {
            val project = projects[i]
            //Transactions
            var sum = database.query(
                transactionsQuery,
                arrayOf(
                    project.id.asString(),
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(dates[1])
                )
            ).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            val tCount = database.query(
                transactionsCountQuery,
                arrayOf(
                    project.id.asString(),
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(dates[1])
                )
            ).use { cursor ->
                if (cursor.moveToNext()) cursor.getInt(0) else 0
            }
            //Splits
            sum += database.query(
                splitsQuery,
                arrayOf(
                    project.id.asString(),
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(dates[1])
                )
            ).use { cursor ->
                if (cursor.moveToNext())
                    BigDecimal.valueOf(cursor.getDouble(0))
                else
                    BigDecimal.ZERO
            }
            val sCount = database.query(
                splitsCountQuery,
                arrayOf(
                    project.id.asString(),
                    DateTypeConverter.toString(dates[0]),
                    DateTypeConverter.toString(dates[1])
                )
            ).use { cursor ->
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
        items.forEach { item ->
            item.valueWithChildren = sumSubprojects(item, items, projects, 0)
            item.countWithChildren = countSubprojects(item, items, projects, 0)
            if (!splitProjects) {
                //Only root projects. To view sum with children reassigning value
                item.Value = item.valueWithChildren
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
        val rootIds = HashSet<UUID>()
        for (project in projects) {
            var isChild = false
            for (item in projects) {
                if (project !== item && project.parentId == item.id) {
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
        val newList = ArrayList<Project>()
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

    private fun sumSubprojects(
        item: ProjectChartItem,
        items: List<ProjectChartItem>,
        projects: List<Project>,
        level: Int
    ): BigDecimal {
        var result = BigDecimal.ZERO
        if (level < MAX_PARENT_LEVEL) {
            result = item.Value + projects.filter { it.parentId == item.Id }.sumOf {
                sumSubprojects(
                    items.first { x -> x.Id == it.id },
                    items,
                    projects,
                    level + 1
                )
            }
        }
        return result
    }

    private fun countSubprojects(
        item: ProjectChartItem,
        items: List<ProjectChartItem>,
        projects: List<Project>,
        level: Int
    ): Int {
        var result = 0
        if (level < MAX_PARENT_LEVEL) {
            result = item.count + projects.filter { it.parentId == item.Id }.sumOf {
                countSubprojects(
                    items.first { x -> x.Id == it.id },
                    items,
                    projects,
                    level + 1
                )
            }
        }
        return result
    }

    private fun reorderProject(
        project: Project,
        index: IntArray,
        list: MutableList<ProjectChartItem>
    ) {
        list.firstOrNull { it.Id == project.id }?.let { item ->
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
        val projects = if (configuration.splitProjects()) {
            listOf(chartItem.Id)
        } else {
            val ids = ArrayList<UUID>()
            fillProjects(chartItem.Id, ids)
            ids
        }

        val formatted = projects.joinToString(",") { "'${it.asString()}'" }
        val transactionsConditions =
            StringBuilder("(`Transaction`.ProjectProjectID IN ($formatted))")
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
        val transactionsQuery =
            "SELECT `Transaction`.TransactionID FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $transactionsConditions"
        val splitsQuery =
            "SELECT `Transaction`.TransactionID FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE $splitsConditions"

        //Date range
        val dates = arrayOfNulls<Date>(2)
        getDateRange(dates)

        return SimpleSQLiteQuery(
            "WITH TrdIds AS (SELECT DISTINCT TransactionID FROM ($transactionsQuery UNION $splitsQuery)) "+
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

    private fun fillProjects(parentId: UUID, ids: MutableList<UUID>) {
        ids.add(parentId)
        val projects = database.projectDao.getSubProjects(parentId)
        for ((id) in projects) {
            fillProjects(id, ids)
        }
    }
}
