package ru.alexeystarchikov.moneywallet.accounts

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Ignore
import org.junit.Rule
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import java.math.BigDecimal
import java.util.UUID

@ExperimentalCoroutinesApi
class AccountListViewModelUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var sut: AccountListViewModel
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var currencyRateDaoMock: CurrencyRateDao
    private lateinit var preferenceAccessor: PreferenceAccessor
    private lateinit var dashboardStorage: DashboardTotalsStorage
    private lateinit var accountUiModelFactory: AccountUiModelFactory
    private val _showAccountGroupsFlow = MutableStateFlow(false)
    private val _showClosedAccountsFlow = MutableStateFlow(true)
    private val _allWithCurrency = MutableSharedFlow<List<AccountWithCurrency>>(replay = 2)

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        accountDaoMock = mockk<AccountDao> {
            every { allWithCurrency() } returns _allWithCurrency
            every { update(any<Account>()) } returns Unit
        }

        currencyDaoMock = mockk<CurrencyDao>()
        every { currencyDaoMock.observeAll() } returns flowOf(listOf(Currency(isMain = true)))

        currencyRateDaoMock = mockk<CurrencyRateDao>()
        every { currencyRateDaoMock.latestRates() } returns flowOf(listOf(CurrencyRate(rate = 1.0)))

        val dbMock = mockk<MoneyWalletDatabaseInternal>()
        every { dbMock.accountDao } returns accountDaoMock
        every { dbMock.currencyDao } returns currencyDaoMock
        every { dbMock.currencyRateDao } returns currencyRateDaoMock
        val databaseMock = MoneyWalletDatabase(dbMock)

        preferenceAccessor = mockk<PreferenceAccessor> {
            every { showAccountGroupsFlow } returns _showAccountGroupsFlow
            every { showAccountGroups } returns false
            every { accountsOrderFlow } returns flowOf(emptyList())
            every { showClosedAccountsFlow } returns _showClosedAccountsFlow
            every { showClosedAccounts } returns true
            every { preserveDecimals } returns false
        }

        dashboardStorage = mockk<DashboardTotalsStorage>()

        accountUiModelFactory = mockk<AccountUiModelFactory> {
            coEvery { create(any<Account>(), any<Currency>()) } answers {
                val arg = firstArg<Account>()
                val balanceValue = arg.balance ?: BigDecimal.ZERO
                val balanceText = balanceValue.toString()
                mockk<AccountUiModel> {
                    every { name } returns arg.name
                    every { balance } returns AccountBalance(balanceValue, balanceText)
                }
            }
        }

        sut = AccountListViewModel(
            databaseMock,
            preferenceAccessor,
            dashboardStorage,
            accountUiModelFactory
        )
    }

    @Test
    @Disabled
    fun accountsFetch_shouldUpdateNullBalance() = runTest {
        every { accountDaoMock.getBalance(any<UUID>()) } returns BigDecimal(1)
        _allWithCurrency.emit(
            listOf(
                AccountWithCurrency().apply {
                    account = Account(name = "a1", balance = null)
                    currency = Currency()
                },
                AccountWithCurrency().apply {
                    account = Account(name = "a2", balance = BigDecimal(15))
                    currency = Currency()
                }
            )
        )
        _allWithCurrency.emit(emptyList())

        sut.accounts.first()

        verify {
            accountDaoMock.getBalance(any<UUID>())
            accountDaoMock.update(any<Account>())
        }
    }

    @Test
    @Disabled
    fun accountsFetch_shouldReturnAccounts_whenAllBalanceNotNull() = runTest {
        _allWithCurrency.emit(
            listOf(
                AccountWithCurrency().apply {
                    account = Account(name = "a1", balance = BigDecimal(1))
                    currency = Currency()
                },
                AccountWithCurrency().apply {
                    account = Account(name = "a2", balance = BigDecimal(2))
                    currency = Currency()
                }
            )
        )

        val accounts = sut.accounts.drop(1).first()

        Assertions.assertEquals(
            BigDecimal(1),
            accounts[0].balance.value,
            "First account has wrong balance"
        )
        Assertions.assertEquals(
            BigDecimal(2),
            accounts[1].balance.value,
            "Second account has wrong balance"
        )
        verify(exactly = 0) {
            accountDaoMock.getBalance(any<UUID>())
            accountDaoMock.update(any<Account>())
        }
    }

    @Test
    @Disabled
    fun accountsFetch_shouldReturnAllAccounts_byDefault() = runTest {
        _allWithCurrency.emit(
            listOf(
                AccountWithCurrency().apply {
                    account = Account(name = "a1", balance = BigDecimal(1), isOpen = true)
                    currency = Currency()
                },
                AccountWithCurrency().apply {
                    account = Account(name = "a2", balance = BigDecimal(2), isOpen = false)
                    currency = Currency()
                },
                AccountWithCurrency().apply {
                    account = Account(name = "a3", balance = BigDecimal(3), isOpen = true)
                    currency = Currency()
                }
            )
        )

        val accounts = sut.accounts.drop(1).first()

        Assertions.assertEquals(
            3,
            accounts.size,
            "Have all accounts"
        )
    }

    @Test
    @Disabled
    fun accountsFetch_shouldReturnAllAccounts_whenShowClosed() = runTest {
        _showClosedAccountsFlow.update { true }
        _allWithCurrency.emit(
            listOf(
                AccountWithCurrency().apply {
                    account = Account(name = "a1", balance = BigDecimal(1), isOpen = true)
                    currency = Currency()
                },
                AccountWithCurrency().apply {
                    account = Account(name = "a2", balance = BigDecimal(2), isOpen = false)
                    currency = Currency()
                },
                AccountWithCurrency().apply {
                    account = Account(name = "a3", balance = BigDecimal(3), isOpen = true)
                    currency = Currency()
                }
            )
        )
        _showClosedAccountsFlow.update { true }

        val accounts = sut.accounts.drop(1).first()

        Assertions.assertEquals(
            3,
            accounts.size,
            "Have all accounts"
        )
    }

    @Test
    @Disabled
    fun accountsFetch_shouldReturnOnlyOpenAccounts_whenNotShowClosed() = runTest {
        _showClosedAccountsFlow.update { false }
        _allWithCurrency.emit(
            listOf(
                AccountWithCurrency().apply {
                    account = Account(name = "a1", balance = BigDecimal(1), isOpen = true)
                    currency = Currency()
                },
                AccountWithCurrency().apply {
                    account = Account(name = "a2", balance = BigDecimal(2), isOpen = false)
                    currency = Currency()
                },
                AccountWithCurrency().apply {
                    account = Account(name = "a3", balance = BigDecimal(3), isOpen = true)
                    currency = Currency()
                }
            )
        )
        _showClosedAccountsFlow.update { false }

        val accounts = sut.accounts.drop(1).first()

        Assertions.assertEquals(
            2,
            accounts.size,
            "Should have all accounts",
        )
        Assertions.assertArrayEquals(
            arrayOf("a1", "a3"),
            accounts.map { it.name }.toTypedArray(),
            "Should have open accounts"
        )
    }
}
