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
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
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
    private lateinit var budgetDaoMock: BudgetDao
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var platformMock: Platform
    private lateinit var sut: BudgetEditViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        savedStateHandleMock = SavedStateHandle()

        budgetFlow = MutableSharedFlow(1)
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
            }
            every { categoryDao } returns mock {
                every { getStructured() } returns flowOf()
            }
            every { projectDao } returns mock {
                every { getStructured() } returns flowOf()
            }
            every { receiverDao } returns mock {
                every { all } returns flowOf()
            }
            every { accountRepo } returns AccountRepository(mock {
                every { all } returns flowOf()
            })
            every { tagDao } returns mock {
                every { allTagsFlow } returns flowOf()
            }
        }

        transactionPrefsAccessorMock = mock(MockMode.autofill)
        platformMock = mock(MockMode.autofill)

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
    fun `setType should set type`() = runTest {
        BudgetType.entries.forEach { type ->
            sut.setType(type)

            assertEquals(type, sut.type.first())
        }
    }

    @Test
    fun `setType should set weekly date range`() = runTest {
        sut.setType(BudgetType.Weekly)

        assertEquals(1, savedStateHandleMock["date-start"])
        assertEquals(7, savedStateHandleMock["date-end"])
    }

    @Test
    fun `setType should set custom weekly date range`() = runTest {
        listOf((5 to 2), (1 to 4), (6 to 7)).forEach { (start, end) ->
            sut.setDateRange(start, end)
            sut.setType(BudgetType.Weekly)

            assertEquals(start, savedStateHandleMock["date-start"])
            assertEquals(end, savedStateHandleMock["date-end"])
        }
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

        assertEquals("m4 - m9", sut.dateRangeText.first())
    }
}
