package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room3.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.getFlow
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper
import ru.alexeystarchikov.moneywallet.helpers.fromEpochMilliseconds
import ru.alexeystarchikov.moneywallet.helpers.isoWeekNumber
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardAccounts
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardAccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardAccountsUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardOperationUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.RecentOperation
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.RecentOperations
import ru.alexeystarchikov.moneywallet.dao.getRecentTransactionsDetails
import ru.alexeystarchikov.moneywallet.dao.getExpensesByCategory
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.CategoryPie
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.range
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.PaceChart
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.PaceUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardChartMode
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.WindowChart
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DayChart
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DayChartUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.WindowUiState
import ru.alexeystarchikov.moneywallet.dao.getDailyExpenses
import ru.alexeystarchikov.moneywallet.currentPlatform
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.atTime
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.CategorySliceUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.CategoriesPieUiState
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.helpers.toSystemLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValuesState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.History.Companion.mutateWith
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.services.notifications.models.SqlTableNotification
import kotlin.time.Instant

@Immutable
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val database: IMoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val platform: Platform,
    private val transactionPreferences: TransactionPreferenceAccessor,
    private val timeService: TimeService
) : ViewModel() {
    private val dailyFormat = LocalDate.Format {
        day()
        char(' ')
        monthName(MonthNames(platform.getShortMonthNames()))
    }
    private val monthlyFormat = LocalDate.Format {
        monthName(MonthNames(platform.getShortMonthNames()))
        char(' ')
        year()
    }
    private val yearlyFormat = LocalDate.Format {
        year()
    }
    private val dateFormat = LocalDate.Format {
        day()
        char('.')
        monthNumber()
        char('.')
        year()
    }
    private var mainCurrency = Currency.UNKNOWN
    private var preserveDecimals = true

    private val _today = MutableStateFlow(timeService.getLocalDate())

    /** The day the dashboard is shown for, updated by [triggerDate] */
    val today = _today.asStateFlow()

    private val _valuesState = MutableStateFlow(DashboardValuesState.Empty)
    private val _currentDate =
        savedStateHandle.getStateFlow("Date", dateFormat.format(timeService.getLocalDate()))
            .onEach { Log.d("ViewModel", "DashboardViewModel _currentDate=$it") }
            .onEach { GlobalBus.post(SqlTableNotification("ScheduledTransaction")) } // Forcing ScheduledTransaction sql notification to force scheduled transactions update within ScheduledTransactionsViewModel

    // Re-derive titles on day change too (raw saved-state flow: avoids re-posting _currentDate's side effect)
    private val _initialDashboardState = savedStateHandle.getStateFlow("Date", "")
        .map { _valuesState.value }
        .map { state ->
            val today = timeService.getLocalDate()
            val dailyText = dailyFormat.format(today)
            val monthlyText = monthlyFormat.format(today)
            val yearlyText = yearlyFormat.format(today)

            state.copy(
                dailyTitle = dailyText,
                weekNumber = today.isoWeekNumber(),
                monthTitle = monthlyText,
                yearlyTitle = yearlyText
            )
        }

    private val _forceTransactionsUpdate = MutableStateFlow(0)

    val totalValues = _initialDashboardState
        .combine(_forceTransactionsUpdate) { source, _ -> source }
        .filter { mainCurrency != Currency.UNKNOWN }
        .flatMapLatest { state ->
            var isFirstEmission = true
            dashboardStorage.data
                .onEach {
                    if (it == null) {
                        Log.d("DashboardViewModel", "null total values: triggering updates")
                        updateValues(forceUpdate = true)
                    }
                }
                .filterNotNull()
                .runningFold(
                    initial = state,
                    operation = { accumulator, new ->
                        val skipAnimation =
                            (new.isNew || isFirstEmission).also { isFirstEmission = false }
                        accumulator.copy(
                            dailyIncome = accumulator.dailyIncome.mutateWith(
                                new.dailyIncome,
                                skipAnimation
                            ),
                            dailyExpense = accumulator.dailyExpense.mutateWith(
                                new.dailyExpense,
                                skipAnimation
                            ),
                            weeklyIncome = accumulator.weeklyIncome.mutateWith(
                                new.weeklyIncome,
                                skipAnimation
                            ),
                            weeklyExpense = accumulator.weeklyExpense.mutateWith(
                                new.weeklyExpense,
                                skipAnimation
                            ),
                            monthlyIncome = accumulator.monthlyIncome.mutateWith(
                                new.monthlyIncome,
                                skipAnimation
                            ),
                            monthlyExpense = accumulator.monthlyExpense.mutateWith(
                                new.monthlyExpense,
                                skipAnimation
                            ),
                            yearlyIncome = accumulator.yearlyIncome.mutateWith(
                                new.yearlyIncome,
                                skipAnimation
                            ),
                            yearlyExpense = accumulator.yearlyExpense.mutateWith(
                                new.yearlyExpense,
                                skipAnimation
                            ),
                            total = accumulator.total.mutateWith(new.total, skipAnimation)
                        )
                    }
                )
                .onEach { x -> _valuesState.update { x } }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            DashboardValuesState.Empty
        )

    /** Bumped after sync: it writes through its own connection, so Room flows do not see the changes. */
    private val _syncVersion = MutableStateFlow(0)

    private fun <T> requeryOnSync(query: () -> Flow<T>): Flow<T> = _syncVersion.flatMapLatest { query() }

    // DAO, not accountRepo.all: that one is shared and would replay the pre-sync list
    val noAccountsFlow = requeryOnSync { database.accountDao.all }.map { it.isEmpty() }

    /** Accounts widget (#79): same stored-balance source as the accounts list; no extra query. */
    val accounts = combine(
        requeryOnSync { database.accountRepo.allWithBalanceNoCache },
        appPreferenceAccessor.accountsOrderFlow,
        database.currencyRepo.observeAll.map { list -> list.associateBy { it.id } },
        transactionPreferences.preserveDecimalsFlow
    ) { accounts, order, currencies, preserve ->
        val selection = DashboardAccounts.select(accounts, order)
        val items = selection.shown
            .map { account ->
                val currency = currencies[account.currencyId] ?: Currency.UNKNOWN
                val balance = account.balance ?: BigDecimal.ZERO
                DashboardAccountUiModel(
                    id = account.id,
                    name = account.name,
                    balance = AccountBalance(balance, balance.formatWith(platform, currency, preserve)),
                    muted = DashboardAccounts.isMuted(account)
                )
            }
            .toImmutableList()
        DashboardAccountsUiState(items, selection.openCount)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardAccountsUiState.Empty)

    /** Recent operations widget (#80): last operations, a transfer counts as one. */
    val recentOperations = combine(
        requeryOnSync { database.transactionDao.getRecentTransactionsDetails(RecentOperations.WINDOW) },
        transactionPreferences.preserveDecimalsFlow
    ) { rows, preserve ->
        fun money(d: TransactionDetails) =
            AccountBalance(d.transaction.amount, d.transaction.amount.formatWith(platform, d.currency, preserve))
        RecentOperations.build(rows).map { op ->
            val sent = op.sent
            when (op) {
                is RecentOperation.Single -> DashboardOperationUiModel(
                    id = sent.transaction.id,
                    title = sent.categoryName ?: sent.receiverName ?: sent.accountName.orEmpty(),
                    subtitle = sent.accountName.takeIf { sent.categoryName != null || sent.receiverName != null },
                    amount = money(sent),
                    received = null,
                    isTransfer = false
                )
                is RecentOperation.Transfer -> DashboardOperationUiModel(
                    id = sent.transaction.id,
                    title = transferTitle(sent, op.received),
                    subtitle = null,
                    amount = money(sent),
                    received = op.receivedIfDifferentCurrency?.let { money(it).text },
                    isTransfer = true
                )
            }
        }.toImmutableList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), persistentListOf())

    private fun transferTitle(sent: TransactionDetails, received: TransactionDetails?): String {
        val here = sent.accountName.orEmpty()
        val other = (received?.accountName ?: sent.otherAccountName).orEmpty()
        // only the receiving half known: money came from the other account
        return if (received == null && sent.transaction.amount > BigDecimal.ZERO) "$other → $here" else "$here → $other"
    }

    /** Selected Dashboard period; persisted in preferences only. */
    val period = appPreferenceAccessor.dashboardPeriodFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, DashboardPeriod.Default)

    /** Categories pie (#81): expenses of the selected period by root category, top 4 + "Other". */
    val categoriesPie = combine(
        period,
        _currentDate,
        appPreferenceAccessor.yearlyDashboardValuesMonthFlow.distinctUntilChanged()
    ) { p, _, month -> DashboardHelper(month).range(p) }
        .distinctUntilChanged()
        .flatMapLatest { (start, end) ->
            combine(
                requeryOnSync { database.transactionDao.getExpensesByCategory(start, end) },
                requeryOnSync { database.categoryDao.all },
                database.currencyRepo.mainCurrency,
                transactionPreferences.preserveDecimalsFlow
            ) { amounts, categories, currency, preserve ->
                val slices = CategoryPie.build(amounts, categories)
                val total = slices.fold(BigDecimal.ZERO) { acc, s -> acc + s.amount }
                val items = slices.map { s ->
                    CategorySliceUiModel(
                        name = (s as? CategoryPie.Slice.Category)?.name,
                        amountText = s.amount.formatWith(platform, currency, preserve),
                        share = s.amount.divide(total, DecimalMode(10, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)).floatValue(false)
                    )
                }.toImmutableList()
                CategoriesPieUiState(items, total.formatWith(platform, currency, preserve))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoriesPieUiState.Empty)

    /** Pace chart (#82): current vs previous period, cumulative expense; null in DAY mode. */
    val pace = combine(
        period,
        _currentDate,
        appPreferenceAccessor.yearlyDashboardValuesMonthFlow.distinctUntilChanged()
    ) { p, _, month ->
        val today = timeService.getLocalDate()
        val helper = DashboardHelper("${currentPlatform.language}-${currentPlatform.country}", today.atTime(0, 0), month)
        val (start, end) = helper.range(p)
        Triple(p, today, PaceChart.bounds(p, start.date, end.date))
    }
        .distinctUntilChanged()
        .flatMapLatest { (p, today, bounds) ->
            if (bounds == null) return@flatMapLatest flowOf(null)
            combine(
                requeryOnSync {
                    database.transactionDao.getDailyExpenses(bounds.previousStart.atTime(0, 0), bounds.currentEnd.atTime(0, 0))
                },
                database.currencyRepo.mainCurrency,
                transactionPreferences.preserveDecimalsFlow
            ) { rows, currency, preserve ->
                val daily = rows.associate { LocalDate.parse(it.day) to it.amount.negate() }
                val pace = PaceChart.build(p, bounds, today, daily)
                fun text(v: BigDecimal) = v.negate().formatWith(platform, currency, preserve)
                PaceUiState(
                    period = p,
                    currentStart = bounds.currentStart,
                    previousStart = bounds.previousStart,
                    current = pace.current.map { it.floatValue(false) }.toImmutableList(),
                    previous = pace.previous.map { it.floatValue(false) }.toImmutableList(),
                    bucketCount = pace.bucketCount,
                    mark = pace.mark,
                    currentTotalText = text(pace.currentTotal),
                    previousAtMarkText = text(pace.previousAtMark)
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Chart view: Pace or Window (#83); persisted in preferences. */
    val chartMode = appPreferenceAccessor.dashboardChartModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardChartMode.PACE)

    fun setChartMode(value: DashboardChartMode) {
        viewModelScope.launch { appPreferenceAccessor.setDashboardChartMode(value) }
    }

    /** Window chart (#83): rolling 7 days / 30 days / 12 months ending today; null in DAY mode. */
    val window = combine(
        period,
        _currentDate,
        appPreferenceAccessor.yearlyDashboardValuesMonthFlow.distinctUntilChanged()
    ) { p, _, month ->
        val today = timeService.getLocalDate()
        val helper = DashboardHelper("${currentPlatform.language}-${currentPlatform.country}", today.atTime(0, 0), month)
        Triple(p, helper.range(p).first.date, WindowChart.range(p, today))
    }
        .distinctUntilChanged()
        .flatMapLatest { (p, periodStart, range) ->
            if (range == null) return@flatMapLatest flowOf(null)
            combine(
                requeryOnSync { database.transactionDao.getDailyExpenses(range.start.atTime(0, 0), range.end.atTime(0, 0)) },
                database.currencyRepo.mainCurrency,
                transactionPreferences.preserveDecimalsFlow
            ) { rows, currency, preserve ->
                val daily = rows.associate { LocalDate.parse(it.day) to it.amount.negate() }
                val w = WindowChart.build(p, range, daily, periodStart)
                WindowUiState(
                    period = p,
                    start = range.start,
                    end = range.end.minus(1, DateTimeUnit.DAY),
                    bars = w.buckets.map { it.amount.floatValue(false) }.toImmutableList(),
                    currentFrom = w.currentFrom,
                    currentStart = periodStart,
                    totalText = w.total.negate().formatWith(platform, currency, preserve)
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Day chart (#84): last 14 days with the average of the 13 previous ones; DAY mode only. */
    val dayChart = combine(period, _currentDate) { p, _ -> if (p == DashboardPeriod.DAY) timeService.getLocalDate() else null }
        .distinctUntilChanged()
        .flatMapLatest { today ->
            if (today == null) return@flatMapLatest flowOf(null)
            val range = DayChart.range(today)
            combine(
                requeryOnSync { database.transactionDao.getDailyExpenses(range.start.atTime(0, 0), range.end.atTime(0, 0)) },
                database.currencyRepo.mainCurrency,
                transactionPreferences.preserveDecimalsFlow
            ) { rows, currency, preserve ->
                val day = DayChart.build(today, rows.associate { LocalDate.parse(it.day) to it.amount.negate() })
                DayChartUiState(
                    start = range.start,
                    bars = day.bars.map { it.floatValue(false) }.toImmutableList(),
                    average = day.average.floatValue(false),
                    todayText = day.today.negate().formatWith(platform, currency, preserve),
                    averageText = day.average.negate().formatWith(platform, currency, preserve)
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setPeriod(value: DashboardPeriod) {
        viewModelScope.launch { appPreferenceAccessor.setDashboardPeriod(value) }
    }

    fun triggerDate() {
        val today = timeService.getLocalDate()
        _today.value = today
        savedStateHandle["Date"] = dateFormat.format(today)
    }

    private suspend fun updateValues(forceUpdate: Boolean) {
        Log.d("DashboardViewModel", "updateValues $forceUpdate")
        val month = appPreferenceAccessor.yearlyDashboardValuesMonthFlow.first()
        dashboardStorage.update { accessor ->
            Log.d(
                "DashboardViewModel",
                "updateValues -> dashboardStorage.update accessor.lastUpdateDate=${
                    Instant.fromEpochMilliseconds(accessor.lastUpdateDate).toSystemLocalDateTime().date
                }"
            )
            val calendar = LocalDateTime.fromEpochMilliseconds(accessor.lastUpdateDate)
            val reviewHelper = DashboardHelper(month)
            if (forceUpdate
                || accessor.lastUpdateDate == 0L
                || calendar < reviewHelper.dayStart
                || calendar > reviewHelper.dayEnd
                || calendar < reviewHelper.weekStart
                || calendar > reviewHelper.weekEnd
                || calendar < reviewHelper.monthStart
                || calendar > reviewHelper.monthEnd
                || calendar < reviewHelper.yearStart
                || calendar > reviewHelper.yearEnd
            ) {
                val incomesQuery = StringBuilder()
                    .append("SELECT total(\"Transaction\".Amount * (")
                    .append(SQLQueryHelper.currencyRateStatement)
                    .append(")) FROM \"Transaction\" JOIN Account ON AccountID=AccountAccountID WHERE (Date>=?) AND (Date<?) AND (ConsiderBalance=1) AND (OtherTransactionTransactionID IS NULL) AND (Amount > 0)")
                val expensesQuery = StringBuilder()
                    .append("SELECT total(\"Transaction\".Amount * (")
                    .append(SQLQueryHelper.currencyRateStatement)
                    .append(")) FROM \"Transaction\" JOIN Account ON AccountID=AccountAccountID WHERE (Date>=?) AND (Date<?) AND (ConsiderBalance=1) AND (OtherTransactionTransactionID IS NULL) AND (Amount < 0)")
                if (forceUpdate
                    || calendar < reviewHelper.dayStart
                    || calendar > reviewHelper.dayEnd
                ) {
                    val dailyIncomeValue = database.transactionDao.sumTransactions(
                        RoomRawQuery(incomesQuery.toString()) {
                            it.bindText(1, DateTypeConverter.toString(reviewHelper.dayStart))
                            it.bindText(2, DateTypeConverter.toString(reviewHelper.dayEnd))
                        }
                    )
                    accessor.updateDailyIncome { dailyIncomeValue }

                    val dailyExpenseValue = database.transactionDao.sumTransactions(
                        RoomRawQuery(expensesQuery.toString()) {
                            it.bindText(1, DateTypeConverter.toString(reviewHelper.dayStart))
                            it.bindText(2, DateTypeConverter.toString(reviewHelper.dayEnd))
                        }
                    )
                    accessor.updateDailyExpense { dailyExpenseValue }
                }
                if (forceUpdate
                    || calendar < reviewHelper.weekStart
                    || calendar > reviewHelper.weekEnd
                ) {
                    val weeklyIncomeValue = database.transactionDao.sumTransactions(
                        RoomRawQuery(incomesQuery.toString()) {
                            it.bindText(1, DateTypeConverter.toString(reviewHelper.weekStart))
                            it.bindText(2, DateTypeConverter.toString(reviewHelper.weekEnd))
                        }
                    )
                    accessor.updateWeeklyIncome { weeklyIncomeValue }

                    val weeklyExpenseValue = database.transactionDao.sumTransactions(
                        RoomRawQuery(expensesQuery.toString()) {
                            it.bindText(1, DateTypeConverter.toString(reviewHelper.weekStart))
                            it.bindText(2, DateTypeConverter.toString(reviewHelper.weekEnd))
                        }
                    )
                    accessor.updateWeeklyExpense { weeklyExpenseValue }
                }
                if (forceUpdate
                    || calendar < reviewHelper.monthStart
                    || calendar > reviewHelper.monthEnd
                ) {
                    val monthlyIncomeValue = database.transactionDao.sumTransactions(
                        RoomRawQuery(incomesQuery.toString()) {
                            it.bindText(1, DateTypeConverter.toString(reviewHelper.monthStart))
                            it.bindText(2, DateTypeConverter.toString(reviewHelper.monthEnd))
                        }
                    )
                    accessor.updateMonthlyIncome { monthlyIncomeValue }

                    val monthlyExpenseValue = database.transactionDao.sumTransactions(
                        RoomRawQuery(expensesQuery.toString()) {
                            it.bindText(1, DateTypeConverter.toString(reviewHelper.monthStart))
                            it.bindText(2, DateTypeConverter.toString(reviewHelper.monthEnd))
                        }
                    )
                    accessor.updateMonthlyExpense { monthlyExpenseValue }
                }
                if (forceUpdate
                    || calendar < reviewHelper.yearStart
                    || calendar > reviewHelper.yearEnd
                ) {
                    val yearlyIncomeValue = database.transactionDao.sumTransactions(
                        RoomRawQuery(incomesQuery.toString()) {
                            it.bindText(1, DateTypeConverter.toString(reviewHelper.yearStart))
                            it.bindText(2, DateTypeConverter.toString(reviewHelper.yearEnd))
                        }
                    )
                    accessor.updateYearlyIncome { yearlyIncomeValue }

                    val yearlyExpenseValue = database.transactionDao.sumTransactions(
                        RoomRawQuery(expensesQuery.toString()) {
                            it.bindText(1, DateTypeConverter.toString(reviewHelper.yearStart))
                            it.bindText(2, DateTypeConverter.toString(reviewHelper.yearEnd))
                        }
                    )
                    accessor.updateYearlyExpense { yearlyExpenseValue }
                }
                //Total amount
                val totalBalanceQuery = "SELECT total(Amount * (" +
                        SQLQueryHelper.getCurrencyRateStatementForCurrency(
                            "CurrencyCurrencyID",
                            "'now'"
                        ) +
                        ")) FROM " +
                        "(SELECT AccountAccountID, total(Amount) AS \"Amount\", Account.CurrencyCurrencyID AS CurrencyCurrencyID FROM \"Transaction\" " +
                        "INNER JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID " +
                        "WHERE Account.ConsiderBalance=1 " +
                        "GROUP BY AccountAccountID)"
                val totalValue =
                    database.transactionDao.sumTransactions(RoomRawQuery(totalBalanceQuery))
                accessor.updateTotal { totalValue }
            }
        }
    }

    fun format(value: BigDecimal): String =
        value.formatWith(platform, mainCurrency, preserveDecimals)

    init {
        // Captured before launch: triggerDate() may run before the IO collector starts
        var lastDate = savedStateHandle.get<String>("Date") ?: dateFormat.format(timeService.getLocalDate())
        viewModelScope.launch(Dispatchers.IO) {
            combine(
                _currentDate,
                appPreferenceAccessor.yearlyDashboardValuesMonthFlow.distinctUntilChanged()
            ) { date, _ -> date }
                .collect { date ->
                    Log.d(
                        "DashboardViewModel",
                        "_currentDate or yearlyDashboardValuesMonthFlow: triggering updates"
                    )
                    // Day changed: force, since lastUpdateDate may already be today (any total-only write bumps it)
                    updateValues(forceUpdate = date != lastDate)
                    lastDate = date
                }
        }
        viewModelScope.launch {
            database.currencyRepo.mainCurrency.collect {
                mainCurrency = it
                _forceTransactionsUpdate.update { x -> x + 1 }
            }
        }
        viewModelScope.launch {
            transactionPreferences.preserveDecimalsFlow.collect { preserveDecimals = it }
        }
        // Default: a stalled Main collector would fill the bus buffer and block events for everyone
        viewModelScope.launch(Dispatchers.Default) {
            GlobalBus.getFlow<SqlTableNotification>()
                .filter { it.tableName == "Account" || it.tableName == "Transaction" }
                .collect { _syncVersion.update { x -> x + 1 } }
        }
    }
}
