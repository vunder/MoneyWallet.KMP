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
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilderFactory
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ProjectChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import kotlin.uuid.Uuid

class ProjectsReportCalculator(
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
        //Projects
        val projects =
            (configuration.projects?.mapNotNull { database.projectDao.get(it) }
                ?: database.projectDao.all())
                .toMutableList()
        val splitProjects = configuration.splitProjects()
        //Date range
        val dates = getDateRange()
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("`Transaction`.ProjectProjectID=?")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Transaction")
            .applyConfirmationFilter()
            .applyTagsFilter()
            .append(" AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(Split.ProjectProjectID=?)")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Split")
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
            "SELECT COUNT(`Transaction`.Amount) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${transactionsQueryBuilder.build()}"
        val splitsQuery =
            "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${splitsQueryBuilder.build()}"
        val splitsCountQuery =
            "SELECT COUNT(Split.Amount) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE ${splitsQueryBuilder.build()}"
        val items = ArrayList<ProjectChartItem>()
        for (i in projects.indices) {
            val project = projects[i]
            //Transactions
            var sum = database.transactionDao.sumTransactions(
                RoomRawQuery(transactionsQuery) {
                    it.bindBlob(1, project.id.toByteArray())
                    it.bindText(2, DateTypeConverter.toString(dates[0]))
                    it.bindText(3, DateTypeConverter.toString(dates[1]))
                }
            )
            val tCount = database.transactionDao.sumTransactions(
                RoomRawQuery(transactionsCountQuery) {
                    it.bindBlob(1, project.id.toByteArray())
                    it.bindText(2, DateTypeConverter.toString(dates[0]))
                    it.bindText(3, DateTypeConverter.toString(dates[1]))
                }
            ).toInt()
            //Splits
            sum += database.transactionDao.sumTransactions(
                RoomRawQuery(splitsQuery) {
                    it.bindBlob(1, project.id.toByteArray())
                    it.bindText(2, DateTypeConverter.toString(dates[0]))
                    it.bindText(3, DateTypeConverter.toString(dates[1]))
                }
            )
            val sCount = database.transactionDao.sumTransactions(
                RoomRawQuery(splitsCountQuery) {
                    it.bindBlob(1, project.id.toByteArray())
                    it.bindText(2, DateTypeConverter.toString(dates[0]))
                    it.bindText(3, DateTypeConverter.toString(dates[1]))
                }
            ).toInt()

            val item = ProjectChartItem(id = project.id, name = project.name, value = sum)
            item.count = tCount + sCount
            items.add(item)
            progress((i.toDouble() / projects.size * 100).toInt())
        }

        //Summing subprojects
        items.forEach { item ->
            item.valueWithChildren = sumSubprojects(item, items, projects, 0)
            item.valueWithChildrenText =
                item.valueWithChildren.formatWith(platform, currency, preserveDecimals)
            item.countWithChildren = countSubprojects(item, items, projects, 0)
            if (!splitProjects) {
                //Only root projects. To view sum with children reassigning value
                item.Value = item.valueWithChildren
                item.count = item.countWithChildren
            }
            item.ValueText = item.Value.formatWith(platform, currency, preserveDecimals)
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
        val rootIds = HashSet<Uuid>()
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

        //Calculating total value
        val totalValue = items.sumBigDecimal { x -> x.Value }

        return ReportCalculationResult(
            items,
            totalValue.formatWith(platform, currency, preserveDecimals)
        )
    }

    override suspend fun createTransactionsQuery(chartItem: ChartItem): RoomRawQuery {
        val projects = if (configuration.splitProjects()) {
            listOf(chartItem.Id)
        } else {
            val ids = ArrayList<Uuid>()
            fillProjects(chartItem.Id, ids)
            ids
        }

        val formatted = projects.joinToString(",") { "?" }
        val transactionsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(`Transaction`.ProjectProjectID IN ($formatted))")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Transaction")
            .applyConfirmationFilter()
            .applyTagsFilter()
            .append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
        val splitsQueryBuilder = reportQueryConditionBuilderFactory.create(configuration)
            .append("(Split.ProjectProjectID IN ($formatted))")
            .append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)")
            .applyAccountsFilter()
            .applyReceiversFilter()
            .applyCategoriesFilter("Split")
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
                projects.forEach { add(it.toByteArray()) }
                add(DateTypeConverter.toString(dates[0]))
                add(DateTypeConverter.toString(dates[1]))
                projects.forEach { add(it.toByteArray()) }
                add(DateTypeConverter.toString(dates[0]))
                add(DateTypeConverter.toString(dates[1]))
            }
        )
    }

    private fun sumSubprojects(
        item: ProjectChartItem,
        items: List<ProjectChartItem>,
        projects: List<Project>,
        level: Int
    ): BigDecimal {
        var result = BigDecimal.zero()
        if (level < MAX_PARENT_LEVEL) {
            result = item.Value + projects.filter { it.parentId == item.Id }.sumBigDecimal {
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

    private suspend fun reorderProject(
        project: Project,
        index: IntArray,
        list: MutableList<ProjectChartItem>
    ) {
        list.firstOrNull { it.Id == project.id }?.let { item ->
            list.remove(item)
            list.add(index[0].coerceAtMost(list.size), item)
            ++index[0]
            val level = database.projectDao.getLevel(project.id)
            val prefix = CharArray(level * 5) { ' ' }.concatToString()
            item.Title = prefix + item.Title
            val subProjects = database.projectDao.getSubProjects(project.id)
            for (subProject in subProjects) {
                reorderProject(subProject, index, list)
            }
        }
    }

    private suspend fun fillProjects(parentId: Uuid, ids: MutableList<Uuid>) {
        ids.add(parentId)
        val projects = database.projectDao.getSubProjects(parentId)
        for ((id) in projects) {
            fillProjects(id, ids)
        }
    }
}
