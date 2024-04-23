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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCase
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCaseFactory
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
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
    private lateinit var accountDetailsUseCase: AccountDetailsUseCase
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
            every { hasProjection(any<UUID>()) } returns flowOf(false)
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

        preferenceAccessor = mockk<PreferenceAccessor>()
        every { preferenceAccessor.showAccountGroupsFlow } returns _showAccountGroupsFlow
        every { preferenceAccessor.accountsOrderFlow } returns flowOf(emptyList())
        every { preferenceAccessor.showClosedAccountsFlow } returns _showClosedAccountsFlow

        dashboardStorage = mockk<DashboardTotalsStorage>()

        accountDetailsUseCase = mockk<AccountDetailsUseCase>()
        coEvery {
            accountDetailsUseCase.invoke(
                any<Account>(),
                any<Currency>()
            )
        } returns emptyList()
        val useCaseFactory = mockk<AccountDetailsUseCaseFactory> {
            every { get(any<AccountType>()) } returns accountDetailsUseCase
        }

        sut = AccountListViewModel(
//            SavedStateHandle(),
            databaseMock,
            preferenceAccessor,
            dashboardStorage,
            useCaseFactory
        )
    }

    @Test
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

        val accounts = sut.accounts.first()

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

        val accounts = sut.accounts.first()

        Assertions.assertEquals(
            3,
            accounts.size,
            "Have all accounts"
        )
    }

    @Test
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

        val accounts = sut.accounts.first()

        Assertions.assertEquals(
            3,
            accounts.size,
            "Have all accounts"
        )
    }

    @Test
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

        val accounts = sut.accounts.first()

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

    @Test
    fun accountGroupsFetch_shouldUpdateNullBalance() = runTest {
        every { accountDaoMock.groupsWithDetails() } returns
                flowOf(
                    listOf(
                        AccountGroupDetails().apply {
                            accounts = listOf(Account(name = "a1", balance = null))
                            pairs = emptyList()
                        },
                        AccountGroupDetails().apply {
                            accounts = listOf(Account(name = "a2", balance = BigDecimal(15)))
                            pairs = emptyList()
                        }
                    ),
                    emptyList()
                )
        every { accountDaoMock.getBalance(any<UUID>()) } returns BigDecimal(1)
        _showAccountGroupsFlow.update { true }

        sut.accountGroups.first()

        verify {
            accountDaoMock.getBalance(any<UUID>())
            accountDaoMock.update(any<Account>())
        }
    }

    @Test
    fun accountGroupsFetch_shouldReturnAccounts_whenAllBalanceNotNull() = runTest {
        every { accountDaoMock.groupsWithDetails() } returns flowOf(
            listOf(
                AccountGroupDetails().apply {
                    accounts = listOf(Account(name = "a1", balance = BigDecimal(1)))
                    pairs = emptyList()
                },
                AccountGroupDetails().apply {
                    accounts = listOf(Account(name = "a2", balance = BigDecimal(2)))
                    pairs = emptyList()
                }
            )
        )
        every { preferenceAccessor.showAccountGroupsFlow } returns flowOf(true)

        val (groups, _) = sut.accountGroups.first()

        Assertions.assertEquals(
            BigDecimal(1),
            groups[0].accounts[0].balance,
            "First account has wrong balance"
        )
        Assertions.assertEquals(
            BigDecimal(2),
            groups[1].accounts[0].balance,
            "Second account has wrong balance"
        )
//        Mockito.verify(accountDaoMock, Mockito.never()).getBalance(any(UUID::class.java))
//        Mockito.verify(accountDaoMock, Mockito.never()).update(any(Account::class.java))
    }
}
