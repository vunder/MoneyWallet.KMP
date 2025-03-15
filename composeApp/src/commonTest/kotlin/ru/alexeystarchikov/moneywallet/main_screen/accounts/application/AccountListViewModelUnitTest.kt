package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Account
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.uuid.Uuid

class AccountListViewModelUnitTest {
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
        accountDaoMock = mockk(relaxed = true)
        val dbMock = mockk<MoneyWalletDatabaseInternal>(relaxed = true) {
            every { accountDao } returns accountDaoMock
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        applicationPrefsAccessorMock = mockk(relaxed = true)
        transactionPrefsAccessorMock = mockk(relaxed = true)
        dashboardTotalsStorageMock = mockk(relaxed = true)
        accountUiModelFactoryMock = mockk(relaxed = true)
        dashboardTotalsStorageMock = mockk(relaxed = true)
        widgetHelperMock = mockk(relaxed = true)
        backgroundWorkerHelperMock = mockk(relaxed = true)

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