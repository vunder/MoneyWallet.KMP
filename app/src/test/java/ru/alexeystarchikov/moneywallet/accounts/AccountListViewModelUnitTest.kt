package ru.alexeystarchikov.moneywallet.accounts

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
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
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
@ExperimentalCoroutinesApi
class AccountListViewModelUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var sut: AccountListViewModel
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var currencyRateDaoMock: CurrencyRateDao
    private lateinit var preferenceAccessor: ApplicationPreferenceAccessor
    private lateinit var trnPreferenceAccessor: TransactionPreferenceAccessor
    private lateinit var dashboardStorage: DashboardTotalsStorage
    private lateinit var accountUiModelFactory: AccountUiModelFactory
    private lateinit var _showAccountGroupsFlow: MutableStateFlow<Boolean>
    private lateinit var _showClosedAccountsFlow: MutableStateFlow<Boolean>
    private lateinit var _preserveDecimalsFlow: MutableStateFlow<Boolean>
    private lateinit var _all: MutableSharedFlow<List<Account>>

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        _all = MutableSharedFlow(replay = 1)
        accountDaoMock = mockk<AccountDao> {
            every { all } returns _all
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

        _showAccountGroupsFlow = MutableStateFlow(false)
        _showClosedAccountsFlow = MutableStateFlow(true)
        preferenceAccessor = mockk<ApplicationPreferenceAccessor> {
            every { showAccountGroupsFlow } returns _showAccountGroupsFlow
            every { accountsOrderFlow } returns flowOf(emptyList())
            every { showClosedAccountsFlow } returns _showClosedAccountsFlow
        }

        _preserveDecimalsFlow = MutableStateFlow(false)
        trnPreferenceAccessor = mockk<TransactionPreferenceAccessor> {
            every { preserveDecimalsFlow } returns _preserveDecimalsFlow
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
            trnPreferenceAccessor,
            dashboardStorage,
            accountUiModelFactory
        )
    }

    @Test
    fun accountsFetch_shouldReturnAllAccounts_byDefault() = runTest {
        _showClosedAccountsFlow.update { true }
        _all.emit(
            listOf(
                Account(name = "a1", balance = BigDecimal(1), isOpen = true),
                Account(name = "a2", balance = BigDecimal(2), isOpen = false),
                Account(name = "a3", balance = BigDecimal(3), isOpen = true)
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
        _all.emit(
            listOf(
                Account(name = "a1", balance = BigDecimal(1), isOpen = true),
                Account(name = "a2", balance = BigDecimal(2), isOpen = false),
                Account(name = "a3", balance = BigDecimal(3), isOpen = true)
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
    fun accountsFetch_shouldReturnOnlyOpenAccounts_whenNotShowClosed() = runTest {
        _showClosedAccountsFlow.update { false }
        _all.emit(
            listOf(
                Account(name = "a1", balance = BigDecimal(1), isOpen = true),
                Account(name = "a2", balance = BigDecimal(2), isOpen = false),
                Account(name = "a3", balance = BigDecimal(3), isOpen = true)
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
}
