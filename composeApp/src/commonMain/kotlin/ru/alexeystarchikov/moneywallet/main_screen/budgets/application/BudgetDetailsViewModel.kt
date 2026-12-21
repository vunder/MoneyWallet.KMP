package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

import androidx.compose.runtime.Stable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.insertSeparators
import androidx.paging.map
import androidx.room3.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.format.char
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.AmountLeft
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.AmountSpend
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetInfoModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.StatisticsModel
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@Stable
@OptIn(ExperimentalCoroutinesApi::class, FormatStringsInDatetimeFormats::class)
class BudgetDetailsViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val database: IMoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val platform: Platform
) : ViewModel() {
    private val _budgetIdFlow = savedStateHandle.getStateFlow("budgetId", emptyGuid().asString())
    private val _dateFlow = savedStateHandle.getStateFlow("date", currentLocalDateTime().toString())
        .map { LocalDateTime.parse(it) }
    private val _triggerFlow = _budgetIdFlow
        .map { it.toUUID() }
        .filter { it.isNotEmpty() }

    private val _budgetFlow = _triggerFlow
        .flatMapLatest { database.budgetDao.getLive(it) }
        .filterNotNull()
        .shareIn(viewModelScope, SharingStarted.Lazily, 1)

    val budgetId get() = _budgetIdFlow.value.toUUID()

    val budgetInfo = combine(
        _budgetFlow,
        _dateFlow,
        database.currencyRepo.mainCurrency,
        preferenceAccessor.preserveDecimalsFlow
    ) { b, date, mainCurrency, preserveDecimals ->
        val history = database.budgetDao.changes(b.id, date)
        val budget = b.copy(limit = history?.limit ?: b.limit)
        val helper = BudgetTypeHelper(budget, date)
        val budgetBalance = BudgetBalanceHelper.getBudgetBalance(budget, database, date)
        val now = currentLocalDateTime()
        val budgetChanged =
            budget.balance?.compareTo(budgetBalance) != 0 && (now >= helper.dateStart && now <= helper.budgetDateEnd)
        budget.balance = budgetBalance
        if (budgetChanged || (budget.lastUpdate != null && budget.lastUpdate!! < helper.dateStart)) {
            budget.lastUpdate = now
            database.budgetDao.update(budget)
            return@combine null
        }
        return@combine budget.toBudgetInfo(mainCurrency, preserveDecimals, date)
    }
        .filterNotNull()
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            BudgetInfoModel("", "", "", "", AmountSpend.Unknown, "", 0f, AmountLeft.Unknown, "")
        )

    val canGoForward = combine(_budgetFlow, _dateFlow) { budget, date ->
        val helper = BudgetTypeHelper(budget)
        return@combine budget.type != BudgetType.OneTime && helper.dateStart > date
    }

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
        database.currencyRepo.mainCurrency,
        preferenceAccessor.dateFormatFlow
    ) { budget, date, mainCurrency, dateFormat ->
        getStatistics(budget, mainCurrency, date, dateFormat).toImmutableList()
    }

    private val _infoWithPeriodsFlow = MutableStateFlow<Pair<AmountLeft, String>?>(null)
    val infoWithPeriods = _infoWithPeriodsFlow.asStateFlow()

    val transactions: Flow<PagingData<TransactionUiModel>> = combine(
        _budgetFlow,
        _dateFlow,
        preferenceAccessor.preserveDecimalsFlow
    ) { budget, date, preserveDecimals ->
        val budgetTypeHelper =
            BudgetTypeHelper(budget, date)
        return@combine Triple(budget.id, budgetTypeHelper, preserveDecimals)
    }
        .flatMapLatest { (budgetId, budgetTypeHelper, preserveDecimals) ->
            val dateFormat = preferenceAccessor.dateFormatFlow.first().let { fmt ->
                LocalDateTime.Format { byUnicodePattern(fmt) }
            }
            val timeFormat =
                LocalDateTime.Format { byUnicodePattern(preferenceAccessor.timeFormat) }
            val dateProvider: ((LocalDateTime) -> String) = { it.format(dateFormat) }
            val timeProvider: ((LocalDateTime) -> String) =
                if (preferenceAccessor.showTimeFlow.first()) { date ->
                    timeFormat.format(date)
                } else { _ -> "" }
            val currentYear = currentLocalDateTime().year
            val yearProvider: ((LocalDateTime) -> Int?) = {
                val yearValue = it.year
                if (yearValue != currentYear)
                    yearValue
                else
                    null
            }
            val fields = preferenceAccessor.transactionTemplateFieldsFlow.first()
            val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
            val hasProjectField = fields.contains(TransactionTemplateFields.Project)
            val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
            val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

            val groupTransactions = preferenceAccessor.groupTransactionsFlow.first()

            val config = PagingConfig(
                enablePlaceholders = false,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50
            )
            val query = getBudgetTransactionsQuery(budgetId)
            Pager(config, pagingSourceFactory = {
                database.transactionDao.getTransactionsDetails(
                    RoomRawQuery(query) {
                        it.bindText(1, DateTypeConverter.toString(budgetTypeHelper.dateStart))
                        it.bindText(2, DateTypeConverter.toString(budgetTypeHelper.dateEnd))
                        it.bindText(3, DateTypeConverter.toString(budgetTypeHelper.dateStart))
                        it.bindText(4, DateTypeConverter.toString(budgetTypeHelper.dateEnd))
                    }
                )
            }).flow
                .map {
                    it
                        .map { transactionDetails ->
                            TransactionUiModel.DataUiModel.from(
                                transactionDetails,
                                transactionDetails.transaction.amount.formatWith(
                                    platform,
                                    transactionDetails.currency,
                                    preserveDecimals
                                ),
                                yearProvider,
                                dateProvider,
                                timeProvider,
                                hasReceiver = hasReceiverField,
                                hasProject = hasProjectField,
                                hasMemo = hasMemoField,
                                hasTags = hasTagsField
                            )
                        }
                        .insertSeparators { before: TransactionUiModel.DataUiModel?, after: TransactionUiModel.DataUiModel? ->
                            if (groupTransactions
                                && after != null
                                && before?.date?.value?.date != after.date.value.date
                            )
                                TransactionUiModel.SeparatorUiModel(after.date.value.date.toString())
                            else
                                null
                        }
                }
        }

    private suspend fun getBudgetTransactionsQuery(budgetId: Uuid): String {
        val builder = StringBuilder()
        val categoryIds = database.budgetDao.getCategories(budgetId)
            .joinToString(",") { "unhex('${it.id.toHexString()}')" }
        val receiversBuilder = StringBuilder()
        var receiverIds = ""
        for (receiver in database.budgetDao.getReceivers(budgetId)) {
            receiverIds += "'${receiver.id.toHexString()}'" + ","
        }
        if (receiverIds.isNotBlank()) {
            if (database.budgetDao.hasNullReceiver(budgetId)) {
                receiversBuilder.append("(ReceiverReceiverID IS NULL)")
            }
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
            projectIds += "unhex('${project.id.toHexString()}')" + ","
        }
        if (projectIds.isNotBlank()) {
            if (database.budgetDao.hasNullProject(budgetId)) {
                projectsBuilder.append("(ProjectProjectID IS NULL)")
            }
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
        val accountIds = database.budgetDao.getAccounts(budgetId)
        if (accountIds.isNotEmpty()) {
            accountsBuilder
                .append(" (AccountAccountID IN (")
                .append(accountIds.joinToString(",") { "unhex('${it.id.toHexString()}')" })
                .append("))")
        }
        val budgetTags = database.budgetDao.getTagIds(budgetId)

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
        if (budgetTags.isNotEmpty()) {
            builder
                .append(" AND (")
                .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`Transaction`.TransactionID)")
                .append(" AND (TagTransaction.TagId IN (")
                .append(budgetTags.joinToString(",") { "unhex('${it.toHexString()}')" })
                .append("))")
                .append(") > 0")
                .append(")")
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
                    projectsBuilder.toString()
                        .replace("ProjectProjectID", "Split.ProjectProjectID")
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
                COALESCE(Receiver.FullName, Receiver.Name) AS ReceiverName,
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

    private suspend fun getStatistics(
        b: Budget,
        currency: Currency,
        date: LocalDateTime,
        dateFormat: String
    ): List<StatisticsModel> {
        val history = database.budgetDao.changes(b.id, date)
        val budget = b.copy(limit = history?.limit ?: b.limit)
        if (budget.type == BudgetType.OneTime) {
            // Single period - nothing to compare with
            _infoWithPeriodsFlow.update { null }
            return emptyList()
        }

        val periods: MutableList<StatisticsModel> = ArrayList()
        var calendar = date.date
        var totalAmount = BigDecimal.zero()
        var totalDiff = BigDecimal.zero()
        val preserveDecimals = preferenceAccessor.preserveDecimalsFlow.first()
        (0..2).forEach { _ ->
            calendar = when (budget.type) {
                BudgetType.Weekly -> calendar.minus(7, DateTimeUnit.DAY)
                BudgetType.Monthly -> calendar.minus(1, DateTimeUnit.MONTH)
                BudgetType.Yearly -> calendar.minus(1, DateTimeUnit.YEAR)
                BudgetType.OneTime -> return emptyList()
            }
            val helper = BudgetTypeHelper(budget, calendar.atTime(0, 0))
            val period = when (budget.type) {
                BudgetType.Weekly -> {
                    val dateTimeFormat =
                        LocalDateTime.Format { byUnicodePattern(dateFormat) }
                    "${helper.dateStart.format(dateTimeFormat)} - ${
                        helper.budgetDateEnd.format(
                            dateTimeFormat
                        )
                    }"
                }

                BudgetType.Monthly -> platform.getMonthNames()[helper.dateStart.month.number - 1]
                BudgetType.Yearly -> helper.dateStart.year.toString()
                BudgetType.OneTime -> return emptyList()
            }
            val amount = BudgetBalanceHelper.getBudgetBalance(
                budget.id,
                database,
                helper.dateStart,
                helper.dateEnd
            )
            if (amount.compareTo(BigDecimal.ZERO) == 0) return@forEach

            val history = database.budgetDao.changes(budget.id, calendar.atTime(0, 0))
            val budgetLimit = history?.limit ?: budget.limit

            val amountDiff = amount.subtract(budgetLimit)
            val isDiffPositive = amountDiff >= BigDecimal.ZERO
            totalAmount += amount
            totalDiff += amountDiff
            periods.add(
                StatisticsModel(
                    period = period,
                    amount = amount.formatWith(platform, currency, preserveDecimals),
                    amountDiff = if (isDiffPositive)
                        "+" + amountDiff.formatWith(platform, currency, preserveDecimals)
                    else
                        amountDiff.formatWith(platform, currency, preserveDecimals),
                    isDiffPositive = isDiffPositive
                )
            )
        }
        if (totalDiff.abs().toDouble() > 1e-6) {
            periods.add(
                StatisticsModel(
                    period = "",
                    amount = "",
                    amountDiff = (if (totalDiff >= BigDecimal.ZERO) "+" else "")
                            + totalDiff.formatWith(platform, currency, preserveDecimals),
                    isDiffPositive = totalDiff >= BigDecimal.ZERO
                )
            )

            val state: AmountLeft
            val value: String
            if (budget.limit.compareTo(BigDecimal.ZERO) != 0) {
                var amount =
                    if (budget.limit < BigDecimal.ZERO)
                        budget.limit.subtract(budget.balance!!)
                    else
                        budget.limit.add(budget.balance!!)
                amount = amount.subtract(totalDiff)
                if (budget.limit < BigDecimal.ZERO) {
                    state = if (amount > BigDecimal.ZERO)
                        AmountLeft.SpendOverdraft
                    else
                        AmountLeft.Left
                    value = amount.abs().formatWith(platform, currency, preserveDecimals)
                } else {
                    state = if (amount < BigDecimal.ZERO)
                        AmountLeft.OverEarned
                    else
                        AmountLeft.NotEarned
                    value = amount.abs().formatWith(platform, currency, preserveDecimals)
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

    private fun Budget.toBudgetInfo(
        currency: Currency,
        preserveDecimals: Boolean,
        date: LocalDateTime
    ): BudgetInfoModel {
        val amount = limit.subtract(balance!!)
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
                .divide(limit)
                .abs()
                .toFloat() else 0f

        val periods = getBudgetPeriodTitle(this, date)
        return BudgetInfoModel(
            name = this.name,
            periodStart = periods.first,
            periodEnd = periods.second,
            limit = this.limit.abs().formatWith(platform, currency, preserveDecimals),
            spendStatus = spendStatus,
            spend = this.balance!!.abs().formatWith(platform, currency, preserveDecimals),
            spendPart = progress,
            leftStatus = leftStatus,
            left = amount.abs().formatWith(platform, currency, preserveDecimals),
            hasPeriods = type != BudgetType.OneTime
        )
    }

    private fun getBudgetPeriodTitle(
        budget: Budget,
        date: LocalDateTime
    ): Pair<String, String?> {
        val budgetTypeHelper =
            BudgetTypeHelper(budget, date)
        if (budget.type === BudgetType.Weekly) {
            val weekNames = platform.getWeekNames()
            return weekNames[budgetTypeHelper.dateStart.dayOfWeek.ordinal] to weekNames[budgetTypeHelper.budgetDateEnd.dayOfWeek.ordinal]
        } else if (budget.type === BudgetType.Monthly) {
            return if (budget.startDate == null && budget.endDate == null) {
                LocalDate.Format {
                    monthName(MonthNames(platform.getMonthNames()))
                    char(' ')
                    year()
                }.format(budgetTypeHelper.dateStart.date) to null
            } else {
                val dateFormat = LocalDate.Format {
                    day()
                    char(' ')
                    monthName(MonthNames(platform.getMonthNames()))
                }
                dateFormat.format(budgetTypeHelper.dateStart.date) to dateFormat.format(
                    budgetTypeHelper.budgetDateEnd.date
                )
            }
        } else if (budget.type === BudgetType.Yearly) {
            return if (budget.startDate == null && budget.endDate == null) {
                budgetTypeHelper.dateStart.year.toString() to null
            } else {
                val dateFormat = LocalDate.Format {
                    monthName(MonthNames(platform.getMonthNames()))
                    char(' ')
                    year()
                }
                dateFormat.format(budgetTypeHelper.dateStart.date) to dateFormat.format(
                    budgetTypeHelper.budgetDateEnd.date
                )
            }
        } else if (budget.type === BudgetType.OneTime) {
            val dateFormat = LocalDate.Format {
                day()
                char(' ')
                monthName(MonthNames(platform.getMonthNames()))
                char(' ')
                year()
            }
            return dateFormat.format(budgetTypeHelper.dateStart.date) to dateFormat.format(
                budgetTypeHelper.budgetDateEnd.date
            )
        } else
            return "UNKNOWN" to null
    }

    fun prevPeriod() = viewModelScope.launch(Dispatchers.IO) {
        val budget = _budgetFlow.first()
        val date = _dateFlow.first()

        val calendar = when (budget.type) {
            BudgetType.Weekly -> date.date.minus(7, DateTimeUnit.DAY)
            BudgetType.Monthly -> date.date.minus(1, DateTimeUnit.MONTH)
            BudgetType.Yearly -> date.date.minus(1, DateTimeUnit.YEAR)
            BudgetType.OneTime -> return@launch
        }
        savedStateHandle["date"] = calendar.atTime(date.time).toString()
    }

    fun nextPeriod() = viewModelScope.launch(Dispatchers.IO) {
        val budget = _budgetFlow.first()
        val date = _dateFlow.first()

        val calendar = when (budget.type) {
            BudgetType.Weekly -> date.date.plus(1, DateTimeUnit.WEEK)
            BudgetType.Monthly -> date.date.plus(1, DateTimeUnit.MONTH)
            BudgetType.Yearly -> date.date.plus(1, DateTimeUnit.YEAR)
            BudgetType.OneTime -> return@launch
        }
        savedStateHandle["date"] = calendar.atTime(date.time).toString()
    }
}
