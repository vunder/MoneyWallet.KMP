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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@ExperimentalCoroutinesApi
class AccountListViewModelUnitTest {
    private lateinit var _showAccountGroupsFlow: MutableStateFlow<Boolean>
    private lateinit var _showClosedAccountsFlow: MutableStateFlow<Boolean>
    private lateinit var _preserveDecimalsFlow: MutableStateFlow<Boolean>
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
            every { observeAll() } returns flowOf(listOf(Currency(isMain = true)))
        }
        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { accountDao } returns accountDaoMock
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { currencyDao } returns currencyDaoMock
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
        }

        _showAccountGroupsFlow = MutableStateFlow(false)
        _showClosedAccountsFlow = MutableStateFlow(true)
        applicationPrefsAccessorMock = mock {
            every { showAccountGroupsFlow } returns _showAccountGroupsFlow
            every { showClosedAccountsFlow } returns _showClosedAccountsFlow
            every { accountsOrderFlow } returns flowOf(emptyList())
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
            backgroundWorkerHelperMock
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
