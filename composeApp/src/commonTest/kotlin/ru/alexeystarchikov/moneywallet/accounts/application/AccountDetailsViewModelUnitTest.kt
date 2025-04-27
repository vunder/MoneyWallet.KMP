package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.SavedStateHandle
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsUseCasesFactory
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class AccountDetailsViewModelUnitTest {
    private lateinit var accountDaoMock: AccountDao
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
        savedStateHandleMock = SavedStateHandle()
        accountDaoMock = mock(MockMode.autofill)
        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { accountDao } returns accountDaoMock
            every { currencyRepo } returns mock<CurrencyRepository>(MockMode.autofill) {
                every { observeAll } returns flowOf(listOf(Currency.UNKNOWN))
            }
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
            platformMock
        )
    }

    @Test
    fun `deleteAccount should remove account`() = runTest {
        val account = Account()
        every { accountDaoMock.getLive(any<Uuid>()) } returns flowOf(account)

        sut.deleteAccount(emptyGuid()).join()

        verifySuspend { accountDaoMock.remove(account) }
    }

    @Test
    fun `deleteAccount should call runDatabaseMaintenance`() = runTest {
        every { accountDaoMock.getLive(any<Uuid>()) } returns flowOf(Account())

        sut.deleteAccount(emptyGuid()).join()

        verifySuspend { backgroundWorkerHelperMock.runDatabaseMaintenance(false) }
    }

    @Test
    fun `deleteAccount should call reset dashboard storage`() = runTest {
        every { accountDaoMock.getLive(any<Uuid>()) } returns flowOf(Account())

        sut.deleteAccount(emptyGuid()).join()

        verifySuspend { dashboardTotalsStorageMock.reset() }
    }

    @Test
    fun `deleteAccount should update all widgets`() = runTest {
        every { accountDaoMock.getLive(any<Uuid>()) } returns flowOf(Account())

        sut.deleteAccount(emptyGuid()).join()

        verifySuspend { widgetHelperMock.updateAllWidgets(false) }
    }

    @Test
    fun `deleteAccount should not make calls when no account`() = runTest {
        every { accountDaoMock.getLive(any<Uuid>()) } returns flowOf(null)

        sut.deleteAccount(emptyGuid()).join()

        verifySuspend(VerifyMode.exactly(0)) {
            accountDaoMock.remove(any<Account>())
            accountDaoMock.updateAccountsBalance()
            widgetHelperMock.updateAllAccountWidgets()
            backgroundWorkerHelperMock.runDatabaseMaintenance(any<Boolean>())
            dashboardTotalsStorageMock.reset()
            widgetHelperMock.updateAllWidgets(any<Boolean>())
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
}