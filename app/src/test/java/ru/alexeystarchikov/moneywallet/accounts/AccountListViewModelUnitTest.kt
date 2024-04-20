package ru.alexeystarchikov.moneywallet.accounts

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.SavedStateHandle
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
import org.junit.Assert
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.any
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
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
    private val _showAccountGroupsFlow = MutableStateFlow(false)
    private val _showClosedAccountsFlow = MutableStateFlow(true)

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        accountDaoMock = Mockito.mock(AccountDao::class.java)

        currencyDaoMock = Mockito.mock(CurrencyDao::class.java)
        Mockito.`when`(currencyDaoMock.observeAll())
            .thenReturn(flowOf(listOf(Currency(isMain = true))))

        currencyRateDaoMock = Mockito.mock(CurrencyRateDao::class.java)
        Mockito.`when`(currencyRateDaoMock.latestRates())
            .thenReturn(flowOf(listOf(CurrencyRate(rate = 1.0))))

        val dbMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        Mockito.`when`(dbMock.accountDao).thenReturn(accountDaoMock)
        Mockito.`when`(dbMock.currencyDao).thenReturn(currencyDaoMock)
        Mockito.`when`(dbMock.currencyRateDao).thenReturn(currencyRateDaoMock)

        preferenceAccessor = Mockito.mock(PreferenceAccessor::class.java)
        Mockito.`when`(preferenceAccessor.showAccountGroupsFlow)
            .thenReturn(_showAccountGroupsFlow)
        Mockito.`when`(preferenceAccessor.accountsOrderFlow)
            .thenReturn(flowOf(emptyList()))
        Mockito.`when`(preferenceAccessor.showClosedAccountsFlow)
            .thenReturn(_showClosedAccountsFlow)

        dashboardStorage = Mockito.mock(DashboardTotalsStorage::class.java)

        sut = AccountListViewModel(
//            SavedStateHandle(),
            MoneyWalletDatabase(dbMock),
            preferenceAccessor,
            dashboardStorage
        )
    }

    @Test
    fun accountsFetch_shouldUpdateNullBalance() = runTest {
        Mockito.`when`(accountDaoMock.allWithCurrency())
            .thenReturn(
                flowOf(
                    listOf(
                        AccountWithCurrency().apply {
                            account = Account(name = "a1", balance = null)
                            currency = Currency()
                        },
                        AccountWithCurrency().apply {
                            account = Account(name = "a2", balance = BigDecimal(15))
                            currency = Currency()
                        }
                    ),
                    // Pushing empty list to avoid staled coroutine
                    emptyList()
                )
            )
        Mockito.`when`(accountDaoMock.getBalance(any(UUID::class.java)))
            .thenReturn(BigDecimal(1))

        sut.accounts.first()

        Mockito.verify(accountDaoMock, Mockito.times(1)).getBalance(any(UUID::class.java))
        Mockito.verify(accountDaoMock, Mockito.times(1)).update(any(Account::class.java))
    }

    @Test
    fun accountsFetch_shouldReturnAccounts_whenAllBalanceNotNull() = runTest {
        Mockito.`when`(accountDaoMock.allWithCurrency())
            .thenReturn(
                flowOf(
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
            )

        val accounts = sut.accounts.first()

        Assert.assertEquals(
            "First account has wrong balance",
            BigDecimal(1),
            accounts[0].balance.value
        )
        Assert.assertEquals(
            "Second account has wrong balance",
            BigDecimal(2),
            accounts[1].balance.value
        )
        Mockito.verify(accountDaoMock, Mockito.never()).getBalance(any(UUID::class.java))
        Mockito.verify(accountDaoMock, Mockito.never()).update(any(Account::class.java))
    }

    @Test
    fun accountsFetch_shouldReturnAllAccounts_byDefault() = runTest {
        Mockito.`when`(accountDaoMock.allWithCurrency())
            .thenReturn(
                flowOf(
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
            )

        val accounts = sut.accounts.first()

        Assert.assertEquals(
            "Have all accounts",
            3,
            accounts.size
        )
    }

    @Test
    fun accountsFetch_shouldReturnAllAccounts_whenShowClosed() = runTest {
        _showClosedAccountsFlow.update { true }
        Mockito.`when`(accountDaoMock.allWithCurrency())
            .thenReturn(
                flowOf(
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
            )
        _showClosedAccountsFlow.update { true }

        val accounts = sut.accounts.first()

        Assert.assertEquals(
            "Have all accounts",
            3,
            accounts.size
        )
    }

    @Test
    fun accountsFetch_shouldReturnOnlyOpenAccounts_whenNotShowClosed() = runTest {
        _showClosedAccountsFlow.update { false}
        Mockito.`when`(accountDaoMock.allWithCurrency())
            .thenReturn(
                flowOf(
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
            )
        _showClosedAccountsFlow.update { false }

        val accounts = sut.accounts.first()

        Assert.assertEquals(
            "Should have all accounts",
            2,
            accounts.size
        )
        Assert.assertArrayEquals(
            "Should have open accounts",
            arrayOf("a1", "a3"),
            accounts.map { it.name }.toTypedArray()
        )
    }

    @Test
    fun accountGroupsFetch_shouldUpdateNullBalance() = runTest {
        Mockito.`when`(accountDaoMock.groupsWithDetails())
            .thenReturn(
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
                    // Pushing empty list to avoid staled coroutine
                    emptyList()
                )
            )
        Mockito.`when`(accountDaoMock.getBalance(any(UUID::class.java)))
            .thenReturn(BigDecimal(1))
        _showAccountGroupsFlow.update { true }

        sut.accountGroups.first()

        Mockito.verify(accountDaoMock, Mockito.times(1)).getBalance(any(UUID::class.java))
        Mockito.verify(accountDaoMock, Mockito.times(1)).update(any(Account::class.java))
    }

    @Test
    fun accountGroupsFetch_shouldReturnAccounts_whenAllBalanceNotNull() = runTest {
        Mockito.`when`(accountDaoMock.groupsWithDetails())
            .thenReturn(
                flowOf(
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
            )
        Mockito.`when`(preferenceAccessor.showAccountGroupsFlow)
            .thenReturn(flowOf(true))

        val (groups, _) = sut.accountGroups.first()

        Assert.assertEquals(
            "First account has wrong balance",
            BigDecimal(1),
            groups[0].accounts[0].balance
        )
        Assert.assertEquals(
            "Second account has wrong balance",
            BigDecimal(2),
            groups[1].accounts[0].balance
        )
        Mockito.verify(accountDaoMock, Mockito.never()).getBalance(any(UUID::class.java))
        Mockito.verify(accountDaoMock, Mockito.never()).update(any(Account::class.java))
    }
}
