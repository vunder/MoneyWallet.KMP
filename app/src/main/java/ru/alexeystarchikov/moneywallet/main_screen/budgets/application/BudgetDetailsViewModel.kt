package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.insertSeparators
import androidx.paging.map
import androidx.sqlite.db.SimpleSQLiteQuery
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.AmountLeft
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.AmountSpend
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetInfoModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.StatisticsModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.math.MathContext
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BudgetDetailsViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor
) : ViewModel() {
    private val _notificationsFlow = MutableSharedFlow<String>()
    private val _budgetIdFlow = savedStateHandle.getStateFlow("budgetId", emptyGuid())
    private val _dateFlow = savedStateHandle.getStateFlow("date", Date())
    private val _triggerFlow = merge(flowOf("Budget"), _notificationsFlow)
        .flatMapLatest { _budgetIdFlow }
        .filter { it.isNotEmpty() }

    private val _budgetFlow = _triggerFlow
        .flatMapLatest { database.budgetDao.getLive(it) }
        .filterNotNull()
    private val _mainCurrencyFlow = database.currencyRepo.mainCurrency
        .onEach { it.setPreserveDecimals(preferenceAccessor.preserveDecimals) }
        .shareIn(viewModelScope, SharingStarted.Lazily, 1)

    val budgetId get() = _budgetIdFlow.value

    val budgetInfo = combine(
        _budgetFlow,
        _dateFlow,
        _mainCurrencyFlow
    ) { budget, date, mainCurrency ->
        val helper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate, date)
        val budgetBalance = BudgetBalanceHelper.getBudgetBalance(budget, database, date)
        val now = Date()
        val budgetChanged = budget.balance?.compareTo(budgetBalance) != 0 && (now >= helper.dateStart && now <= helper.budgetDateEnd)
        budget.balance = budgetBalance
        if (budgetChanged || (budget.lastUpdate != null && budget.lastUpdate!! < helper.dateStart)) {
            budget.lastUpdate =
                Calendar.getInstance(Locale.getDefault()).time
            database.budgetDao.update(budget)
            return@combine null
        }
        return@combine budget.toBudgetInfo(mainCurrency, date)
    }
        .filterNotNull()
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            BudgetInfoModel("", "", "", "", AmountSpend.Unknown, "", 0f, AmountLeft.Unknown, "")
        )

    val statistics = combine(
        _budgetFlow
            .filter { it.balance != null }
            .distinctUntilChanged { old, new ->
                old.balance != new.balance
                        && old.limit == new.limit
                        && old.type == new.type
                        && old.startDate == new.startDate
                        && old.endDate == new.endDate
            },
        _dateFlow,
        _mainCurrencyFlow
    ) { budget, date, mainCurrency ->
        getStatistics(budget, mainCurrency, date).toImmutableList()
    }

    private val _infoWithPeriodsFlow = MutableStateFlow<Pair<AmountLeft, String>?>(null)
    val infoWithPeriods = _infoWithPeriodsFlow.asStateFlow()

    val transactions = combine(_budgetFlow, _dateFlow) { budget, date ->
        val budgetTypeHelper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate, date)
        database.transactionDao.getTransactionsDetails(
            SimpleSQLiteQuery(
                getBudgetTransactionsQuery(budget.id),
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
                enablePlaceholders = false,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50
            )
            Pager(config, pagingSourceFactory = factory.asPagingSourceFactory()).flow
                .map { pagingData ->
                    val dateFormat = SimpleDateFormat(
                        preferenceAccessor.dateFormat,
                        Locale.getDefault()
                    )
                    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                    val dateProvider: ((Date) -> String) = { dateFormat.format(it) }
                    val timeProvider: ((Date) -> String) =
                        if (preferenceAccessor.showTime) { date ->
                            timeFormat.format(date)
                        } else { _ -> "" }
                    val currentYear = YearMonth.now().year
                    val yearProvider: ((LocalDate) -> Int?) = {
                        val yearValue = it.year
                        if (yearValue != currentYear)
                            yearValue
                        else
                            null
                    }
                    val dayMonthProvider: ((Date) -> LocalDate) = {
                        val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                            time = it
                        }

                        LocalDate.of(
                            calendar[Calendar.YEAR],
                            calendar[Calendar.MONTH] + 1,
                            calendar[Calendar.DAY_OF_MONTH]
                        )
                    }
                    val preserveDecimals = preferenceAccessor.preserveDecimals
                    val fields = preferenceAccessor.transactionTemplateFields
                    val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
                    val hasProjectField = fields.contains(TransactionTemplateFields.Project)
                    val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
                    val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

                    pagingData.map {
                        it.currency.setPreserveDecimals(preserveDecimals)
                        TransactionUiModel.DataUiModel.from(
                            it,
                            dayMonthProvider,
                            yearProvider,
                            dateProvider,
                            timeProvider,
                            memoProcessor,
                            hasReceiver = hasReceiverField,
                            hasProject = hasProjectField,
                            hasMemo = hasMemoField,
                            hasTags = hasTagsField
                        )
                    }
                        .insertSeparators { before: TransactionUiModel.DataUiModel?, after: TransactionUiModel.DataUiModel? ->
                            if (preferenceAccessor.groupTransactions
                                && after != null
                                && before?.date?.dayMonth != after.date.dayMonth
                            )
                                TransactionUiModel.SeparatorUiModel(after.date.dayMonth.toString())
                            else
                                null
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

        return """
            WITH TrdIds AS (SELECT DISTINCT TransactionID FROM ($builder))

            SELECT
                t.*,
                EXISTS(SELECT 1 FROM Split WHERE ParentTransactionTransactionID=t.TransactionID) as HasSplits,
                (TransactionLocation.TransactionLocationID IS NOT NULL) as HasLocation,
                EXISTS(SELECT 1 FROM TransactionImage WHERE ParentTransactionTransactionID=t.TransactionID) as HasImages,
                Account.Name AS AccountName,
                Account.Type AS AccountType,
                Account.CurrencyCurrencyID AS AccountCurrencyID,
                Receiver.Name AS ReceiverName,
                Category.FullName AS CategoryName,
                Project.FullName AS ProjectName,
                OtherAccount.Name AS OtherAccountName,
                OtherAccount.Type AS OtherAccountType
            FROM `Transaction` t
            JOIN TrdIds ON TrdIds.TransactionID=t.TransactionID
            LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=t.TransactionID
            JOIN Account ON Account.AccountID=t.AccountAccountID
            LEFT JOIN Receiver ON Receiver.ReceiverID=t.ReceiverReceiverID
            LEFT JOIN Category ON Category.CategoryID=t.CategoryCategoryID
            LEFT JOIN Project ON Project.ProjectID=t.ProjectProjectID
            LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID
            LEFT JOIN Account OtherAccount ON OtherAccount.AccountID=ot.AccountAccountID
            ORDER BY t.Date DESC
            """
    }

    private fun getStatistics(
        budget: Budget,
        currency: Currency,
        date: Date
    ): List<StatisticsModel> {
        val periods: MutableList<StatisticsModel> = ArrayList()
        val calendar = Calendar.getInstance(Locale.getDefault()).apply { time = date }
        var totalAmount = BigDecimal.ZERO
        var totalDiff = BigDecimal.ZERO
        for (i in 0..2) {
            when (budget.type) {
                BudgetType.Weekly -> calendar.add(Calendar.DATE, -7)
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
            totalAmount += amount
            totalDiff += amountDiff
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
        if (totalDiff.abs().toDouble() > 1e-6) {
            periods.add(
                StatisticsModel(
                    period = "",
                    amount = "",
                    amountDiff = (if (totalDiff >= BigDecimal.ZERO) "+" else "") + currency.amountToText(
                        totalDiff
                    ),
                    isDiffPositive = totalDiff >= BigDecimal.ZERO
                )
            )

            val state: AmountLeft
            val value: String
            if (budget.limit.compareTo(BigDecimal.ZERO) != 0) {
                var amount =
                    if (budget.limit < BigDecimal.ZERO)
                        budget.limit.subtract(budget.balance)
                    else
                        budget.limit.add(budget.balance)
                amount = amount.subtract(totalDiff)
                if (budget.limit < BigDecimal.ZERO) {
                    state = if (amount > BigDecimal.ZERO)
                        AmountLeft.SpendOverdraft
                    else
                        AmountLeft.Left
                    value = currency.amountToText(amount.abs())
                } else {
                    state = if (amount < BigDecimal.ZERO)
                        AmountLeft.OverEarned
                    else
                        AmountLeft.NotEarned
                    value = currency.amountToText(amount.abs())
                }
            } else {
                state = AmountLeft.Unknown
                value = ""
            }
            _infoWithPeriodsFlow.update { state to value }
        } else {
            _infoWithPeriodsFlow.update { null }
        }
        return periods
    }

    private fun Budget.toBudgetInfo(currency: Currency, date: Date): BudgetInfoModel {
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

        val periods = getBudgetPeriodTitle(this, date)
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

    private fun getBudgetPeriodTitle(budget: Budget, date: Date): Pair<String, String?> {
        val budgetTypeHelper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate, date)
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

    fun prevPeriod() {
        viewModelScope.launch {
            val budget = _budgetFlow.first()
            val date = _dateFlow.first()

            val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                time = date
                when (budget.type) {
                    BudgetType.Weekly -> add(Calendar.DATE, -7)
                    BudgetType.Monthly -> add(Calendar.MONTH, -1)
                    BudgetType.Yearly -> add(Calendar.YEAR, -1)
                }
            }
            savedStateHandle["date"] = calendar.time
        }
    }

    fun nextPeriod() {
        viewModelScope.launch {
            val budget = _budgetFlow.first()
            val date = _dateFlow.first()

            val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                time = date
                when (budget.type) {
                    BudgetType.Weekly -> add(Calendar.DATE, 7)
                    BudgetType.Monthly -> add(Calendar.MONTH, 1)
                    BudgetType.Yearly -> add(Calendar.YEAR, 1)
                }
            }
            savedStateHandle["date"] = calendar.time
        }
    }
}
