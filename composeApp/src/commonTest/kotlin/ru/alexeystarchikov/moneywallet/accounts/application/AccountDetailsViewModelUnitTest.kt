package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.answering.sequentiallyRepeat
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.services.notifications.models.SqlTableNotification
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsUseCasesFactory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class AccountDetailsViewModelUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var accountUiModelFactoryMock: AccountUiModelFactory
    private lateinit var dashboardTotalsStorageMock: DashboardTotalsStorage
    private lateinit var useCasesFactoryMock: TransactionsUseCasesFactory
    private lateinit var getAccountInterestInfoUseCaseMock: GetAccountInterestInfoUseCase
    private lateinit var widgetHelperMock: WidgetHelper
    private lateinit var backgroundWorkerHelperMock: BackgroundWorkerHelper
    private lateinit var platformMock: Platform

    private lateinit var sut: AccountDetailsViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        savedStateHandleMock = SavedStateHandle()
        accountDaoMock = mock(MockMode.autofill)
        currencyDaoMock = mock {
            every { observeAll() } returns flowOf(listOf(Currency.UNKNOWN))
        }
        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { accountDao } returns accountDaoMock
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
        }

        applicationPrefsAccessorMock = mock(MockMode.autofill)
        transactionPrefsAccessorMock = mock(MockMode.autofill)
        accountUiModelFactoryMock = mock(MockMode.autofill)
        dashboardTotalsStorageMock = mock(MockMode.autofill)
        useCasesFactoryMock = mock(MockMode.autofill)
        getAccountInterestInfoUseCaseMock = mock(MockMode.autofill)
        widgetHelperMock = mock(MockMode.autofill)
        backgroundWorkerHelperMock = mock(MockMode.autofill)
        platformMock = mock {
            every { shortDateFormat } returns "dd.MM"
        }

        sut = AccountDetailsViewModel(
            databaseMock,
            savedStateHandleMock,
            transactionPrefsAccessorMock,
            applicationPrefsAccessorMock,
            accountUiModelFactoryMock,
            useCasesFactoryMock,
            dashboardTotalsStorageMock,
            getAccountInterestInfoUseCaseMock,
            widgetHelperMock,
            backgroundWorkerHelperMock,
            platformMock,
            mock<CrashLogger>(MockMode.autofill)
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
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

        verifySuspend { backgroundWorkerHelperMock.runDatabaseMaintenance(false) }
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
    fun `deleteAccount should not make calls when no account`() = runTest {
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

    @Test
    fun `setSearchPattern should set search value`() {
        sut.setSearchPattern("123 321")

        assertEquals("123 321", savedStateHandleMock["search"])
    }

    @Test
    fun `setFilter should set filter value`() {
        TransactionFilterModeEnum.entries.forEach { value ->
            sut.setFilter(value)

            assertEquals(value.name, savedStateHandleMock["filter"])
        }
    }

    @Test
    fun `clearFilter should set filter value to None`() {
        savedStateHandleMock["filter"] = TransactionFilterModeEnum.ExcludeTransfers.name

        sut.clearFilter()

        assertEquals(TransactionFilterModeEnum.None.name, savedStateHandleMock["filter"])
    }

    @Test
    fun `clearSelectedIds should set selected_ids with empty list`() {
        savedStateHandleMock["selected_ids"] = listOf("1", "2")

        sut.clearSelectedIds()

        assertIs<List<String>>(savedStateHandleMock["selected_ids"])
        assertEquals(0, savedStateHandleMock.get<List<String>>("selected_ids")?.size)
    }

    @Test
    fun `filter should be none by default`() = runTest {
        assertEquals(TransactionFilterModeEnum.None, sut.filter.first())
    }

    @Test
    fun `hasFilter should be false by default`() {
        assertFalse(sut.hasFilter)
    }

    @Test
    fun `hasFilter should be true after setting specific filter type`() {
        TransactionFilterModeEnum.entries.filter { it != TransactionFilterModeEnum.None }
            .forEach { value ->
                sut.setFilter(value)

                assertTrue(sut.hasFilter)
            }
    }

    @Test
    fun `triggerSelected should add new item to selected_ids`() {
        savedStateHandleMock["selected_ids"] = listOf("1", "a")
        val id = Uuid.new()

        sut.triggerSelected(id)

        assertContentEquals(listOf("1", "a", id.asString()), savedStateHandleMock["selected_ids"])
    }

    @Test
    fun `triggerSelected should remove existing item from selected_ids`() {
        val id = Uuid.new()
        savedStateHandleMock["selected_ids"] = listOf("1", id.asString(), "a")

        sut.triggerSelected(id)

        assertContentEquals(listOf("1", "a"), savedStateHandleMock["selected_ids"])
    }

    @Test
    fun `selectedIds should return identifiers from selected_ids`() = runTest {
        val id1 = Uuid.new()
        val id2 = Uuid.new()
        savedStateHandleMock["selected_ids"] = listOf(id1.asString(), id2.asString())

        assertContentEquals(listOf(id1, id2), sut.selectedIds.first())
    }

    @Test
    fun `accountFlow should be re-triggered on SqlTableNotification with 'Account'`() = runTest {
        val accountId = Uuid.random()
        savedStateHandleMock["accountId"] = accountId.asString()
        every { accountDaoMock.getLive(any()) } returns flowOf(Account(accountId, "Some account"))
        every { currencyDaoMock.observeAll() } returns flowOf(listOf(Currency.UNKNOWN))
        everySuspend { accountDaoMock.getBalance(any()) } returns BigDecimal.zero()
        everySuspend {
            accountUiModelFactoryMock.create(
                any(),
                any()
            )
        } sequentiallyRepeat {
            calls { (account: Account, currency: Currency) ->
                AccountUiModel.GenericAccountUiModel(
                    account.id,
                    account.name,
                    account.type,
                    balance = AccountBalance(BigDecimal.zero(), "1"),
                    currencyCode = currency.isoCode
                )
            }
            calls { (account: Account, currency: Currency) ->
                AccountUiModel.GenericAccountUiModel(
                    account.id,
                    account.name,
                    account.type,
                    balance = AccountBalance(BigDecimal.zero(), "2"),
                    currencyCode = currency.isoCode
                )
            }
        }

        sut.accountFlow.test {
            val item = awaitItem()
            if (item.balance.text == AccountUiModel.EMPTY.balance.text)
                skipItems(1)
//            skipItems(2)
            GlobalBus.post(SqlTableNotification("Account"))
            val account = awaitItem()
            assertEquals("2", account.balance.text)
        }
    }
}
