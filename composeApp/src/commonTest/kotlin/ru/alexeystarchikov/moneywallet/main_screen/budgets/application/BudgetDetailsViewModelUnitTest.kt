package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

import androidx.lifecycle.SavedStateHandle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetDetailsViewModelUnitTest {
    private val oneTimeBudget = Budget(
        id = Uuid.random(),
        name = "Trip",
        type = BudgetType.OneTime,
        limit = BigDecimal.fromInt(-1000),
        balance = BigDecimal.ZERO,
        periodStart = LocalDateTime(2099, 5, 10, 0, 0),
        periodEnd = LocalDateTime(2099, 5, 21, 0, 0)
    )

    private lateinit var savedStateHandle: SavedStateHandle

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(budget: Budget): BudgetDetailsViewModel {
        val budgetDaoMock = mock<BudgetDao>(MockMode.autofill) {
            every { getLive(any()) } returns flowOf(budget)
            everySuspend { getAccounts(any()) } returns emptyList()
            everySuspend { getCategories(any()) } returns emptyList()
            everySuspend { getProjects(any()) } returns emptyList()
            everySuspend { getReceivers(any()) } returns emptyList()
            everySuspend { getTagIds(any()) } returns emptyList()
        }
        val transactionDaoMock = mock<TransactionDao>(MockMode.autofill) {
            everySuspend { sumTransactions(any()) } returns BigDecimal.ZERO
        }
        val currencyRepoMock = mock<CurrencyRepository> {
            every { mainCurrency } returns MutableStateFlow(
                Currency(id = Uuid.random(), name = "US Dollar", isoCode = "USD", isMain = true)
            )
        }
        val database = mock<IMoneyWalletDatabase> {
            every { budgetDao } returns budgetDaoMock
            every { transactionDao } returns transactionDaoMock
            every { currencyRepo } returns currencyRepoMock
        }
        val preferences = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
            every { preserveDecimalsFlow } returns flowOf(false)
            every { dateFormatFlow } returns flowOf("dd.MM.yyyy")
        }
        val platform = mock<Platform> {
            every { getMonthNames() } returns listOf(
                "January", "February", "March", "April", "May", "June", "July",
                "August", "September", "October", "November", "December"
            )
            every { formatNumber(any<Double>(), any()) } calls { it.arg<Double>(0).toInt().toString() }
        }
        savedStateHandle = SavedStateHandle(mapOf("budgetId" to budget.id.asString()))
        return BudgetDetailsViewModel(savedStateHandle, database, preferences, platform)
    }

    @Test
    fun `budgetInfo should show own period without period navigation for one-time budget`() = runTest {
        val info = createViewModel(oneTimeBudget).budgetInfo
            .filter { it.name.isNotEmpty() }
            .first()

        assertFalse(info.hasPeriods)
        assertEquals("10 May 2099", info.periodStart)
        assertEquals("20 May 2099", info.periodEnd)
    }

    @Test
    fun `budgetInfo should keep period navigation for recurring budget`() = runTest {
        val budget = oneTimeBudget.copy(type = BudgetType.Monthly, periodStart = null, periodEnd = null)

        val info = createViewModel(budget).budgetInfo
            .filter { it.name.isNotEmpty() }
            .first()

        assertTrue(info.hasPeriods)
    }

    @Test
    fun `canGoForward should be false for upcoming one-time budget`() = runTest {
        assertFalse(createViewModel(oneTimeBudget).canGoForward.first())
    }

    @Test
    fun `statistics should be empty for one-time budget`() = runTest {
        val viewModel = createViewModel(oneTimeBudget)

        assertEquals(0, viewModel.statistics.first().size)
        assertEquals(null, viewModel.infoWithPeriods.value)
    }

    @Test
    fun `prevPeriod and nextPeriod should not change date for one-time budget`() = runTest {
        val viewModel = createViewModel(oneTimeBudget)
        val date = savedStateHandle.get<String>("date")

        viewModel.prevPeriod().join()
        viewModel.nextPeriod().join()

        assertEquals(date, savedStateHandle.get<String>("date"))
    }
}
