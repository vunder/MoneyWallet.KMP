package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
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
}
