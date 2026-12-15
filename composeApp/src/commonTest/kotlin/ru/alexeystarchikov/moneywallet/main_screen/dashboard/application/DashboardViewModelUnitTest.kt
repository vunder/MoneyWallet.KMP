package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import androidx.lifecycle.SavedStateHandle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import dev.mokkery.answering.calls
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardValues
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardChartMode
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import dev.mokkery.verifySuspend
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.services.notifications.models.SqlTableNotification
import kotlin.time.Clock
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryAmount
import ru.alexeystarchikov.moneywallet.dao.pojo.DayAmount
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.PaceChart
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsAccessor
import kotlin.test.AfterTest
import kotlin.uuid.Uuid
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelUnitTest {
    private val testDispatcher = StandardTestDispatcher()

    private lateinit var sut: DashboardViewModel
    private lateinit var savedStateHandle: SavedStateHandle

    private lateinit var databaseMock: IMoneyWalletDatabase
    private lateinit var currencyRepoMock: CurrencyRepository
    private lateinit var accountDaoMock: AccountDao
    private lateinit var appPreferencesMock: ApplicationPreferenceAccessor
    private lateinit var dashboardStorageMock: DashboardTotalsStorage
    private lateinit var platformMock: Platform
    private lateinit var transactionPrefsMock: TransactionPreferenceAccessor
    private lateinit var timeServiceMock: TimeService

    private lateinit var mainCurrencyFlow: MutableStateFlow<Currency>
    private lateinit var accountsFlow: MutableStateFlow<List<Account>>
    private lateinit var yearlyDashboardMonthFlow: MutableStateFlow<Int>
    private lateinit var dashboardDataFlow: MutableStateFlow<DashboardValues?>
    private lateinit var preserveDecimalsFlow: MutableStateFlow<Boolean>
    private lateinit var dashboardPeriodFlow: MutableStateFlow<DashboardPeriod>
    private lateinit var chartModeFlow: MutableStateFlow<DashboardChartMode>
    private lateinit var accountsOrderFlow: MutableStateFlow<List<Uuid>>
    private lateinit var recentTransactionDaoMock: TransactionDao
    private lateinit var categoriesFlow: MutableStateFlow<List<Category>>
    private lateinit var categoryDaoMock: CategoryDao
    private lateinit var recentRowsFlow: MutableStateFlow<List<TransactionDetails>>

    private val testCurrency = Currency(
        name = "USD",
        suffix = "$",
        digits = 2,
        isoCode = "USD",
        prefix = true,
        main = true
    )
    private val testDate = LocalDate(2024, 6, 15)
    private val testShortMonthNames = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private fun dashboardValues(value: BigDecimal = BigDecimal.ONE, isNew: Boolean = false) =
        DashboardValues(
            dailyIncome = value,
            dailyExpense = value,
            weeklyIncome = value,
            weeklyExpense = value,
            monthlyIncome = value,
            monthlyExpense = value,
            yearlyIncome = value,
            yearlyExpense = value,
            total = value,
            isNew = isNew
        )

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        mainCurrencyFlow = MutableStateFlow(Currency.UNKNOWN)
        accountsFlow = MutableStateFlow(emptyList())
        yearlyDashboardMonthFlow = MutableStateFlow(0)
        dashboardDataFlow = MutableStateFlow(null)
        preserveDecimalsFlow = MutableStateFlow(true)
        dashboardPeriodFlow = MutableStateFlow(DashboardPeriod.MONTH)
        chartModeFlow = MutableStateFlow(DashboardChartMode.PACE)
        accountsOrderFlow = MutableStateFlow(emptyList())

        databaseMock = mock()
        currencyRepoMock = mock()
        accountDaoMock = mock()
        appPreferencesMock = mock()
        dashboardStorageMock = mock()
        platformMock = mock()
        transactionPrefsMock = mock()
        timeServiceMock = mock()

        recentTransactionDaoMock = mock()
        recentRowsFlow = MutableStateFlow(emptyList())
        every { recentTransactionDaoMock.getTransactionsDetailsList(any()) } returns recentRowsFlow
        everySuspend { recentTransactionDaoMock.sumTransactions(any()) } returns BigDecimal.ZERO
        every { databaseMock.transactionDao } returns recentTransactionDaoMock
        categoriesFlow = MutableStateFlow(emptyList())
        categoryDaoMock = mock()
        every { categoryDaoMock.all } returns categoriesFlow
        every { databaseMock.categoryDao } returns categoryDaoMock
        every { recentTransactionDaoMock.getCategoryAmounts(any()) } returns MutableStateFlow(emptyList())
        every { recentTransactionDaoMock.getDayAmounts(any()) } returns MutableStateFlow(emptyList())
        every { databaseMock.currencyRepo } returns currencyRepoMock
        every { databaseMock.accountDao } returns accountDaoMock
        every { databaseMock.accountRepo } returns AccountRepository(accountDaoMock)
        every { currencyRepoMock.mainCurrency } returns mainCurrencyFlow
        every { accountDaoMock.all } returns accountsFlow
        every { appPreferencesMock.yearlyDashboardValuesMonthFlow } returns yearlyDashboardMonthFlow
        every { dashboardStorageMock.data } returns dashboardDataFlow
        every { appPreferencesMock.dashboardPeriodFlow } returns dashboardPeriodFlow
        every { appPreferencesMock.dashboardChartModeFlow } returns chartModeFlow
        everySuspend { appPreferencesMock.setDashboardChartMode(any()) } returns Unit
        every { appPreferencesMock.accountsOrderFlow } returns accountsOrderFlow
        every { currencyRepoMock.observeAll } returns MutableStateFlow(listOf(testCurrency))
        every { platformMock.formatNumber(any<Double>(), any<Int?>()) } returns "1"
        everySuspend { appPreferencesMock.setDashboardPeriod(any()) } returns Unit
        everySuspend { dashboardStorageMock.update(any()) } returns Unit
        every { transactionPrefsMock.preserveDecimalsFlow } returns preserveDecimalsFlow
        every { timeServiceMock.getLocalDate() } returns testDate
        every { platformMock.getShortMonthNames() } returns testShortMonthNames

        savedStateHandle = SavedStateHandle()
        sut = createViewModel()
    }

    private fun createViewModel() = DashboardViewModel(
        database = databaseMock,
        savedStateHandle = savedStateHandle,
        appPreferenceAccessor = appPreferencesMock,
        dashboardStorage = dashboardStorageMock,
        platform = platformMock,
        transactionPreferences = transactionPrefsMock,
        timeService = timeServiceMock
    )

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // Subscribe to totalValues, unlock the currency filter, then emit dashboard data.
    private fun TestScope.activateFlow(data: DashboardValues = dashboardValues()) {
        backgroundScope.launch { sut.totalValues.collect {} }
        advanceUntilIdle()
        mainCurrencyFlow.value = testCurrency
        advanceUntilIdle()
        dashboardDataFlow.value = data
        advanceUntilIdle()
    }

    // --- accounts widget ---

    @Test
    fun `accounts lists open accounts in user order and mutes excluded ones`() = runTest {
        val cash = Account(id = Uuid.random(), name = "Cash", currencyId = testCurrency.id, balance = BigDecimal.ONE)
        val closed = Account(id = Uuid.random(), name = "Old", isOpen = false, balance = BigDecimal.ONE)
        val savings = Account(
            id = Uuid.random(), name = "Savings", currencyId = testCurrency.id,
            balance = BigDecimal.TEN, isConsiderBalance = false
        )
        accountsFlow.value = listOf(cash, closed, savings)
        accountsOrderFlow.value = listOf(savings.id, cash.id)

        backgroundScope.launch { sut.accounts.collect {} }
        advanceUntilIdle()

        val rows = sut.accounts.value.items
        assertEquals(2, sut.accounts.value.openCount)
        assertEquals(listOf("Savings", "Cash"), rows.map { it.name })
        assertEquals(listOf(true, false), rows.map { it.muted })
        assertEquals(BigDecimal.TEN, rows.first().balance.value)
    }

    // --- sync ---

    // Sync writes through its own connection, so Room flows do not re-emit: only a new collection sees the rows.
    @Test
    fun `all database widgets are re-queried after sync`() = runTest {
        var accounts = emptyList<Account>()
        var recent = emptyList<TransactionDetails>()
        var categories = emptyList<CategoryAmount>()
        var days = emptyList<DayAmount>()
        every { accountDaoMock.all } returns flow { emit(accounts) }
        every { recentTransactionDaoMock.getTransactionsDetailsList(any()) } returns flow { emit(recent) }
        every { recentTransactionDaoMock.getCategoryAmounts(any()) } returns flow { emit(categories) }
        every { recentTransactionDaoMock.getDayAmounts(any()) } returns flow { emit(days) }
        sut = createViewModel()
        var noAccounts: Boolean? = null
        backgroundScope.launch { sut.noAccountsFlow.collect { noAccounts = it } }
        backgroundScope.launch { sut.accounts.collect {} }
        backgroundScope.launch { sut.recentOperations.collect {} }
        backgroundScope.launch { sut.categoriesPie.collect {} }
        backgroundScope.launch { sut.pace.collect {} }
        backgroundScope.launch { sut.window.collect {} }
        advanceUntilIdle()
        assertEquals(true, noAccounts)
        assertEquals(0, sut.recentOperations.value.size)

        accounts = listOf(Account(id = Uuid.random(), name = "Cash", currencyId = testCurrency.id, balance = BigDecimal.ONE))
        recent = listOf(
            TransactionDetails(
                transaction = Transaction(id = Uuid.random(), amount = BigDecimal.fromInt(-50)),
                accountName = "Cash", categoryName = "Food", currencyId = testCurrency.id, currency = testCurrency
            )
        )
        categories = listOf(CategoryAmount(null, BigDecimal.fromInt(-50)))
        days = listOf(DayAmount("2024-06-02", BigDecimal.fromInt(-50)))
        GlobalBus.post(SqlTableNotification("Transaction"))

        // The bus is collected on a real dispatcher: await each state, a widget that is not re-queried times out
        assertEquals(listOf("Food"), sut.recentOperations.first { it.isNotEmpty() }.map { it.title })
        assertEquals(listOf("Cash"), sut.accounts.first { it.items.isNotEmpty() }.items.map { it.name })
        assertEquals(1, sut.categoriesPie.first { it.slices.isNotEmpty() }.slices.size)
        assertEquals(50f, sut.pace.first { it!!.current.last() != 0f }!!.current.last())
        assertEquals(50f, sut.window.first { it!!.bars.sum() != 0f }!!.bars.sum())
        advanceUntilIdle()
        assertEquals(false, noAccounts)
    }

    @Test
    fun `day chart is re-queried after sync`() = runTest {
        var days = emptyList<DayAmount>()
        every { recentTransactionDaoMock.getDayAmounts(any()) } returns flow { emit(days) }
        dashboardPeriodFlow.value = DashboardPeriod.DAY
        sut = createViewModel()
        backgroundScope.launch { sut.dayChart.collect {} }
        advanceUntilIdle()
        assertEquals(0f, sut.dayChart.value!!.bars.last())

        days = listOf(DayAmount("2024-06-15", BigDecimal.fromInt(-50)))
        GlobalBus.post(SqlTableNotification("Transaction"))

        assertEquals(50f, sut.dayChart.first { it!!.bars.last() != 0f }!!.bars.last())
    }

    // --- recent operations widget ---

    @Test
    fun `recentOperations shows transfer as one row with received amount when currencies differ`() = runTest {
        val eur = Currency(id = Uuid.random(), isoCode = "EUR")
        val a = Uuid.random(); val b = Uuid.random()
        val sent = TransactionDetails(
            transaction = Transaction(id = a, amount = BigDecimal.fromInt(-2500), otherTransactionId = b),
            accountName = "Cash", otherAccountName = "Euro", currencyId = testCurrency.id, currency = testCurrency
        )
        val received = TransactionDetails(
            transaction = Transaction(id = b, amount = BigDecimal.fromInt(100), otherTransactionId = a),
            accountName = "Euro", otherAccountName = "Cash", currencyId = eur.id, currency = eur
        )
        val food = TransactionDetails(
            transaction = Transaction(id = Uuid.random(), amount = BigDecimal.fromInt(-50)),
            accountName = "Cash", categoryName = "Food", currencyId = testCurrency.id, currency = testCurrency
        )
        recentRowsFlow.value = listOf(received, sent, food)

        backgroundScope.launch { sut.recentOperations.collect {} }
        advanceUntilIdle()

        val rows = sut.recentOperations.value
        assertEquals(listOf("Cash → Euro", "Food"), rows.map { it.title })
        assertEquals(BigDecimal.fromInt(-2500), rows[0].amount.value)
        assertEquals(true, rows[0].received?.startsWith("1"))
        assertEquals(null, rows[1].received)
        assertEquals("Cash", rows[1].subtitle)
    }

    @Test
    fun `recentOperations orders a lone receiving half as from other account`() = runTest {
        val lone = TransactionDetails(
            transaction = Transaction(id = Uuid.random(), amount = BigDecimal.fromInt(100), otherTransactionId = Uuid.random()),
            accountName = "Savings", otherAccountName = "Cash", currencyId = testCurrency.id, currency = testCurrency
        )
        recentRowsFlow.value = listOf(lone)
        backgroundScope.launch { sut.recentOperations.collect {} }
        advanceUntilIdle()
        assertEquals("Cash → Savings", sut.recentOperations.value.single().title)
    }

    // --- categories pie widget ---

    @Test
    fun `categoriesPie rolls up to root with shares for the selected period`() = runTest {
        val food = Category(id = Uuid.random(), name = "Food")
        val cafe = Category(id = Uuid.random(), name = "Cafe", parentId = food.id)
        categoriesFlow.value = listOf(food, cafe)
        every { recentTransactionDaoMock.getCategoryAmounts(any()) } returns MutableStateFlow(
            listOf(CategoryAmount(food.id, BigDecimal.fromInt(-30)), CategoryAmount(cafe.id, BigDecimal.fromInt(-45)), CategoryAmount(null, BigDecimal.fromInt(-25)))
        )

        backgroundScope.launch { sut.categoriesPie.collect {} }
        advanceUntilIdle()

        val slices = sut.categoriesPie.value.slices
        assertEquals(listOf("Food", null), slices.map { it.name })
        assertEquals(listOf(0.75f, 0.25f), slices.map { it.share })
    }

    // --- pace chart ---

    @Test
    fun `pace compares month to date with previous month`() = runTest {
        // testDate = 2024-06-15
        every { recentTransactionDaoMock.getDayAmounts(any()) } returns MutableStateFlow(
            listOf(
                DayAmount("2024-05-10", BigDecimal.fromInt(-30)),
                DayAmount("2024-05-20", BigDecimal.fromInt(-100)),
                DayAmount("2024-06-02", BigDecimal.fromInt(-12))
            )
        )
        backgroundScope.launch { sut.pace.collect {} }
        advanceUntilIdle()

        val pace = sut.pace.value!!
        assertEquals(PaceChart.Mark.DayOfMonth(15), pace.mark)
        assertEquals(15, pace.current.size)
        assertEquals(31, pace.previous.size)
        assertEquals(12f, pace.current.last())
        assertEquals(30f, pace.previous[14])
        assertEquals(LocalDate(2024, 6, 1), pace.currentStart)
    }

    @Test
    fun `pace is hidden in day mode`() = runTest {
        dashboardPeriodFlow.value = DashboardPeriod.DAY
        backgroundScope.launch { sut.pace.collect {} }
        advanceUntilIdle()
        assertEquals(null, sut.pace.value)
    }

    @Test
    fun `window is hidden in day mode`() = runTest {
        dashboardPeriodFlow.value = DashboardPeriod.DAY
        backgroundScope.launch { sut.window.collect {} }
        advanceUntilIdle()
        assertEquals(null, sut.window.value)
    }

    @Test
    fun `month window has 30 daily bars and marks the current month`() = runTest {
        backgroundScope.launch { sut.window.collect {} }
        advanceUntilIdle()
        val w = sut.window.value!!
        assertEquals(30, w.bars.size)
        assertEquals(LocalDate(2024, 5, 17), w.start)
        assertEquals(testDate, w.end)
        assertEquals(15, w.currentFrom)
    }

    @Test
    fun `chart mode follows the preference and setChartMode persists it`() = runTest {
        backgroundScope.launch { sut.chartMode.collect {} }
        advanceUntilIdle()
        assertEquals(DashboardChartMode.PACE, sut.chartMode.value)
        chartModeFlow.value = DashboardChartMode.WINDOW
        advanceUntilIdle()
        assertEquals(DashboardChartMode.WINDOW, sut.chartMode.value)
        sut.setChartMode(DashboardChartMode.PACE)
        advanceUntilIdle()
        verifySuspend { appPreferencesMock.setDashboardChartMode(DashboardChartMode.PACE) }
    }

    @Test
    fun `day chart is shown only in day mode`() = runTest {
        backgroundScope.launch { sut.dayChart.collect {} }
        advanceUntilIdle()
        assertEquals(null, sut.dayChart.value)
        dashboardPeriodFlow.value = DashboardPeriod.DAY
        advanceUntilIdle()
        val d = sut.dayChart.value!!
        assertEquals(14, d.bars.size)
        assertEquals(LocalDate(2024, 6, 2), d.start)
    }

    // --- period ---

    @Test
    fun `period follows the persisted preference`() = runTest {
        backgroundScope.launch { sut.period.collect {} }
        advanceUntilIdle()
        assertEquals(DashboardPeriod.MONTH, sut.period.value)
        dashboardPeriodFlow.value = DashboardPeriod.WEEK
        advanceUntilIdle()
        assertEquals(DashboardPeriod.WEEK, sut.period.value)
    }

    @Test
    fun `setPeriod persists the choice in preferences`() = runTest {
        sut.setPeriod(DashboardPeriod.YEAR)
        advanceUntilIdle()
        verifySuspend { appPreferencesMock.setDashboardPeriod(DashboardPeriod.YEAR) }
    }

    // --- noAccountsFlow ---

    @Test
    fun `noAccountsFlow emits true when account list is empty`() = runTest {
        assertEquals(true, sut.noAccountsFlow.first())
    }

    @Test
    fun `noAccountsFlow emits false when accounts exist`() = runTest {
        accountsFlow.value = listOf(Account())
        assertEquals(false, sut.noAccountsFlow.first())
    }

    // --- triggerDate ---

    @Test
    fun `triggerDate stores today formatted date in saved state`() {
        sut.triggerDate()
        assertEquals("15.06.2024", savedStateHandle["Date"])
    }

    @Test
    fun `triggerDate forces recalculation of total values`() = runTest {
        val nextDay = LocalDate(2024, 6, 16)
        every { timeServiceMock.getLocalDate() } returns nextDay

        val updated = CompletableDeferred<Unit>()
        everySuspend { dashboardStorageMock.update(any()) } calls { updated.complete(Unit) }

        sut.triggerDate()
        advanceUntilIdle()

        // update runs on Dispatchers.IO (real thread), so wait in real time rather than virtual time
        withContext(Dispatchers.Default) { withTimeout(5.seconds) { updated.await() } }
    }

    @Test
    fun `day change recalculates totals even when storage was already touched today`() = runTest {
        // Another writer (e.g. TransactionsWatcherService updating only the total) bumped lastUpdateDate to now
        val accessorMock = mock<DashboardTotalsAccessor>()
        every { accessorMock.lastUpdateDate } returns Clock.System.now().toEpochMilliseconds()
        val recalculated = CompletableDeferred<Unit>()
        every { accessorMock.updateDailyIncome(any()) } calls { recalculated.complete(Unit) }
        every { accessorMock.updateDailyExpense(any()) } returns Unit
        every { accessorMock.updateWeeklyIncome(any()) } returns Unit
        every { accessorMock.updateWeeklyExpense(any()) } returns Unit
        every { accessorMock.updateMonthlyIncome(any()) } returns Unit
        every { accessorMock.updateMonthlyExpense(any()) } returns Unit
        every { accessorMock.updateYearlyIncome(any()) } returns Unit
        every { accessorMock.updateYearlyExpense(any()) } returns Unit
        every { accessorMock.updateTotal(any()) } returns Unit
        val transactionDaoMock = mock<TransactionDao>()
        everySuspend { transactionDaoMock.sumTransactions(any()) } returns BigDecimal.ZERO
        every { databaseMock.transactionDao } returns transactionDaoMock

        everySuspend { dashboardStorageMock.update(any()) } calls { (updater: suspend (DashboardTotalsAccessor) -> Unit) ->
            updater(accessorMock)
        }
        every { timeServiceMock.getLocalDate() } returns LocalDate(2024, 6, 16)

        sut.triggerDate()
        advanceUntilIdle()
        withContext(Dispatchers.Default) { withTimeout(5.seconds) { recalculated.await() } }
    }

    // --- title formatting ---

    @Test
    fun `totalValues dailyTitle is formatted as day and short month name`() = runTest {
        activateFlow()
        assertEquals("15 Jun", sut.totalValues.value.dailyTitle)
    }

    @Test
    fun `totalValues monthTitle is formatted as short month name and year`() = runTest {
        activateFlow()
        assertEquals("Jun 2024", sut.totalValues.value.monthTitle)
    }

    @Test
    fun `totalValues yearlyTitle is formatted as year only`() = runTest {
        activateFlow()
        assertEquals("2024", sut.totalValues.value.yearlyTitle)
    }

    @Test
    fun `totalValues weekNumber is positive`() = runTest {
        activateFlow()
        assertTrue(sut.totalValues.value.weekNumber > 0)
    }

    @Test
    fun `totalValues titles follow day change`() = runTest {
        activateFlow()
        every { timeServiceMock.getLocalDate() } returns LocalDate(2024, 7, 1)
        sut.triggerDate()
        advanceUntilIdle()
        dashboardDataFlow.value = dashboardValues(BigDecimal.TWO)
        advanceUntilIdle()
        assertEquals("01 Jul", sut.totalValues.value.dailyTitle)
        assertEquals("Jul 2024", sut.totalValues.value.monthTitle)
    }

    // --- animation init flag ---

    @Test
    fun `totalValues first data emission has init=true on all history fields`() = runTest {
        activateFlow()
        val state = sut.totalValues.value
        assertTrue(state.dailyIncome.init)
        assertTrue(state.dailyExpense.init)
        assertTrue(state.weeklyIncome.init)
        assertTrue(state.weeklyExpense.init)
        assertTrue(state.monthlyIncome.init)
        assertTrue(state.monthlyExpense.init)
        assertTrue(state.yearlyIncome.init)
        assertTrue(state.yearlyExpense.init)
        assertTrue(state.total.init)
    }

    @Test
    fun `totalValues second data emission has init=false when isNew is false`() = runTest {
        activateFlow()
        dashboardDataFlow.value = dashboardValues(BigDecimal.TEN)
        advanceUntilIdle()

        assertFalse(sut.totalValues.value.dailyIncome.init)
        assertFalse(sut.totalValues.value.total.init)
    }

    @Test
    fun `totalValues emission with isNew=true produces init=true`() = runTest {
        activateFlow()
        dashboardDataFlow.value = dashboardValues(BigDecimal.TEN, isNew = true)
        advanceUntilIdle()

        assertTrue(sut.totalValues.value.dailyIncome.init)
        assertTrue(sut.totalValues.value.total.init)
    }

    // --- history value propagation ---

    @Test
    fun `totalValues current value reflects the latest DashboardValues`() = runTest {
        val value = BigDecimal.fromDouble(42.0)
        activateFlow(dashboardValues(value))

        assertEquals(value, sut.totalValues.value.dailyIncome.current)
        assertEquals(value, sut.totalValues.value.total.current)
    }

    @Test
    fun `totalValues previous value is zero on first data emission`() = runTest {
        activateFlow()
        assertEquals(BigDecimal.ZERO, sut.totalValues.value.dailyIncome.previous)
    }

    @Test
    fun `totalValues previous value becomes the prior current on second emission`() = runTest {
        activateFlow(dashboardValues(BigDecimal.ONE))
        dashboardDataFlow.value = dashboardValues(BigDecimal.TEN)
        advanceUntilIdle()

        assertEquals(BigDecimal.ONE, sut.totalValues.value.dailyIncome.previous)
        assertEquals(BigDecimal.TEN, sut.totalValues.value.dailyIncome.current)
    }

    @Test
    fun `totalValues restarts animation after currency change`() = runTest {
        activateFlow()
        // Consume isFirstEmission with a second emission
        dashboardDataFlow.value = dashboardValues(BigDecimal.TEN)
        advanceUntilIdle()
        assertFalse(sut.totalValues.value.dailyIncome.init)

        // Reset to null so the restarted inner flow starts fresh (no immediate replay)
        dashboardDataFlow.value = null
        // A new currency triggers flatMapLatest restart, resetting isFirstEmission
        mainCurrencyFlow.value = testCurrency.copy(digits = 0)
        advanceUntilIdle()
        dashboardDataFlow.value = dashboardValues(BigDecimal.fromDouble(99.0))
        advanceUntilIdle()

        assertTrue(sut.totalValues.value.dailyIncome.init)
    }

    @Test
    fun `totalValues keeps pending income animation when a following emission changes only expense`() = runTest {
        activateFlow(dashboardValues(BigDecimal.ONE))
        dashboardDataFlow.value = dashboardValues(BigDecimal.ONE).copy(dailyIncome = BigDecimal.TEN)
        advanceUntilIdle()
        dashboardDataFlow.value = dashboardValues(BigDecimal.ONE)
            .copy(dailyIncome = BigDecimal.TEN, dailyExpense = BigDecimal.TWO)
        advanceUntilIdle()

        val state = sut.totalValues.value
        assertEquals(BigDecimal.ONE, state.dailyIncome.previous)
        assertEquals(BigDecimal.TEN, state.dailyIncome.current)
        assertEquals(BigDecimal.ONE, state.dailyExpense.previous)
        assertEquals(BigDecimal.TWO, state.dailyExpense.current)
    }
}
