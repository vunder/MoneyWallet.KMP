package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetsViewModelUnitTest {
    private lateinit var budgetDaoMock: BudgetDao
    private lateinit var applicationPreferenceAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPreferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var databaseMock: IMoneyWalletDatabase
    private lateinit var sut: BudgetsViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        budgetDaoMock = mock {
            everySuspend { remove(any()) } returns Unit
        }
        applicationPreferenceAccessorMock = mock {
            everySuspend { setBudgetsOrder(any()) } returns Unit
            every { budgetsOrderFlow } returns flowOf(emptyList())
        }
        transactionPreferenceAccessorMock = mock {
            every { preserveDecimalsFlow } returns flowOf(false)
        }
        val currencyDaoMock = mock<CurrencyDao> {
            every { observeAll() } returns flowOf(listOf(Currency.UNKNOWN))
        }
        databaseMock = mock {
            every { budgetDao } returns budgetDaoMock
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
        }

        sut = BudgetsViewModel(
            databaseMock,
            applicationPreferenceAccessorMock,
            mock(),
            transactionPreferenceAccessorMock
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `delete should call remove on budget dao`() = runTest {
        val budgetId = Uuid.new()
        var callbackInvoked = false
        every { budgetDaoMock.getLive(budgetId) } returns flowOf(Budget(id = budgetId))
        everySuspend { budgetDaoMock.addBudgetHistory(any()) } returns Unit
        everySuspend { budgetDaoMock.getAccounts(budgetId) } returns emptyList()
        everySuspend { budgetDaoMock.getCategories(budgetId) } returns emptyList()
        everySuspend { budgetDaoMock.getProjects(budgetId) } returns emptyList()
        everySuspend { budgetDaoMock.hasNullProject(budgetId) } returns false
        everySuspend { budgetDaoMock.getReceivers(budgetId) } returns emptyList()
        everySuspend { budgetDaoMock.hasNullReceiver(budgetId) } returns false
        everySuspend { budgetDaoMock.getTagIds(budgetId) } returns emptyList()

        sut.delete(budgetId) { callbackInvoked = true }.join()

        verifySuspend {
            budgetDaoMock.getLive(budgetId)
            budgetDaoMock.remove(any())
            budgetDaoMock.addBudgetHistory(any())
        }
        assertTrue(callbackInvoked)
    }

    @Test
    fun `delete should not call remove on budget dao when no requested budget found`() = runTest {
        val budgetId = Uuid.new()
        var callbackInvoked = false
        every { budgetDaoMock.getLive(budgetId) } returns flowOf(null)

        sut.delete(budgetId) { callbackInvoked = true }.join()

        verifySuspend { budgetDaoMock.getLive(budgetId) }
        verifySuspend(VerifyMode.not) {
            budgetDaoMock.remove(any())
        }
        assertTrue(callbackInvoked)
    }

    @Test
    fun `applyOrder should call setBudgetsOrder on preference accessor`() = runTest {
        val order = listOf(Uuid.new(), Uuid.new())

        sut.applyOrder(order).join()

        verifySuspend { applicationPreferenceAccessorMock.setBudgetsOrder(order) }
    }

    @Test
    fun `completed one-time budgets should be listed separately and upcoming marked`() = runTest {
        val now = currentLocalDateTime()
        val monthly = Budget(id = Uuid.new(), name = "Food", balance = BigDecimal.ZERO, lastUpdate = now)
        val upcoming = Budget(
            id = Uuid.new(),
            name = "Trip",
            type = BudgetType.OneTime,
            balance = BigDecimal.ZERO,
            lastUpdate = now,
            periodStart = LocalDateTime(2099, 5, 1, 0, 0),
            periodEnd = LocalDateTime(2099, 5, 11, 0, 0)
        )
        val olderCompleted = upcoming.copy(
            id = Uuid.new(),
            name = "Old trip",
            periodStart = LocalDateTime(2019, 5, 1, 0, 0),
            periodEnd = LocalDateTime(2019, 5, 11, 0, 0)
        )
        val completed = upcoming.copy(
            id = Uuid.new(),
            name = "Past trip",
            periodStart = LocalDateTime(2020, 5, 1, 0, 0),
            periodEnd = LocalDateTime(2020, 5, 11, 0, 0)
        )
        every { budgetDaoMock.allObservable } returns flowOf(listOf(monthly, olderCompleted, upcoming, completed))
        val viewModel = BudgetsViewModel(
            databaseMock,
            applicationPreferenceAccessorMock,
            mock(MockMode.autofill),
            transactionPreferenceAccessorMock
        )

        val active = viewModel.budgets.filter { it.isNotEmpty() }.first()
        val completedList = viewModel.completedBudgets.filter { it.isNotEmpty() }.first()

        assertEquals(listOf(monthly.id, upcoming.id), active.map { it.id })
        assertEquals(listOf(false, true), active.map { it.isUpcoming })
        assertEquals(listOf(completed.id, olderCompleted.id), completedList.map { it.id })
    }

    @Test
    fun `budgets are ordered by group and by the manual order inside it`() = runTest {
        val now = currentLocalDateTime()
        fun budget(name: String, type: BudgetType) =
            Budget(id = Uuid.new(), name = name, type = type, balance = BigDecimal.ZERO, lastUpdate = now)

        val yearly = budget("Transport", BudgetType.Yearly)
        val grocery = budget("Grocery", BudgetType.Monthly)
        val cafe = budget("Cafe", BudgetType.Monthly)
        val weekly = budget("Lunch", BudgetType.Weekly)
        every { budgetDaoMock.allObservable } returns flowOf(listOf(grocery, weekly, yearly, cafe))
        every { applicationPreferenceAccessorMock.budgetsOrderFlow } returns
                flowOf(listOf(yearly.id, cafe.id, grocery.id, weekly.id))
        val viewModel = BudgetsViewModel(
            databaseMock,
            applicationPreferenceAccessorMock,
            mock(MockMode.autofill),
            transactionPreferenceAccessorMock
        )

        val budgets = viewModel.budgets.filter { it.isNotEmpty() }.first()

        assertEquals(listOf("Lunch", "Cafe", "Grocery", "Transport"), budgets.map { it.name })
    }

    @Test
    fun `amounts are formatted in the main currency`() = runTest {
        val currency = Currency(id = Uuid.new(), name = "US Dollar", isoCode = "USD", isMain = true)
        val currencyDaoMock = mock<CurrencyDao> { every { observeAll() } returns flowOf(listOf(currency)) }
        every { databaseMock.currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
        val platform = mock<Platform>(MockMode.autofill)
        val value = BigDecimal.fromInt(1234)
        val viewModel = BudgetsViewModel(
            databaseMock,
            applicationPreferenceAccessorMock,
            platform,
            transactionPreferenceAccessorMock
        )

        // The default formatter may be conflated away, so wait for a new one instead of counting emissions
        val initial = viewModel.amountFormat.value
        val format = viewModel.amountFormat.first { it !== initial }

        assertEquals(value.formatWith(platform, currency, false), format(value))
    }

    @Test
    fun `budgets are read once for all states of the screen`() = runTest {
        var reads = 0
        every { budgetDaoMock.allObservable } calls { reads++; flowOf(emptyList()) }

        sut.hasNoBudgets.filter { it }.first()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { sut.budgets.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { sut.completedBudgets.collect {} }

        assertEquals(1, reads)
    }

    @Test
    fun `refresh re-reads budgets so a new period is recalculated`() = runTest {
        var reads = 0
        every { budgetDaoMock.allObservable } calls { reads++; flowOf(emptyList()) }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { sut.budgets.collect {} }
        val before = reads

        sut.refresh()

        assertTrue(reads > before)
    }
}
