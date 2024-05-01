package ru.alexeystarchikov.moneywallet.accounts

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.Disabled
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
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountGroupListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import java.math.BigDecimal
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class AccountGroupListViewModelUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var sut: AccountGroupListViewModel
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var currencyRateDaoMock: CurrencyRateDao
    private lateinit var preferenceAccessor: TransactionPreferenceAccessor
    private lateinit var accountUiModelFactory: AccountUiModelFactory
    private val _groupsWithDetails = MutableSharedFlow<List<AccountGroupDetails>>(replay = 2)

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        accountDaoMock = mockk<AccountDao> {
            every { groupsWithDetails() } returns _groupsWithDetails
            every { hasProjection(any<UUID>()) } returns flowOf(false)
            every { update(any<Account>()) } returns Unit
        }

        currencyDaoMock = mockk<CurrencyDao>()
        every { currencyDaoMock.observeAll() } returns flowOf(listOf(Currency(isMain = true)))

        currencyRateDaoMock = mockk<CurrencyRateDao>()
        every { currencyRateDaoMock.latestRates() } returns flowOf(listOf(CurrencyRate(rate = 1.0)))

        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { accountDao } returns accountDaoMock
            every { currencyDao } returns currencyDaoMock
            every { currencyRateDao } returns currencyRateDaoMock
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        preferenceAccessor = mockk<TransactionPreferenceAccessor> {
            every { preserveDecimals } returns false
        }

        accountUiModelFactory = mockk<AccountUiModelFactory> {
            coEvery { create(any<Account>(), any<Currency>()) } answers {
                val account = firstArg<Account>()
                mockk<AccountUiModel> {
                    every { balance } returns AccountBalance(account.balance ?: BigDecimal.ZERO, "")
                }
            }
        }

        sut = AccountGroupListViewModel(
            databaseMock,
            preferenceAccessor,
            accountUiModelFactory
        )
    }

    @Test
    @Disabled
    fun accountGroupsFetch_shouldUpdateNullBalance() = runTest {
        _groupsWithDetails.emit(
            listOf(
                AccountGroupDetails().apply {
                    accounts = listOf(Account(name = "a1", balance = null))
                    pairs = emptyList()
                },
                AccountGroupDetails().apply {
                    accounts = listOf(Account(name = "a2", balance = BigDecimal(15)))
                    pairs = emptyList()
                }
            ))
        _groupsWithDetails.emit(emptyList())
        every { accountDaoMock.getBalance(any<UUID>()) } returns BigDecimal(1)

        sut.accountGroups.first()

        verify(exactly = 1) {
            accountDaoMock.getBalance(any<UUID>())
            accountDaoMock.update(any<Account>())
        }
    }

    @Test
    @Disabled
    fun accountGroupsFetch_shouldReturnAccounts_whenAllBalanceNotNull() = runTest {
        _groupsWithDetails.emit(
            listOf(
                AccountGroupDetails().apply {
                    accountsGroup = AccountsGroup()
                    accounts = listOf(Account(name = "a1", balance = BigDecimal(1)))
                    pairs = emptyList()
                },
                AccountGroupDetails().apply {
                    accountsGroup = AccountsGroup()
                    accounts = listOf(Account(name = "a2", balance = BigDecimal(2)))
                    pairs = emptyList()
                }
            )
        )

        val groups = sut.accountGroups.drop(1).first()

        Assertions.assertEquals(
            BigDecimal(1),
            groups[0].accounts[0].balance.value,
            "First account has wrong balance"
        )
        Assertions.assertEquals(
            BigDecimal(2),
            groups[1].accounts[0].balance.value,
            "Second account has wrong balance"
        )
        verify(exactly = 0) {
            accountDaoMock.getBalance(any<UUID>())
            accountDaoMock.update(any<Account>())
        }
    }
}
