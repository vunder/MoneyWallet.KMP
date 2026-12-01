package ru.alexeystarchikov.moneywallet.projection.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.projection.domain.Period
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class ProjectionViewModelUnitTest {
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var memoProcessorMock: MemoProcessor
    private lateinit var platformMock: Platform
    private lateinit var timeServiceMock: TimeService
    private lateinit var scheduleDaoMock: ScheduledTransactionDao

    private lateinit var sut: ProjectionViewModel

    @BeforeTest
    fun setup() {
        scheduleDaoMock = mock {
            every { getProjectionFlow() } returns flowOf(emptyList())
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { scheduledTransactionDao } returns scheduleDaoMock
        }
        preferenceAccessorMock = mock()
        memoProcessorMock = mock()
        platformMock = mock()
        timeServiceMock = mock()

        sut = ProjectionViewModel(
            databaseMock,
            preferenceAccessorMock,
            memoProcessorMock,
            platformMock,
            timeServiceMock
        )
    }

    @Test
    fun `period should be Months when setting factor more than 11`() = runTest {
        for (i in 0..11) {
            sut.setFactor(i.toFloat())
            val result = sut.period.first()
            assertIs<Period.Months>(result, "should be months for $i")
            assertEquals(i + 1, result.count)
        }
    }

    @Test
    fun `period should be Years when setting factor is more than 11`() = runTest {
        for (i in 12..20) {
            sut.setFactor(i.toFloat())
            val result = sut.period.first()
            assertIs<Period.Years>(result, "should be years for $i")
            assertEquals(i - 10, result.count)
        }
    }

    private val accountId = Uuid.random()
    private val currency = Currency(
        id = Uuid.random(),
        name = "Dollar",
        isoCode = "USD",
        suffix = "$",
        isPrefix = true,
        digits = 2,
        isMain = true
    )

    private fun schedule(nextPayDate: LocalDateTime) = ScheduleDetails(
        transaction = ScheduledTransaction(
            id = Uuid.random(),
            accountId = accountId,
            amount = BigDecimal.fromInt(100),
            type = ScheduleType.Once,
            date = nextPayDate,
            nextPayDate = nextPayDate
        ),
        accountName = "Cash",
        currencyID = currency.id,
        currency = currency,
        tags = emptyList()
    )

    private fun createViewModel(
        schedules: List<ScheduleDetails>,
        budgets: List<Budget>,
        today: LocalDate = LocalDate(2026, 4, 1)
    ): ProjectionViewModel {
        val projectionDao = mock<ScheduledTransactionDao>(MockMode.autofill) {
            every { getProjectionFlow() } returns flowOf(schedules)
        }
        val budgetDaoMock = mock<BudgetDao>(MockMode.autofill) {
            every { allObservable } returns flowOf(budgets)
        }
        val currencyDaoMock = mock<CurrencyDao>(MockMode.autofill) {
            everySuspend { getForAccount(accountId) } returns currency
        }
        val currencyRateDaoMock = mock<CurrencyRateDao>(MockMode.autofill) {
            everySuspend { getRateForCurrency(any()) } returns 1.0
        }
        val transactionDaoMock = mock<TransactionDao>(MockMode.autofill) {
            everySuspend { sumTransactions(any()) } returns BigDecimal.ZERO
        }
        val currencyRepoMock = mock<CurrencyRepository>(MockMode.autofill) {
            every { mainCurrency } returns MutableSharedFlow<Currency>(replay = 1).apply {
                tryEmit(currency)
            }
        }
        val database = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { scheduledTransactionDao } returns projectionDao
            every { budgetDao } returns budgetDaoMock
            every { currencyDao } returns currencyDaoMock
            every { currencyRateDao } returns currencyRateDaoMock
            every { transactionDao } returns transactionDaoMock
            every { currencyRepo } returns currencyRepoMock
        }

        val preferences = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
            every { dateFormatFlow } returns flowOf("dd.MM.yyyy")
            every { preserveDecimalsFlow } returns flowOf(false)
        }
        val memoProcessor = mock<MemoProcessor>(MockMode.autofill) {
            everySuspend { processTemplates(any(), any()) } returns null
        }
        val platform = mock<Platform> {
            every { getMonthNames() } returns listOf(
                "January", "February", "March", "April", "May", "June", "July",
                "August", "September", "October", "November", "December"
            )
            every { formatNumber(any<Double>(), any()) } calls { it.arg<Double>(0).toInt().toString() }
        }
        val timeService = mock<TimeService>(MockMode.autofill) {
            every { getLocalDate() } returns today
        }

        return ProjectionViewModel(
            database = database,
            transactionPreferenceAccessor = preferences,
            memoProcessor = memoProcessor,
            platform = platform,
            timeService = timeService
        )
    }

    @Test
    fun `uiState items should use all-transactions ui model`() = runTest {
        val result = createViewModel(
            listOf(schedule(LocalDateTime(2026, 4, 15, 0, 0))),
            emptyList()
        ).uiState.first()
        val item = result.second.first().second.first()

        assertIs<TransactionUiModel.DataUiModel>(item)
        assertEquals(Amount.IncomeAmount("$100", BigDecimal.fromInt(100)), item.amount)
        assertEquals("Cash", item.accountName)
        assertEquals("15.04.2026", item.date.dateText)
        assertEquals(AccountBalance(BigDecimal.fromInt(100), "$100"), item.balance)
    }

    @Test
    fun `uiState should include per-budget contributions and add budgets to group amount`() =
        runTest {
            val budgets = listOf(
                Budget(name = "Food", type = BudgetType.Monthly, limit = BigDecimal.fromInt(50)),
                Budget(name = "Travel", type = BudgetType.Yearly, limit = BigDecimal.fromInt(120)),
                Budget(name = "Snacks", type = BudgetType.Weekly, limit = BigDecimal.fromInt(10))
            )

            val result = createViewModel(
                listOf(schedule(LocalDateTime(2026, 4, 15, 0, 0))),
                budgets
            ).uiState.first()
            val projectionGroup = result.second.first().first

            assertEquals("$210", projectionGroup.amount)
            assertEquals("$110", projectionGroup.budgetAmount)
            assertEquals(3, projectionGroup.budgetContributions.size)

            val monthly = projectionGroup.budgetContributions.first { it.name == "Food" }
            assertEquals(BudgetType.Monthly, monthly.type)
            assertEquals("$50", monthly.amount)
            assertEquals(null, monthly.limitAmount)

            val yearly = projectionGroup.budgetContributions.first { it.name == "Travel" }
            assertEquals(BudgetType.Yearly, yearly.type)
            assertEquals("$10", yearly.amount)
            assertEquals("$120", yearly.limitAmount)

            val weekly = projectionGroup.budgetContributions.first { it.name == "Snacks" }
            assertEquals(BudgetType.Weekly, weekly.type)
            assertEquals("$50", weekly.amount)
            assertEquals("$10", weekly.limitAmount)
        }

    @Test
    fun `uiState should include budget-only groups for months without scheduled transactions`() =
        runTest {
            val budgets = listOf(
                Budget(name = "Food", type = BudgetType.Monthly, limit = BigDecimal.fromInt(50))
            )

            val result = createViewModel(emptyList(), budgets).uiState.first()

            assertEquals(
                listOf(
                    "April 2026",
                    "May 2026",
                    "June 2026",
                    "July 2026",
                    "August 2026",
                    "September 2026"
                ),
                result.second.map { it.first.monthTitle }
            )
            result.second.forEach { (group, transactions) ->
                assertEquals("$50", group.budgetAmount)
                assertEquals("$50", group.amount)
                assertEquals(emptyList(), transactions)
            }
        }

    @Test
    fun `uiState should merge scheduled months with budget-only months in date order`() =
        runTest {
            val budgets = listOf(
                Budget(name = "Food", type = BudgetType.Monthly, limit = BigDecimal.fromInt(50))
            )

            val result = createViewModel(
                listOf(schedule(LocalDateTime(2026, 6, 10, 0, 0))),
                budgets
            ).uiState.first()

            assertEquals(6, result.second.size)
            assertEquals(listOf(0, 0, 1, 0, 0, 0), result.second.map { it.second.size })
            assertEquals("June 2026", result.second[2].first.monthTitle)
            assertEquals("$150", result.second[2].first.amount)
        }

    @Test
    fun `uiState should skip months with zero budget amount and no scheduled transactions`() =
        runTest {
            val budgets = listOf(
                Budget(name = "Empty", type = BudgetType.Monthly, limit = BigDecimal.ZERO)
            )

            val result = createViewModel(emptyList(), budgets).uiState.first()

            assertEquals(emptyList(), result.second)
        }

    @Test
    fun `uiState should be empty without budgets and scheduled transactions`() = runTest {
        val result = createViewModel(emptyList(), emptyList()).uiState.first()

        assertEquals(emptyList(), result.second)
    }
}
