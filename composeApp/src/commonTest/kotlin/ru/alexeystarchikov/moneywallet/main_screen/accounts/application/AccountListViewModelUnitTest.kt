package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import app.cash.turbine.test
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
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountRowUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountsTabUiModel
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@ExperimentalCoroutinesApi
class AccountListViewModelUnitTest {
    private lateinit var _showAccountGroupsFlow: MutableStateFlow<Boolean>
    private lateinit var _showClosedAccountsFlow: MutableStateFlow<Boolean>
    private lateinit var _preserveDecimalsFlow: MutableStateFlow<Boolean>
    private val _accountsOrderFlow = MutableStateFlow<List<Uuid>>(emptyList())
    private val mainCurrency = Currency(id = Uuid.new(), isMain = true)
    private val euro = Currency(id = Uuid.new())
    private lateinit var _all: MutableSharedFlow<List<Account>>

    private lateinit var accountDaoMock: AccountDao
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var dashboardTotalsStorageMock: DashboardTotalsStorage
    private lateinit var accountUiModelFactoryMock: AccountUiModelFactory
    private lateinit var widgetHelperMock: WidgetHelper
    private lateinit var backgroundWorkerHelperMock: BackgroundWorkerHelper

    private lateinit var sut: AccountListViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        _all = MutableSharedFlow(replay = 1)
        accountDaoMock = mock(MockMode.autofill) {
            every { all } returns _all
        }

        val currencyDaoMock = mock<CurrencyDao>(MockMode.autofill) {
            every { observeAll() } returns flowOf(listOf(mainCurrency, euro))
        }
        val currencyRateDaoMock = mock<CurrencyRateDao> {
            every { actualRates(any()) } returns flowOf(listOf(CurrencyRate(parentCurrencyId = euro.id, rate = 2.0)))
        }
        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { accountDao } returns accountDaoMock
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { currencyDao } returns currencyDaoMock
            every { currencyRateDao } returns currencyRateDaoMock
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
        }

        _showAccountGroupsFlow = MutableStateFlow(false)
        _showClosedAccountsFlow = MutableStateFlow(true)
        applicationPrefsAccessorMock = mock {
            every { showAccountGroupsFlow } returns _showAccountGroupsFlow
            every { showClosedAccountsFlow } returns _showClosedAccountsFlow
            everySuspend { setShowClosedAccounts(any()) } calls { (value: Boolean) -> _showClosedAccountsFlow.value = value }
            every { accountsOrderFlow } returns _accountsOrderFlow
            everySuspend { setAccountsOrder(any()) } calls { (order: List<Uuid>) -> _accountsOrderFlow.value = order }
        }

        _preserveDecimalsFlow = MutableStateFlow(false)

        dashboardTotalsStorageMock = mock {
            everySuspend { reset() } returns Unit
        }
        widgetHelperMock = mock(MockMode.autofill)
        backgroundWorkerHelperMock = mock(MockMode.autofill)

        accountUiModelFactoryMock = mock {
            everySuspend {
                create(any(), any())
            } calls { (account: Account, _: Currency) ->
                val balanceValue = account.balance ?: BigDecimal.zero()
                val balanceText = balanceValue.toString()
                AccountUiModel.GenericAccountUiModel(
                    Uuid.new(),
                    account.name,
                    AccountType.Cash,
                    null,
                    AccountBalance(balanceValue, balanceText)
                )
            }
        }

        sut = AccountListViewModel(
            databaseMock,
            applicationPrefsAccessorMock,
            dashboardTotalsStorageMock,
            accountUiModelFactoryMock,
            widgetHelperMock,
            backgroundWorkerHelperMock,
            mock<Platform> {
                every { formatNumber(any<Double>(), any()) } calls { (value: Double, _: Int?) -> value.toString() }
            },
            mock<TransactionPreferenceAccessor> {
                every { preserveDecimalsFlow } returns _preserveDecimalsFlow
            }
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun accountsFetch_shouldReturnAllAccounts_byDefault() = runTest {
        _showClosedAccountsFlow.update { true }
        _all.emit(
            listOf(
                Account(name = "a1", balance = BigDecimal.fromInt(1), isOpen = true),
                Account(name = "a2", balance = BigDecimal.fromInt(2), isOpen = false),
                Account(name = "a3", balance = BigDecimal.fromInt(3), isOpen = true)
            )
        )

        sut.accounts.test {
            var accounts = awaitItem()
            if (accounts.isEmpty())
                accounts = awaitItem()

            assertEquals(
                3,
                accounts.size,
                "Have all accounts"
            )
        }
    }

    @Test
    fun accountsFetch_shouldReturnAllAccounts_whenShowClosed() = runTest {
        _showClosedAccountsFlow.update { true }
        _all.emit(
            listOf(
                Account(name = "a1", balance = BigDecimal.fromInt(1), isOpen = true),
                Account(name = "a2", balance = BigDecimal.fromInt(2), isOpen = false),
                Account(name = "a3", balance = BigDecimal.fromInt(3), isOpen = true)
            )
        )

        sut.accounts.test {
            var accounts = awaitItem()
            if (accounts.isEmpty())
                accounts = awaitItem()

            assertEquals(
                3,
                accounts.size,
                "Have all accounts"
            )
        }
    }

    @Test
    fun accountsFetch_shouldReturnOnlyOpenAccounts_whenNotShowClosed() = runTest {
        _showClosedAccountsFlow.update { false }
        _all.emit(
            listOf(
                Account(name = "a1", balance = BigDecimal.fromInt(1), isOpen = true),
                Account(name = "a2", balance = BigDecimal.fromInt(2), isOpen = false),
                Account(name = "a3", balance = BigDecimal.fromInt(3), isOpen = true)
            )
        )
        _showClosedAccountsFlow.update { false }

        sut.accounts.test {
            var accounts = awaitItem()
            if (accounts.isEmpty())
                accounts = awaitItem()

            assertEquals(
                2,
                accounts.size,
                "Should have all accounts",
            )
            assertContentEquals(
                arrayOf("a1", "a3"),
                accounts.map { it.name }.toTypedArray(),
                "Should have open accounts"
            )
        }
    }

    private fun account(name: String, balance: Int = 1, isOpen: Boolean = true, currency: Currency = mainCurrency) =
        Account(
            id = Uuid.new(),
            name = name,
            currencyId = currency.id,
            balance = BigDecimal.fromInt(balance),
            isOpen = isOpen
        )

    private suspend fun tab(predicate: (AccountsTabUiModel) -> Boolean = { true }) =
        sut.tab.first { it.summary != null && predicate(it) }

    private fun List<AccountRowUiModel>.names() = map { it.account.name }

    @Test
    fun `tab should have closed accounts in their own section when only open ones are shown`() = runTest {
        _showClosedAccountsFlow.value = false
        _all.emit(listOf(account("a"), account("b", isOpen = false), account("c")))

        val tab = tab()

        assertEquals(listOf("a", "c"), tab.accounts.names())
        assertEquals(listOf("b"), tab.closed.names())
    }

    @Test
    fun `tab should have all accounts in the first section when closed ones are shown`() = runTest {
        _showClosedAccountsFlow.value = false
        _all.emit(listOf(account("a"), account("b", isOpen = false), account("c")))
        tab()

        sut.setShowClosedAccounts(true).join()

        val tab = tab { it.closed.isEmpty() }
        assertEquals(listOf("a", "b", "c"), tab.accounts.names())
    }

    @Test
    fun `tab should update when only the open or in total flag changes`() = runTest {
        _showClosedAccountsFlow.value = false
        val a = account("a")
        _all.emit(listOf(a))
        assertEquals(listOf("a"), tab().accounts.names())

        _all.emit(listOf(a.copy(isConsiderBalance = false)))
        assertEquals(listOf("a"), tab { it.accounts.any { row -> !row.isInTotal } }.accounts.names())

        _all.emit(listOf(a.copy(isOpen = false)))
        assertEquals(listOf("a"), tab { it.accounts.isEmpty() }.closed.names())
    }

    @Test
    fun `tab should have totals in the main currency without excluded accounts`() = runTest {
        _all.emit(
            listOf(
                account("a", 100),
                account("b", 10, currency = euro),
                account("c", -50),
                account("d", 7).copy(isConsiderBalance = false)
            )
        )

        val tab = tab()

        val summary = tab.summary!!
        assertEquals(70.0, summary.total.value.doubleValue(false))
        assertEquals(120.0, summary.have.value.doubleValue(false))
        assertEquals(50.0, summary.owe.value.doubleValue(false))
        assertEquals(listOf(true, true, true, false), tab.accounts.map { it.isInTotal })
    }

    @Test
    fun `accounts should be read once at start`() = runTest {
        var reads = 0
        every { accountDaoMock.all } returns flow {
            reads++
            emit(listOf(account("a")))
            awaitCancellation()
        }

        sut.accounts.first { it.isNotEmpty() }

        assertEquals(1, reads)
    }

    @Test
    fun `tab rows should have the approximate balance for other currencies only`() = runTest {
        _all.emit(listOf(account("a"), account("b", 10, currency = euro), account("c", currency = Currency(id = Uuid.new()))))

        val rows = tab().accounts

        assertNull(rows[0].approximateBalance)
        assertTrue(rows[1].approximateBalance!!.contains("20.0"))
        assertNull(rows[2].approximateBalance, "unknown rate")
    }

    @Test
    fun `setAccountsOrder should keep closed accounts after the open ones in their order`() = runTest {
        _showClosedAccountsFlow.value = false
        val a = account("a")
        val b = account("b", isOpen = false)
        val c = account("c")
        val d = account("d", isOpen = false)
        _accountsOrderFlow.value = listOf(d.id, a.id, b.id, c.id)
        _all.emit(listOf(a, b, c, d))

        sut.setAccountsOrder(listOf(c.id, a.id)).join()

        assertEquals(listOf(c.id, a.id, d.id, b.id), _accountsOrderFlow.value)
        val tab = tab { it.accounts.names().first() == "c" }
        assertEquals(listOf("c", "a"), tab.accounts.names())
        assertEquals(listOf("d", "b"), tab.closed.names())
    }

    @Test
    fun `setAccountsOrder should not lose an account missing from the new order`() = runTest {
        val a = account("a")
        val b = account("b")
        val closed = account("c", isOpen = false)
        _all.emit(listOf(a, b, closed))

        sut.setAccountsOrder(listOf(b.id)).join()

        assertEquals(listOf(b.id, a.id, closed.id), _accountsOrderFlow.value)
    }

    @Test
    fun `deleteAccount should remove account`() = runTest {
        val account = Account()
        every { accountDaoMock.getLive(any()) } returns flowOf(account)

        sut.deleteAccount(emptyGuid()).join()

        verifySuspend { accountDaoMock.remove(account) }
    }

    @Test
    fun `deleteAccount should call runDatabaseMaintenance`() = runTest {
        every { accountDaoMock.getLive(any()) } returns flowOf(Account())

        sut.deleteAccount(emptyGuid()).join()

        verifySuspend { backgroundWorkerHelperMock.runDatabaseMaintenance(true) }
    }

    @Test
    fun `deleteAccount should call reset dashboard storage`() = runTest {
        every { accountDaoMock.getLive(any()) } returns flowOf(Account())

        sut.deleteAccount(emptyGuid()).join()

        verifySuspend { dashboardTotalsStorageMock.reset() }
    }

    @Test
    fun `deleteAccount should update all widgets`() = runTest {
        every { accountDaoMock.getLive(any()) } returns flowOf(Account())

        sut.deleteAccount(emptyGuid()).join()

        verifySuspend { widgetHelperMock.updateAllWidgets(false) }
    }

    @Test
    fun `deleteAccount should not call service when no account`() = runTest {
        every { accountDaoMock.getLive(any()) } returns flowOf(null)

        sut.deleteAccount(emptyGuid()).join()

        verifySuspend(VerifyMode.not) {
            accountDaoMock.remove(any<Account>())
            accountDaoMock.updateAccountsBalance()
            widgetHelperMock.updateAllAccountWidgets()
            backgroundWorkerHelperMock.runDatabaseMaintenance(any())
            dashboardTotalsStorageMock.reset()
            widgetHelperMock.updateAllWidgets(any())
        }
    }
}
