package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

import androidx.lifecycle.SavedStateHandle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetEditError
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetEditViewModelUnitTest {
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var budgetFlow: MutableSharedFlow<Budget>
    private lateinit var accountsFlow: MutableSharedFlow<List<Account>>
    private lateinit var budgetDaoMock: BudgetDao
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var platformMock: Platform
    private lateinit var sut: BudgetEditViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        savedStateHandleMock = SavedStateHandle()

        budgetFlow = MutableSharedFlow(1)
        accountsFlow = MutableSharedFlow(1)
        budgetDaoMock = mock(MockMode.autofill) {
            every { getLive(any()) } returns budgetFlow
            everySuspend { getCategories(any()) } returns emptyList()
            everySuspend { getProjects(any()) } returns emptyList()
            everySuspend { getAccounts(any()) } returns emptyList()
            everySuspend { getReceivers(any()) } returns emptyList()
            everySuspend { getTags(any()) } returns emptyList()
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { budgetDao } returns budgetDaoMock
            every { currencyRepo } returns mock {
                every { mainCurrency } returns MutableSharedFlow()
                every { observeAll } returns flowOf()
            }
            every { categoryDao } returns mock {
                every { getStructured() } returns flowOf()
            }
            every { projectDao } returns mock {
                every { getStructured() } returns flowOf()
            }
            every { receiverDao } returns mock {
                every { getStructured() } returns flowOf()
            }
            every { accountRepo } returns AccountRepository(mock {
                every { all } returns accountsFlow
            })
            every { tagDao } returns mock {
                every { allTagsFlow } returns flowOf()
            }
        }

        transactionPrefsAccessorMock = mock(MockMode.autofill) {
            every { preserveDecimalsFlow } returns flowOf(false)
        }
        platformMock = mock(MockMode.autofill) {
            every { firstDayOfWeek } returns 1
        }

        sut = BudgetEditViewModel(
            savedStateHandleMock,
            databaseMock,
            transactionPrefsAccessorMock,
            platformMock
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `setSelectedCategories should set value as string`() = runTest {
        val ids = (1..3).map { Uuid.random() }

        sut.setSelectedCategories(ids)

        assertEquals(ids.joinToString(",") { it.asString() }, savedStateHandleMock["categories"])
    }

    @Test
    fun `setSelectedReceivers should set value as string`() = runTest {
        val ids = (1..3).map { Uuid.random() }

        sut.setSelectedReceivers(false, ids)

        assertEquals(ids.joinToString(",") { it.asString() }, savedStateHandleMock["receivers"])
    }

    @Test
    fun `setSelectedProjects should set value as string`() = runTest {
        val ids = (1..3).map { Uuid.random() }

        sut.setSelectedProjects(false, ids)

        assertEquals(ids.joinToString(",") { it.asString() }, savedStateHandleMock["projects"])
    }

    @Test
    fun `setSelectedAccounts should set value as string`() = runTest {
        val ids = (1..3).map { Uuid.random() }

        sut.setSelectedAccounts(ids)

        assertEquals(ids.joinToString(",") { it.asString() }, savedStateHandleMock["accounts"])
    }

    @Test
    fun `selectedAccounts should have all accounts when all are saved as null`() = runTest {
        val accounts = listOf(Account(id = Uuid.random()), Account(id = Uuid.random(), isOpen = false))
        accountsFlow.emit(accounts)

        sut.setSelectedAccounts(null)

        assertEquals(accounts.map { it.id }, sut.selectedAccounts.first())
    }

    @Test
    fun `selectedAccounts should have only chosen accounts`() = runTest {
        val accounts = listOf(Account(id = Uuid.random()), Account(id = Uuid.random()))
        accountsFlow.emit(accounts)

        sut.setSelectedAccounts(listOf(accounts[1].id))

        assertEquals(listOf(accounts[1].id), sut.selectedAccounts.first())
    }

    @Test
    fun `setType should set type`() = runTest {
        BudgetType.entries.forEach { type ->
            sut.setType(type)

            assertEquals(type, sut.type.first())
        }
    }

    @Test
    fun `setType should set weekly date range`() = runTest {
        // First day of week to the saved full week, 0 is Sunday
        mapOf(1 to (1 to 0), 7 to (0 to 6), 6 to (6 to 5)).forEach { (firstDay, week) ->
            every { platformMock.firstDayOfWeek } returns firstDay
            sut.setType(BudgetType.Monthly)
            sut.setType(BudgetType.Weekly)

            assertEquals(week.first, savedStateHandleMock["date-start"])
            assertEquals(week.second, savedStateHandleMock["date-end"])
        }
    }

    @Test
    fun `setType should keep custom weekly date range when type is not changed`() = runTest {
        sut.setType(BudgetType.Weekly)
        listOf((5 to 2), (1 to 4), (6 to 0)).forEach { (start, end) ->
            sut.setDateRange(start, end)
            sut.setType(BudgetType.Weekly)

            assertEquals(start, savedStateHandleMock["date-start"])
            assertEquals(end, savedStateHandleMock["date-end"])
        }
    }

    @Test
    fun `setType should set full range when changing from weekly`() = runTest {
        mapOf(BudgetType.Monthly to 31, BudgetType.Yearly to 12).forEach { (type, end) ->
            sut.setType(BudgetType.Weekly)
            sut.setType(type)

            assertEquals(1, savedStateHandleMock["date-start"])
            assertEquals(end, savedStateHandleMock["date-end"])
        }
    }

    @Test
    fun `should load legacy 7 as Sunday`() = runTest {
        every { platformMock.getWeekNames() } returns (1..7).map { "w$it" }
        budgetFlow.emit(Budget(type = BudgetType.Weekly, startDate = 3, endDate = 7))
        savedStateHandleMock["budgetId"] = Uuid.random().asString()
        sut.dateStart.filter { it == 3 }.first()

        assertEquals(0, sut.dateEnd.first { it != 31 })
        assertEquals("w3 - w7", sut.dateRangeText.first())
    }

    @Test
    fun `setType should set monthly date range`() = runTest {
        sut.setType(BudgetType.Monthly)

        assertEquals(1, savedStateHandleMock["date-start"])
        assertEquals(31, savedStateHandleMock["date-end"])
    }

    @Test
    fun `setType should set custom monthly date range`() = runTest {
        listOf((1 to 30), (5 to 1), (20 to 28)).forEach { (start, end) ->
            sut.setDateRange(start, end)
            sut.setType(BudgetType.Monthly)

            assertEquals(start, savedStateHandleMock["date-start"])
            assertEquals(end, savedStateHandleMock["date-end"])
        }
    }

    @Test
    fun `setType should set yearly date range`() = runTest {
        sut.setType(BudgetType.Yearly)

        assertEquals(1, savedStateHandleMock["date-start"])
        assertEquals(12, savedStateHandleMock["date-end"])
    }

    @Test
    fun `setType should set custom yearly date range`() = runTest {
        listOf((1 to 10), (9 to 4), (6 to 9)).forEach { (start, end) ->
            sut.setDateRange(start, end)
            sut.setType(BudgetType.Yearly)

            assertEquals(start, savedStateHandleMock["date-start"])
            assertEquals(end, savedStateHandleMock["date-end"])
        }
    }

    @Test
    fun `setLimit should set limit value`() {
        sut.setLimit(BigDecimal.fromDouble(12.6))

        assertEquals(BigDecimal.fromDouble(12.6).convertToString(), savedStateHandleMock["limit"])
    }

    @Test
    fun `setSelectedCategories should set categories as string`() {
        val ids = listOf(Uuid.new(), Uuid.NIL, Uuid.random())
        sut.setSelectedCategories(ids)

        assertEquals(ids.joinToString(",") { it.asString() }, savedStateHandleMock["categories"])
    }

    @Test
    fun `setSelectedProjects should set projects as string`() {
        val ids = listOf(Uuid.new(), Uuid.NIL, Uuid.random())
        sut.setSelectedProjects(true, ids)

        assertEquals(ids.joinToString(",") { it.asString() }, savedStateHandleMock["projects"])
        assertTrue(savedStateHandleMock["null_project"]!!)
    }

    @Test
    fun `setSelectedAccounts should set accounts as string`() {
        val ids = listOf(Uuid.new(), Uuid.NIL, Uuid.random())
        sut.setSelectedAccounts(ids)

        assertEquals(ids.joinToString(",") { it.asString() }, savedStateHandleMock["accounts"])
    }

    @Test
    fun `should set budget data when loading data`() = runTest {
        val budget = Budget(
            id = Uuid.new(),
            startDate = 2,
            endDate = 6
        )
        budgetFlow.emit(budget)
        savedStateHandleMock["budgetId"] = Uuid.random().asString()
        sut.dateStart.filter { it == 2 }.first()

        assertEquals(budget.startDate, savedStateHandleMock["date-start"])
        assertEquals(budget.endDate, savedStateHandleMock["date-end"])
    }

    @Test
    fun `dateRangeText should have value for weekly budget`() = runTest {
        every { platformMock.getWeekNames() } returns (1..7).map { "w$it" }
        budgetFlow.emit(Budget(type = BudgetType.Weekly, startDate = 4, endDate = 1))
        savedStateHandleMock["budgetId"] = Uuid.random().asString()
        sut.dateStart.filter { it == 4 }.first()
        sut.type.first { it == BudgetType.Weekly }

        assertEquals("w4 - w1", sut.dateRangeText.first())
    }

    @Test
    fun `dateRangeText should have value for monthly budget`() = runTest {
        budgetFlow.emit(Budget(type = BudgetType.Monthly, startDate = 1, endDate = 21))
        savedStateHandleMock["budgetId"] = Uuid.random().asString()
        sut.dateEnd.filter { it == 21 }.first()

        assertEquals("1 - 21", sut.dateRangeText.first())
    }

    @Test
    fun `dateRangeText should have value for yearly budget`() = runTest {
        every { platformMock.getMonthNames() } returns (1..12).map { "m$it" }
        budgetFlow.emit(Budget(type = BudgetType.Yearly, startDate = 4, endDate = 9))
        savedStateHandleMock["budgetId"] = Uuid.random().asString()
        sut.dateStart.filter { it == 4 }.first()
        sut.type.first { it == BudgetType.Yearly }

        assertEquals("m4 - m9", sut.dateRangeText.first())
    }

    @Test
    fun `should set inclusive period when loading one-time budget`() = runTest {
        budgetFlow.emit(
            Budget(
                type = BudgetType.OneTime,
                periodStart = LocalDateTime(2026, 5, 10, 0, 0),
                periodEnd = LocalDateTime(2026, 5, 21, 0, 0)
            )
        )
        savedStateHandleMock["budgetId"] = Uuid.random().asString()
        sut.periodEnd.filter { it == LocalDate(2026, 5, 20) }.first()

        assertEquals(LocalDate(2026, 5, 10), sut.periodStart.value)
    }

    @Test
    fun `setType should keep date range for one-time budget`() = runTest {
        sut.setDateRange(3, 9)
        sut.setType(BudgetType.OneTime)

        assertEquals(BudgetType.OneTime.name, savedStateHandleMock["type"])
        assertEquals(3, savedStateHandleMock["date-start"])
        assertEquals(9, savedStateHandleMock["date-end"])
    }

    @Test
    fun `save should report invalid period when end is before start`() = runTest {
        sut.setName("Trip")
        sut.setType(BudgetType.OneTime)
        sut.setPeriodStart(LocalDate(2099, 5, 10))
        sut.setPeriodEnd(LocalDate(2099, 5, 9))

        sut.save {}

        assertEquals(BudgetEditError.InvalidPeriod, sut.saveError.first())
    }

    @Test
    fun `save should report invalid period when new budget ends in the past`() = runTest {
        sut.setName("Trip")
        sut.setType(BudgetType.OneTime)
        sut.setPeriodStart(LocalDate(2020, 5, 10))
        sut.setPeriodEnd(LocalDate(2020, 5, 20))

        sut.save {}

        assertEquals(BudgetEditError.InvalidPeriod, sut.saveError.first())
    }

    @Test
    fun `save should still require categories for recurring budget`() = runTest {
        sut.setName("Food")
        sut.setType(BudgetType.Monthly)

        sut.save {}

        assertEquals(BudgetEditError.NoCategories, sut.saveError.first())
    }
}
