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
import dev.mokkery.matcher.matches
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
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountInterestParameters
import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.services.notifications.models.SqlTableNotification
import ru.alexeystarchikov.moneywallet.transactions.application.ChangeCategoryUseCase
import ru.alexeystarchikov.moneywallet.transactions.application.ChangeProjectUseCase
import ru.alexeystarchikov.moneywallet.transactions.application.ChangeReceiverUseCase
import ru.alexeystarchikov.moneywallet.transactions.application.ChangeTagsUseCase
import ru.alexeystarchikov.moneywallet.transactions.application.ConfirmTransactionsUseCase
import ru.alexeystarchikov.moneywallet.transactions.application.DeleteTransactionsUseCase
import ru.alexeystarchikov.moneywallet.transactions.application.RemoveLocationUseCase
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
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var tagDaoMock: TagDao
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
    private lateinit var databaseMock: IMoneyWalletDatabase

    private lateinit var sut: AccountDetailsViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        savedStateHandleMock = SavedStateHandle()
        accountDaoMock = mock(MockMode.autofill)
        currencyDaoMock = mock {
            every { observeAll() } returns flowOf(listOf(Currency.UNKNOWN))
        }
        transactionDaoMock = mock(MockMode.autofill) {
            everySuspend { getSplits(any()) } returns emptyList()
        }
        tagDaoMock = mock(MockMode.autofill) {
            everySuspend { getTags(any()) } returns emptyList()
        }
        databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { accountDao } returns accountDaoMock
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
            every { transactionDao } returns transactionDaoMock
            every { tagDao } returns tagDaoMock
            every { categoryDao } returns mock(MockMode.autofill) {
                every { getFlow(any<Uuid>()) } returns flowOf(null)
            }
            every { receiverDao } returns mock(MockMode.autofill) {
                everySuspend { get(any<Uuid>()) } returns Receiver("receiver")
            }
            every { projectDao } returns mock(MockMode.autofill) {
                everySuspend { get(any<Uuid>()) } returns null
            }
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
        }

        applicationPrefsAccessorMock = mock(MockMode.autofill)
        transactionPrefsAccessorMock = mock(MockMode.autofill) {
            every { preserveDecimalsFlow } returns flowOf(false)
        }
        accountUiModelFactoryMock = mock(MockMode.autofill)
        dashboardTotalsStorageMock = mock(MockMode.autofill)
        useCasesFactoryMock = mock<TransactionsUseCasesFactory>(MockMode.autofill) {
            every { getChangeReceiverUseCase() } returns ChangeReceiverUseCase(databaseMock)
            every { getChangeCategoryUseCase() } returns ChangeCategoryUseCase(databaseMock)
            every { getChangeProjectUseCase() } returns ChangeProjectUseCase(databaseMock)
            every { getChangeTagsUseCase() } returns ChangeTagsUseCase(databaseMock)
            every { getConfirmTransactionsUseCase() } returns ConfirmTransactionsUseCase(databaseMock)
            every { getDeleteTransactionsUseCase() } returns DeleteTransactionsUseCase(databaseMock)
            every { getRemoveLocationUseCase() } returns RemoveLocationUseCase(databaseMock)
        }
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
    fun `resetFilterAndSearch should clear both filter and search`() {
        savedStateHandleMock["filter"] = TransactionFilterModeEnum.ExcludeTransfers.name
        savedStateHandleMock["search"] = "coffee"

        sut.resetFilterAndSearch()

        assertEquals(TransactionFilterModeEnum.None.name, savedStateHandleMock["filter"])
        assertEquals("", savedStateHandleMock["search"])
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

    private val transactionId = Uuid.new()
    private val accountId = Uuid.new()

    private fun selectTransaction() {
        savedStateHandleMock["selected_ids"] = listOf(transactionId.asString())
    }

    private fun stubTransaction() {
        everySuspend { transactionDaoMock.get(transactionId) } returns Transaction(
            id = transactionId,
            accountId = accountId,
            amount = BigDecimal.zero(),
            isConfirmed = false,
            date = currentLocalDateTime()
        )
    }

    @Test
    fun `changeReceiverForSelected should set receiver on selected transaction and clear selection`() = runTest {
        val receiverId = Uuid.new()
        selectTransaction()
        stubTransaction()

        sut.changeReceiverForSelected(receiverId).join()

        verifySuspend { transactionDaoMock.update(matches<Transaction> { it.id == transactionId && it.receiverId == receiverId }) }
        assertEquals(emptyList(), savedStateHandleMock.get<List<String>>("selected_ids"))
    }

    @Test
    fun `clearReceiverForSelected should unset receiver on selected transaction`() = runTest {
        selectTransaction()
        stubTransaction()

        sut.clearReceiverForSelected().join()

        verifySuspend { transactionDaoMock.update(matches<Transaction> { it.id == transactionId && it.receiverId == null }) }
    }

    @Test
    fun `changeCategoryForSelected should set category on selected transaction`() = runTest {
        val categoryId = Uuid.new()
        selectTransaction()
        stubTransaction()

        sut.changeCategoryForSelected(categoryId).join()

        verifySuspend { transactionDaoMock.update(matches<Transaction> { it.id == transactionId && it.categoryId == categoryId }) }
    }

    @Test
    fun `changeProjectForSelected should set project on selected transaction`() = runTest {
        val projectId = Uuid.new()
        selectTransaction()
        stubTransaction()

        sut.changeProjectForSelected(projectId).join()

        verifySuspend { transactionDaoMock.update(matches<Transaction> { it.id == transactionId && it.projectId == projectId }) }
    }

    @Test
    fun `clearProjectForSelected should unset project on selected transaction`() = runTest {
        selectTransaction()
        stubTransaction()

        sut.clearProjectForSelected().join()

        verifySuspend { transactionDaoMock.update(matches<Transaction> { it.id == transactionId && it.projectId == null }) }
    }

    @Test
    fun `maskSelectedAsConfirmed should confirm selected transaction`() = runTest {
        selectTransaction()
        stubTransaction()

        sut.maskSelectedAsConfirmed().join()

        verifySuspend { transactionDaoMock.update(matches<Transaction> { it.id == transactionId && it.isConfirmed }) }
    }

    @Test
    fun `deleteSelected should remove selected transaction and update widgets`() = runTest {
        selectTransaction()
        stubTransaction()

        sut.deleteSelected().join()

        verifySuspend { transactionDaoMock.remove(matches<Transaction> { it.id == transactionId }) }
        verifySuspend { widgetHelperMock.updateAllWidgets(any()) }
        assertEquals(emptyList(), savedStateHandleMock.get<List<String>>("selected_ids"))
    }

    @Test
    fun `matchBalanceTo should add transaction with difference and update account balance`() = runTest {
        val account = Account(id = accountId, balance = BigDecimal.fromInt(10))

        sut.matchBalanceTo(account, BigDecimal.fromInt(5), "fix").join()

        verifySuspend { accountDaoMock.update(matches<Account> { it.balance == BigDecimal.fromInt(15) }) }
        verifySuspend {
            transactionDaoMock.add(matches<Transaction> {
                it.accountId == accountId && it.amount == BigDecimal.fromInt(5) && it.memo == "fix"
            })
        }
    }

    @Test
    fun `getInterestInfo should pass use case result to callback`() = runTest {
        val params = AccountInterestParameters(
            day = 5,
            lastDayOfMonth = false,
            hour = 8,
            minute = 0
        )
        everySuspend { getAccountInterestInfoUseCaseMock(accountId) } returns params
        var received: AccountInterestParameters? = null

        sut.getInterestInfo(accountId) { received = it }.join()

        assertEquals(params, received)
    }

    @Test
    fun `filterPanelText should be empty when no filters are applied`() = runTest {
        savedStateHandleMock["accountId"] = accountId.asString()

        assertEquals("" to 0, sut.filterPanelText.first())
    }
}
