package ru.alexeystarchikov.moneywallet.viewModels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.DataSource
import androidx.sqlite.db.SimpleSQLiteQuery
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.math.MathContext
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@HiltViewModel
class BudgetDetailsViewModel @Inject constructor(
    application: Application,
    private val database: MoneyWalletDatabase
) : AndroidViewModel(application) {
    private val currency: Currency? = database.currencyDao.mainCurrency
    private var budget: Budget? = null
    private val budgetData = MutableSharedFlow<Budget>()
    private val periodData = MutableSharedFlow<String>()
    private val limitData = MutableSharedFlow<String>()
    private val spendHeaderData = MutableSharedFlow<String>()
    private val spendData = MutableSharedFlow<String>()
    private val leftHeaderData = MutableSharedFlow<String>()
    private val leftData = MutableSharedFlow<String>()
    private val progressData = MutableSharedFlow<Double>()
    private val statisticsData = MutableSharedFlow<List<PeriodInfo>>()
    private val leftWithPeriodsHeaderData = MutableSharedFlow<String?>()
    private val leftWithPeriodsValueData = MutableSharedFlow<String?>()

    fun setBudget(budget: Budget) {
        this.budget = budget
        viewModelScope.launch {
            val budgetBalance = BudgetBalanceHelper.getBudgetBalance(budget, database)
            val budgetChanged = budget.balance?.compareTo(budgetBalance) != 0
            budget.balance = budgetBalance
            if (budgetChanged) {
                database.budgetDao.update(budget)
            } else {
                budgetData.emit(budget)
                updateBudgetPeriodTitle(budget)
                val amount = budget.limit.subtract(budget.balance)
                if (budget.limit < BigDecimal.ZERO) {
                    spendHeaderData.emit(getApplication<Application>().getString(R.string.budget_details_spend))
                    if (amount > BigDecimal.ZERO) {
                        leftHeaderData.emit(getApplication<Application>().getString(R.string.budget_details_spend_overdraft))
                    } else {
                        leftHeaderData.emit(getApplication<Application>().getString(R.string.budget_details_left))
                    }
                } else {
                    spendHeaderData.emit(getApplication<Application>().getString(R.string.budget_details_earned))
                    if (amount < BigDecimal.ZERO) {
                        leftHeaderData.emit(getApplication<Application>().getString(R.string.budget_details_over_earned))
                    } else {
                        leftHeaderData.emit(getApplication<Application>().getString(R.string.budget_details_not_earned))
                    }
                }
                limitData.emit(currency!!.amountToText(budget.limit.abs()))
                spendData.emit(currency.amountToText(budget.balance!!.abs()))
                leftData.emit(currency.amountToText(amount.abs()))
                progressData.emit(
                    if (budget.limit.compareTo(BigDecimal.ZERO) != 0) budget.balance!!
                        .divide(budget.limit, MathContext.DECIMAL128)
                        .multiply(BigDecimal.valueOf(100))
                        .abs()
                        .toDouble() else 0.0
                )
                refreshPeriods()
            }
        }
    }

    fun period(): SharedFlow<String> {
        return periodData
    }

    fun limit(): SharedFlow<String> {
        return limitData
    }

    fun spendHeader(): SharedFlow<String> {
        return spendHeaderData
    }

    fun spend(): SharedFlow<String> {
        return spendData
    }

    fun leftHeader(): SharedFlow<String> {
        return leftHeaderData
    }

    fun left(): SharedFlow<String> {
        return leftData
    }

    fun progress(): SharedFlow<Double> {
        return progressData
    }

    fun statistics(): SharedFlow<List<PeriodInfo>> {
        return statisticsData
    }

    fun leftWithPeriodsHeader(): SharedFlow<String?> {
        return leftWithPeriodsHeaderData
    }

    fun leftWithPeriodsValue(): SharedFlow<String?> {
        return leftWithPeriodsValueData
    }

    fun transactions(): Flow<DataSource.Factory<Int, Transaction>> {
        return budgetData.map { (id, _, type, _, _, _, startDate, endDate) ->
            val budgetTypeHelper = BudgetTypeHelper(type, startDate, endDate)
            database.transactionDao.getTransactions(
                SimpleSQLiteQuery(
                    getBudgetTransactionsQuery(id), arrayOf<Any>(
                        DateTypeConverter.toString(budgetTypeHelper.dateStart),
                        DateTypeConverter.toString(budgetTypeHelper.dateEnd),
                        DateTypeConverter.toString(budgetTypeHelper.dateStart),
                        DateTypeConverter.toString(budgetTypeHelper.dateEnd)
                    )
                )
            )
        }
    }

    private suspend fun updateBudgetPeriodTitle(budget: Budget) {
        val budgetTypeHelper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate)
        if (budget.type === BudgetType.Weekly) {
            val sdf = SimpleDateFormat("EEEE", Locale.getDefault())
            periodData.emit(
                String.format(
                    Locale.getDefault(),
                    getApplication<Application>().getString(R.string.budget_details_period),
                    sdf.format(budgetTypeHelper.dateStart),
                    sdf.format(budgetTypeHelper.budgetDateEnd)
                )
            )
        } else if (budget.type === BudgetType.Monthly) {
            if (budget.startDate == null && budget.endDate == null) {
                val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                periodData.emit(sdf.format(budgetTypeHelper.dateStart))
            } else {
                val sdf = SimpleDateFormat("dd MMMM", Locale.getDefault())
                periodData.emit(
                    String.format(
                        Locale.getDefault(),
                        getApplication<Application>().getString(R.string.budget_details_period),
                        sdf.format(budgetTypeHelper.dateStart),
                        sdf.format(budgetTypeHelper.budgetDateEnd)
                    )
                )
            }
        } else if (budget.type === BudgetType.Yearly) {
            if (budget.startDate == null && budget.endDate == null) {
                val sdf = SimpleDateFormat("yyyy", Locale.getDefault())
                periodData.emit(sdf.format(budgetTypeHelper.dateStart))
            } else {
                val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                periodData.emit(
                    String.format(
                        Locale.getDefault(),
                        getApplication<Application>().getString(R.string.budget_details_period),
                        sdf.format(budgetTypeHelper.dateStart),
                        sdf.format(budgetTypeHelper.budgetDateEnd)
                    )
                )
            }
        }
    }

    private fun getBudgetTransactionsQuery(budgetId: UUID): String {
        val builder = StringBuilder()
        var categoryIds = ""
        for (category in database.budgetDao.getCategories(budgetId)) {
            categoryIds += "'${category.id.asString()}',"
        }
        if (categoryIds.isNotEmpty()) {
            categoryIds = categoryIds.substring(0, categoryIds.length - 1)
        }
        val receiversBuilder = StringBuilder()
        var receiverIds = ""
        for (receiver in database.budgetDao.getReceivers(budgetId)) {
            if (receiver != null) {
                receiverIds += "'${receiver.id.asString()}'" + ","
            }
        }
        if (database.budgetDao.hasNullReceiver(budgetId)) {
            receiversBuilder.append("(ReceiverReceiverID IS NULL)")
        }
        if (receiverIds.isNotBlank()) {
            receiverIds = receiverIds.substring(0, receiverIds.length - 1)
            var flag = false
            if (receiversBuilder.isNotEmpty()) {
                receiversBuilder
                    .insert(0, "(")
                    .append(" OR")
                flag = true
            }
            receiversBuilder.append(" (ReceiverReceiverID IN (")
                .append(receiverIds)
                .append("))")
            if (flag) {
                receiversBuilder.append(")")
            }
        }
        val projectsBuilder = StringBuilder()
        var projectIds = ""
        for (project in database.budgetDao.getProjects(budgetId)) {
            if (project != null) {
                projectIds += "'${project.id.asString()}'" + ","
            }
        }
        if (database.budgetDao.hasNullProject(budgetId)) {
            projectsBuilder.append("(ProjectProjectID IS NULL)")
        }
        if (projectIds.isNotBlank() || projectsBuilder.isNotEmpty()) {
            if (projectIds.isNotBlank()) {
                projectIds = projectIds.substring(0, projectIds.length - 1)
            }
            var flag = false
            if (projectsBuilder.isNotEmpty()) {
                projectsBuilder
                    .insert(0, "(")
                    .append(" OR")
                flag = true
            }
            projectsBuilder
                .append(" (ProjectProjectID IN (")
                .append(projectIds)
                .append("))")
            if (flag) {
                projectsBuilder.append(")")
            }
        }
        val accountsBuilder = StringBuilder()
        var accountIds = ""
        for (account in database.budgetDao.getAccounts(budgetId)) {
            accountIds += "'${account.id.asString()}'" + ","
        }
        if (accountIds.isNotBlank()) {
            accountIds = accountIds.substring(0, accountIds.length - 1)
            accountsBuilder
                .append(" (AccountAccountID IN (")
                .append(accountIds)
                .append("))")
        }

        //Transactions query
        builder
            .append("SELECT `Transaction`.* FROM `Transaction`")
            .append(" JOIN Account ON (Account.AccountID=AccountAccountID)")
            .append(" WHERE (Date>=?) AND (Date<?) AND (CategoryCategoryID IN (")
            .append(categoryIds).append("))")
            .append(" AND (Account.ConsiderBalance=1)")
        if (receiversBuilder.isNotEmpty()) {
            builder.append(" AND ").append(receiversBuilder)
        }
        if (projectsBuilder.isNotEmpty()) {
            builder.append(" AND ").append(projectsBuilder)
        }
        if (accountsBuilder.isNotEmpty()) {
            builder.append(" AND ").append(accountsBuilder)
        }

        //Splits query
        builder
            .append(" UNION")
            .append(" SELECT `Transaction`.* FROM `Transaction`")
            .append(" JOIN Split ON Split.ParentTransactionTransactionID=`Transaction`.TransactionID")
            .append(" JOIN Account ON (Account.AccountID=AccountAccountID)")
            .append(" WHERE (Date>=?) AND (Date<?) AND (Split.CategoryCategoryID IN (")
            .append(categoryIds)
            .append(")) AND (Account.ConsiderBalance=1)")
        if (projectsBuilder.isNotEmpty()) {
            builder
                .append(" AND ")
                .append(
                    projectsBuilder.toString().replace("ProjectProjectID", "Split.ProjectProjectID")
                )
        }
        if (accountsBuilder.isNotEmpty()) {
            builder.append(" AND ").append(accountsBuilder)
        }

        //Grouping to get rid of duplicates
        builder
            .append(" GROUP BY `Transaction`.TransactionID")
            .append(" ORDER BY `Transaction`.Date DESC")
        return builder.toString()
    }

    private suspend fun refreshPeriods() {
        val periods: MutableList<PeriodInfo> = ArrayList()
        val calendar = Calendar.getInstance(Locale.getDefault())
        var total = BigDecimal.ZERO
        for (i in 0..2) {
            when (budget!!.type) {
                BudgetType.Weekly -> calendar.add(Calendar.DATE, -1)
                BudgetType.Monthly -> calendar.add(Calendar.MONTH, -1)
                BudgetType.Yearly -> calendar.add(Calendar.YEAR, -1)
            }
            val helper =
                BudgetTypeHelper(budget!!.type, budget!!.startDate, budget!!.endDate, calendar.time)
            val pi = PeriodInfo()
            when (budget!!.type) {
                BudgetType.Weekly -> {
                    val sdf: DateFormat = SimpleDateFormat("dd MMMM", Locale.getDefault())
                    pi.Period = String.format(
                        "%s - %s",
                        sdf.format(helper.dateStart),
                        sdf.format(helper.budgetDateEnd)
                    )
                }
                BudgetType.Monthly -> pi.Period =
                    SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(helper.dateStart)
                BudgetType.Yearly -> pi.Period =
                    SimpleDateFormat("yyyy", Locale.getDefault()).format(helper.dateStart)
            }
            val amount = BudgetBalanceHelper.getBudgetBalance(
                budget!!.id,
                database,
                helper.dateStart,
                helper.dateEnd
            )
            if (amount.compareTo(BigDecimal.ZERO) == 0) continue
            pi.Amount = currency!!.amountToText(amount)
            val diffValue = amount.subtract(budget!!.limit)
            if (diffValue > BigDecimal.ZERO) {
                pi.AmountDiff = "+" + currency.amountToText(diffValue)
            } else {
                pi.AmountDiff = currency.amountToText(diffValue)
            }
            total = total.add(diffValue)
            periods.add(pi)
        }
        if (total.compareTo(BigDecimal.ZERO) != 0) {
            val pi = PeriodInfo()
            pi.Period = getApplication<Application>().getString(R.string.total)
            if (total > BigDecimal.ZERO) {
                pi.AmountDiff = "+" + currency!!.amountToText(total)
            } else {
                pi.AmountDiff = currency!!.amountToText(total)
            }
            periods.add(pi)
            if (budget!!.limit.compareTo(BigDecimal.ZERO) != 0) {
                var amount =
                    if (budget!!.limit < BigDecimal.ZERO) budget!!.limit.subtract(budget!!.balance) else budget!!.limit.add(
                        budget!!.balance
                    )
                amount = amount.subtract(total)
                val amountText = if (budget!!.limit < BigDecimal.ZERO) {
                    leftWithPeriodsHeaderData.emit(
                        getApplication<Application>().getString(
                            if (amount > BigDecimal.ZERO) R.string.budget_details_spend_overdraft else R.string.budget_details_left
                        )
                    )
                    "+" + currency.amountToText(amount.abs())
                } else {
                    leftWithPeriodsHeaderData.emit(
                        getApplication<Application>().getString(
                            if (amount < BigDecimal.ZERO) R.string.budget_details_over_earned else R.string.budget_details_not_earned
                        )
                    )
                    "-" + currency.amountToText(amount.abs())
                }
                leftWithPeriodsValueData.emit(amountText)
            } else {
                leftWithPeriodsHeaderData.emit("")
                leftWithPeriodsValueData.emit("")
            }
        }
        statisticsData.emit(periods)
    }

    class PeriodInfo(
        var Period: String = "",
        var Amount: String = "",
        var AmountDiff: String = ""
    )

    init {
        currency?.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(getApplication()))
    }
}
