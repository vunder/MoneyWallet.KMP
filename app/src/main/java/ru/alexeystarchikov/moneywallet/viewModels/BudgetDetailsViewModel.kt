package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.sqlite.db.SimpleSQLiteQuery
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.budgets.domain.AmountLeft
import ru.alexeystarchikov.moneywallet.budgets.domain.AmountSpend
import ru.alexeystarchikov.moneywallet.budgets.domain.BudgetInfoModel
import ru.alexeystarchikov.moneywallet.budgets.domain.StatisticsModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.math.MathContext
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BudgetDetailsViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private var mBudget: Budget? = null
    private val mBudgetFlow = MutableSharedFlow<Budget>()
    private val mLimitFlow = MutableSharedFlow<BigDecimal>()
    private val mAmountSpendStatusFlow = MutableSharedFlow<AmountSpend>()
    private val mAmountSpendFlow = MutableSharedFlow<BigDecimal>()
    private val mAmountLeftStatusFlow = MutableSharedFlow<AmountLeft>()
    private val mAmountLeftFlow = MutableSharedFlow<BigDecimal>()
    private val progressData = MutableSharedFlow<Double>()
    private val statisticsData = MutableSharedFlow<List<PeriodInfo>>()
    private val mLeftWithPeriodsHeaderFlow = MutableSharedFlow<AmountLeft>()
    private val mLeftWithPeriodsValueFlow = MutableSharedFlow<BigDecimal?>()

    val mainCurrency = database.currencyRepo.mainCurrency
    val budget = mBudgetFlow.asSharedFlow()
    val limit = mLimitFlow.asSharedFlow()
    val leftWithPeriodsHeader = mLeftWithPeriodsHeaderFlow.asSharedFlow()
    val leftWithPeriodsValue = mLeftWithPeriodsValueFlow.asSharedFlow()

    private val _notificationsFlow = MutableSharedFlow<String>()
    private val _budgetIdFlow = MutableStateFlow(emptyGuid())
    private val _triggerFlow = merge(flowOf("Budget"), _notificationsFlow)
        .flatMapLatest { _budgetIdFlow }
        .filter { it.isNotEmpty() }

    private val _budgetFlow = _triggerFlow
        .flatMapLatest { database.budgetDao.getLive(it) }
        .filterNotNull()

    val budgetInfo
        get() = _budgetFlow
            .map { budget ->
                val helper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate)
                val budgetBalance = BudgetBalanceHelper.getBudgetBalance(budget, database)
                val budgetChanged = budget.balance?.compareTo(budgetBalance) != 0
                if (budgetChanged || (budget.lastUpdate != null && budget.lastUpdate!! < helper.dateStart)) {
                    budget.balance = budgetBalance
                    budget.lastUpdate =
                        Calendar.getInstance(Locale.getDefault()).time
                    database.budgetDao.update(budget)
                    return@map null
                }
                return@map budget
            }
            .filterNotNull()
            .combine(database.currencyRepo.mainCurrency) { budget, currency ->
                budget.toBudgetInfo(currency)
            }

    val statistics
        get() = _budgetFlow
            .filter { it.balance != null }
            .distinctUntilChanged { old, new ->
                old.balance != new.balance
                        && old.limit == new.limit
                        && old.type == new.type
                        && old.startDate == new.startDate
                        && old.endDate == new.endDate
            }
            .combine(database.currencyRepo.mainCurrency) { budget, currency ->
                getStatistics(budget, currency)
            }

    fun setBudgetId(id: UUID) = _budgetIdFlow.update { id }

    fun setBudget(budget: Budget) {
        mBudget = budget
        viewModelScope.launch {
            val budgetBalance = BudgetBalanceHelper.getBudgetBalance(budget, database)
            val budgetChanged = budget.balance?.compareTo(budgetBalance) != 0
            budget.balance = budgetBalance
            if (budgetChanged) {
                database.budgetDao.update(budget)
            } else {
                mBudgetFlow.emit(budget)
                val amount = budget.limit.subtract(budget.balance)
                if (budget.limit < BigDecimal.ZERO) {
                    mAmountSpendStatusFlow.emit(AmountSpend.Spend)
                    if (amount > BigDecimal.ZERO) {
                        mAmountLeftStatusFlow.emit(AmountLeft.SpendOverdraft)
                    } else {
                        mAmountLeftStatusFlow.emit(AmountLeft.Left)
                    }
                } else {
                    mAmountSpendStatusFlow.emit(AmountSpend.Earned)
                    if (amount < BigDecimal.ZERO) {
                        mAmountLeftStatusFlow.emit(AmountLeft.OverEarned)
                    } else {
                        mAmountLeftStatusFlow.emit(AmountLeft.NotEarned)
                    }
                }
                mLimitFlow.emit(budget.limit.abs())
                mAmountSpendFlow.emit(budget.balance!!.abs())
                mAmountLeftFlow.emit(amount.abs())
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

    fun progress(): SharedFlow<Double> {
        return progressData
    }

    fun transactions(): Flow<PagingData<Transaction>> = mBudgetFlow
        .map { (id, _, type, _, _, _, startDate, endDate) ->
            val budgetTypeHelper = BudgetTypeHelper(type, startDate, endDate)
            database.transactionDao.getTransactions(
                SimpleSQLiteQuery(
                    getBudgetTransactionsQuery(id),
                    arrayOf(
                        DateTypeConverter.toString(budgetTypeHelper.dateStart),
                        DateTypeConverter.toString(budgetTypeHelper.dateEnd),
                        DateTypeConverter.toString(budgetTypeHelper.dateStart),
                        DateTypeConverter.toString(budgetTypeHelper.dateEnd)
                    )
                )
            )
        }
        .flatMapLatest { factory ->
            val config = PagingConfig(
                enablePlaceholders = true,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50
            )
            Pager(config, pagingSourceFactory = factory.asPagingSourceFactory()).flow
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

    private fun getStatistics(budget: Budget, currency: Currency): List<StatisticsModel> {
        val periods: MutableList<StatisticsModel> = ArrayList()
        val calendar = Calendar.getInstance(Locale.getDefault())
        for (i in 0..2) {
            when (budget.type) {
                BudgetType.Weekly -> calendar.add(Calendar.DATE, -1)
                BudgetType.Monthly -> calendar.add(Calendar.MONTH, -1)
                BudgetType.Yearly -> calendar.add(Calendar.YEAR, -1)
            }
            val helper =
                BudgetTypeHelper(
                    budget.type,
                    budget.startDate,
                    budget.endDate,
                    calendar.time
                )
            val period = when (budget.type) {
                BudgetType.Weekly -> {
                    val sdf: DateFormat = SimpleDateFormat("dd MMMM", Locale.getDefault())
                    String.format(
                        "%s - %s",
                        sdf.format(helper.dateStart),
                        sdf.format(helper.budgetDateEnd)
                    )
                }

                BudgetType.Monthly -> SimpleDateFormat("LLLL yyyy", Locale.getDefault()).format(
                    helper.dateStart
                )

                BudgetType.Yearly -> SimpleDateFormat(
                    "yyyy",
                    Locale.getDefault()
                ).format(helper.dateStart)
            }
            val amount = BudgetBalanceHelper.getBudgetBalance(
                budget.id,
                database,
                helper.dateStart,
                helper.dateEnd
            )
            if (amount.compareTo(BigDecimal.ZERO) == 0) continue

            val amountDiff = amount.subtract(budget.limit)
            val isDiffPositive = amountDiff >= BigDecimal.ZERO
            periods.add(
                StatisticsModel(
                    period = period,
                    amount = currency.amountToText(amount),
                    amountDiff = if (isDiffPositive)
                        "+" + currency.amountToText(amountDiff)
                    else
                        currency.amountToText(amountDiff),
                    isDiffPositive = isDiffPositive
                )
            )
        }
//        if (total.compareTo(BigDecimal.ZERO) != 0) {
//            val pi = PeriodInfo()
//            pi.amountDiff = total
//            periods.add(pi)
//            if (mBudget!!.limit.compareTo(BigDecimal.ZERO) != 0) {
//                var amount =
//                    if (mBudget!!.limit < BigDecimal.ZERO) mBudget!!.limit.subtract(mBudget!!.balance) else mBudget!!.limit.add(
//                        mBudget!!.balance
//                    )
//                amount = amount.subtract(total)
//                if (mBudget!!.limit < BigDecimal.ZERO) {
//                    mLeftWithPeriodsHeaderFlow.emit(
//                        if (amount > BigDecimal.ZERO) AmountLeft.SpendOverdraft else AmountLeft.Left
//                    )
//                    mLeftWithPeriodsValueFlow.emit(amount.abs())
//                } else {
//                    mLeftWithPeriodsHeaderFlow.emit(
//                        if (amount < BigDecimal.ZERO) AmountLeft.OverEarned else AmountLeft.NotEarned
//                    )
//                    mLeftWithPeriodsValueFlow.emit(amount.abs().negate())
//                }
//            } else {
//                mLeftWithPeriodsHeaderFlow.emit(AmountLeft.Unknown)
//                mLeftWithPeriodsValueFlow.emit(null)
//            }
//        }
        return periods
    }

    private suspend fun refreshPeriods() {
        val periods: MutableList<PeriodInfo> = ArrayList()
        val calendar = Calendar.getInstance(Locale.getDefault())
        var total = BigDecimal.ZERO
        for (i in 0..2) {
            when (mBudget!!.type) {
                BudgetType.Weekly -> calendar.add(Calendar.DATE, -1)
                BudgetType.Monthly -> calendar.add(Calendar.MONTH, -1)
                BudgetType.Yearly -> calendar.add(Calendar.YEAR, -1)
            }
            val helper =
                BudgetTypeHelper(
                    mBudget!!.type,
                    mBudget!!.startDate,
                    mBudget!!.endDate,
                    calendar.time
                )
            val pi = PeriodInfo()
            when (mBudget!!.type) {
                BudgetType.Weekly -> {
                    val sdf: DateFormat = SimpleDateFormat("dd MMMM", Locale.getDefault())
                    pi.period = String.format(
                        "%s - %s",
                        sdf.format(helper.dateStart),
                        sdf.format(helper.budgetDateEnd)
                    )
                }

                BudgetType.Monthly -> pi.period =
                    SimpleDateFormat("LLLL yyyy", Locale.getDefault()).format(helper.dateStart)

                BudgetType.Yearly -> pi.period =
                    SimpleDateFormat("yyyy", Locale.getDefault()).format(helper.dateStart)
            }
            val amount = BudgetBalanceHelper.getBudgetBalance(
                mBudget!!.id,
                database,
                helper.dateStart,
                helper.dateEnd
            )
            if (amount.compareTo(BigDecimal.ZERO) == 0) continue
            pi.amount = amount
            pi.amountDiff = amount.subtract(mBudget!!.limit)
            total = total.add(pi.amountDiff)
            periods.add(pi)
        }
        if (total.compareTo(BigDecimal.ZERO) != 0) {
            val pi = PeriodInfo()
            pi.amountDiff = total
            periods.add(pi)
            if (mBudget!!.limit.compareTo(BigDecimal.ZERO) != 0) {
                var amount =
                    if (mBudget!!.limit < BigDecimal.ZERO) mBudget!!.limit.subtract(mBudget!!.balance) else mBudget!!.limit.add(
                        mBudget!!.balance
                    )
                amount = amount.subtract(total)
                if (mBudget!!.limit < BigDecimal.ZERO) {
                    mLeftWithPeriodsHeaderFlow.emit(
                        if (amount > BigDecimal.ZERO) AmountLeft.SpendOverdraft else AmountLeft.Left
                    )
                    mLeftWithPeriodsValueFlow.emit(amount.abs())
                } else {
                    mLeftWithPeriodsHeaderFlow.emit(
                        if (amount < BigDecimal.ZERO) AmountLeft.OverEarned else AmountLeft.NotEarned
                    )
                    mLeftWithPeriodsValueFlow.emit(amount.abs().negate())
                }
            } else {
                mLeftWithPeriodsHeaderFlow.emit(AmountLeft.Unknown)
                mLeftWithPeriodsValueFlow.emit(null)
            }
        }
        statisticsData.emit(periods)
    }

    private fun Budget.toBudgetInfo(currency: Currency): BudgetInfoModel {
        val amount = limit.subtract(balance)
        val spendStatus: AmountSpend
        val leftStatus: AmountLeft
        if (limit < BigDecimal.ZERO) {
            spendStatus = AmountSpend.Spend
            leftStatus = if (amount > BigDecimal.ZERO) {
                AmountLeft.SpendOverdraft
            } else {
                AmountLeft.Left
            }
        } else {
            spendStatus = AmountSpend.Earned
            leftStatus = if (amount < BigDecimal.ZERO) {
                AmountLeft.OverEarned
            } else {
                AmountLeft.NotEarned
            }
        }
        val progress = if (limit.abs().toDouble() > 1e-6)
            balance!!
                .divide(limit, MathContext.DECIMAL128)
                .abs()
                .toFloat() else 0f

        val periods = getBudgetPeriodTitle(this)
        return BudgetInfoModel(
            name = this.name,
            periodStart = periods.first,
            periodEnd = periods.second,
            limit = currency.amountToText(this.limit.abs()),
            spendStatus = spendStatus,
            spend = currency.amountToText(this.balance!!.abs()),
            spendPart = progress,
            leftStatus = leftStatus,
            left = currency.amountToText(amount.abs())
        )
    }

    private fun getBudgetPeriodTitle(budget: Budget): Pair<String, String?> {
        val budgetTypeHelper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate)
        if (budget.type === BudgetType.Weekly) {
            val sdf = SimpleDateFormat("EEEE", Locale.getDefault())
            return sdf.format(budgetTypeHelper.dateStart) to sdf.format(budgetTypeHelper.budgetDateEnd)
        } else if (budget.type === BudgetType.Monthly) {
            return if (budget.startDate == null && budget.endDate == null) {
                val sdf = SimpleDateFormat("LLLL yyyy", Locale.getDefault())
                sdf.format(budgetTypeHelper.dateStart) to null
            } else {
                val sdf = SimpleDateFormat("dd MMMM", Locale.getDefault())
                sdf.format(budgetTypeHelper.dateStart) to sdf.format(budgetTypeHelper.budgetDateEnd)
            }
        } else if (budget.type === BudgetType.Yearly) {
            return if (budget.startDate == null && budget.endDate == null) {
                val sdf = SimpleDateFormat("yyyy", Locale.getDefault())
                sdf.format(budgetTypeHelper.dateStart) to null
            } else {
                val sdf = SimpleDateFormat("LLLL yyyy", Locale.getDefault())
                sdf.format(budgetTypeHelper.dateStart) to sdf.format(budgetTypeHelper.budgetDateEnd)
            }
        } else
            return "UNKNOWN" to null
    }

    class PeriodInfo(
        var period: String = "",
        var amount: BigDecimal = BigDecimal.ZERO,
        var amountDiff: BigDecimal = BigDecimal.ZERO
    )
}
