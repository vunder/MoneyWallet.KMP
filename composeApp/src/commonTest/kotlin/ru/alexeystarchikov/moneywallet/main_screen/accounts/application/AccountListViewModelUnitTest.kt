package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import com.ionspin.kotlin.bignum.decimal.BigDecimal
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
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var dashboardTotalsStorageMock: DashboardTotalsStorage
    private lateinit var accountUiModelFactoryMock: AccountUiModelFactory
    private lateinit var widgetHelperMock: WidgetHelper
    private lateinit var backgroundWorkerHelperMock: BackgroundWorkerHelper

    private lateinit var sut: AccountListViewModel

    @BeforeTest
    fun setup() {
        _all = MutableSharedFlow(replay = 1)
        accountDaoMock = mockk<AccountDao>(relaxed = true) {
            every { all } returns _all
        }

        val dbMock = mockk<MoneyWalletDatabaseInternal>(relaxed = true) {
            every { accountDao } returns accountDaoMock
            every { currencyDao } returns mockk(relaxed = true) {
                every { observeAll() } returns flowOf(listOf(Currency(isMain = true)))
            }
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        _showAccountGroupsFlow = MutableStateFlow(false)
        _showClosedAccountsFlow = MutableStateFlow(true)
        applicationPrefsAccessorMock = mockk<ApplicationPreferenceAccessor>(relaxed = true) {
            every { showAccountGroupsFlow } returns _showAccountGroupsFlow
            every { showClosedAccountsFlow } returns _showClosedAccountsFlow
            every { accountsOrderFlow } returns flowOf(emptyList())
        }

        _preserveDecimalsFlow = MutableStateFlow(false)
        transactionPrefsAccessorMock = mockk<TransactionPreferenceAccessor> {
            every { preserveDecimalsFlow } returns _preserveDecimalsFlow
        }

        dashboardTotalsStorageMock = mockk<DashboardTotalsStorage>(relaxed = true)
        widgetHelperMock = mockk(relaxed = true)
        backgroundWorkerHelperMock = mockk(relaxed = true)

        accountUiModelFactoryMock = mockk<AccountUiModelFactory> {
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
            applicationPrefsAccessorMock,
            transactionPrefsAccessorMock,
            dashboardTotalsStorageMock,
            accountUiModelFactoryMock,
            widgetHelperMock,
            backgroundWorkerHelperMock
        )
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

        val accounts = sut.accounts.first()

        assertEquals(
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
                Account(name = "a1", balance = BigDecimal.fromInt(1), isOpen = true),
                Account(name = "a2", balance = BigDecimal.fromInt(2), isOpen = false),
                Account(name = "a3", balance = BigDecimal.fromInt(3), isOpen = true)
            )
        )

        val accounts = sut.accounts.first()

        assertEquals(
            3,
            accounts.size,
            "Have all accounts"
        )
    }

    @Test
    fun accountsFetch_shouldReturnOnlyOpenAccounts_whenNotShowClosed() = runTest(
        UnconfinedTestDispatcher()
    ) {
        _showClosedAccountsFlow.update { false }
        _all.emit(
            listOf(
                Account(name = "a1", balance = BigDecimal.fromInt(1), isOpen = true),
                Account(name = "a2", balance = BigDecimal.fromInt(2), isOpen = false),
                Account(name = "a3", balance = BigDecimal.fromInt(3), isOpen = true)
            )
        )
        _showClosedAccountsFlow.update { false }

        val accounts = sut.accounts.first()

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

    @Test
    fun `deleteAccount should remove account`() = runTest {
        val account = Account()
        every { accountDaoMock.getLive(any<Uuid>()) } returns flowOf(account)

        sut.deleteAccount(emptyGuid()).join()

        coVerify { accountDaoMock.remove(account) }
    }

    @Test
    fun `deleteAccount should call runDatabaseMaintenance`() = runTest {
        every { accountDaoMock.getLive(any<Uuid>()) } returns flowOf(Account())

        sut.deleteAccount(emptyGuid()).join()

        coVerify { backgroundWorkerHelperMock.runDatabaseMaintenance(true) }
    }

    @Test
    fun `deleteAccount should call reset dashboard storage`() = runTest {
        every { accountDaoMock.getLive(any<Uuid>()) } returns flowOf(Account())

        sut.deleteAccount(emptyGuid()).join()

        coVerify { dashboardTotalsStorageMock.reset() }
    }

    @Test
    fun `deleteAccount should update all widgets`() = runTest {
        every { accountDaoMock.getLive(any<Uuid>()) } returns flowOf(Account())

        sut.deleteAccount(emptyGuid()).join()

        coVerify { widgetHelperMock.updateAllWidgets(false) }
    }

    @Test
    fun `deleteAccount should not call service when no account`() = runTest {
        every { accountDaoMock.getLive(any<Uuid>()) } returns flowOf(null)

        sut.deleteAccount(emptyGuid()).join()

        coVerify(exactly = 0) {
            accountDaoMock.remove(any<Account>())
            accountDaoMock.updateAccountsBalance()
            widgetHelperMock.updateAllAccountWidgets()
            backgroundWorkerHelperMock.runDatabaseMaintenance(any<Boolean>())
            dashboardTotalsStorageMock.reset()
            widgetHelperMock.updateAllWidgets(any<Boolean>())
        }
    }
}
