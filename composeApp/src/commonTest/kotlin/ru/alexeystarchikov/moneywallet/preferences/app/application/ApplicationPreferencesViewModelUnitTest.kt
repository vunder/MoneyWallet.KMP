package ru.alexeystarchikov.moneywallet.preferences.app.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.models.Theme
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ApplicationPreferencesViewModelUnitTest {
    private lateinit var preferenceAccessorMock: ApplicationPreferenceAccessor
    private lateinit var dashboardStorageMock: DashboardTotalsStorage
    private lateinit var accountDaoMock: AccountDao
    private lateinit var budgetDaoMock: BudgetDao
    private lateinit var platformMock: Platform
    private lateinit var appServicesMock: AppServices

    private lateinit var sut: ApplicationPreferencesViewModel

    @BeforeTest
    fun setup() {
        preferenceAccessorMock = mock(MockMode.autofill)
        dashboardStorageMock = mock(MockMode.autofill)

        accountDaoMock = mock(MockMode.autofill)
        budgetDaoMock = mock(MockMode.autofill)
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { accountDao } returns accountDaoMock
            every { budgetDao } returns budgetDaoMock
        }

        platformMock = mock(MockMode.autofill)
        appServicesMock = mock(MockMode.autofill)

        sut = ApplicationPreferencesViewModel(
            preferenceAccessorMock,
            dashboardStorageMock,
            databaseMock,
            platformMock,
            appServicesMock,
            mock(MockMode.autofill)
        )
    }

    @Test
    fun `setTheme should set preference value`() = runTest {
        Theme.entries.forEach { value ->
            sut.setTheme(value).join()

            verifySuspend { preferenceAccessorMock.setTheme(value) }
        }
    }

    @Test
    fun `setTheme should not restart app`() = runTest {
        sut.setTheme(Theme.System).join()

        verifySuspend(VerifyMode.not) { appServicesMock.restartApp() }
    }

    @Test
    fun `setUseDynamicColor should set preference value`() = runTest {
        listOf(false, true).forEach { value ->
            sut.setUseDynamicColor(value).join()

            verifySuspend { preferenceAccessorMock.setUseDynamicColor(value) }
        }
    }

    @Test
    fun `setUseDynamicColor should not restart app`() = runTest {
        sut.setUseDynamicColor(true).join()

        verifySuspend(VerifyMode.not) { appServicesMock.restartApp() }
    }

    @Test
    fun `setLanguage should set preference value`() = runTest {
        sut.setLanguage("foo").join()

        verifySuspend { preferenceAccessorMock.setLanguage("foo") }
    }

    @Test
    fun `setLanguage should restart app`() = runTest {
        sut.setLanguage("").join()

        verifySuspend { appServicesMock.restartApp() }
    }

    @Test
    fun `setYearlyValues should set preference value`() = runTest {
        listOf(false, true).forEach { value ->
            sut.setYearlyValues(value).join()

            verifySuspend { preferenceAccessorMock.setYearlyDashboardValues(value) }
        }
    }

    @Test
    fun `setTransactionOperations should set preference value`() = runTest {
        sut.setTransactionOperations(TransactionOperations.ChangeCategory).join()

        verifySuspend { preferenceAccessorMock.setTransactionOperations(TransactionOperations.ChangeCategory) }
    }

    @Test
    fun `setYearlyValuesMonth should set preference value`() = runTest {
        sut.setYearlyValuesMonth(42).join()

        verifySuspend { preferenceAccessorMock.setYearlyDashboardValuesMonth(42) }
    }

    @Test
    fun `setExtendedPreferences should set preference value`() = runTest {
        listOf(false, true).forEach { value ->
            sut.setExtendedPreferences(value).join()

            verifySuspend { preferenceAccessorMock.setExtendedPreferences(value) }
        }
    }

    @Test
    fun `resetDashboard should reset totals and budgets`() = runTest {
        sut.resetDashboard().join()

        verifySuspend {
            dashboardStorageMock.reset()
            budgetDaoMock.resetBudgetsBalance()
        }
    }

    @Test
    fun `resetAccountsBalance should update account's balance`() = runTest {
        sut.resetAccountsBalance().join()

        verifySuspend { accountDaoMock.updateAccountsBalance() }
    }

    @Test
    fun `hasDynamicColorsSupport should have value from AppServices_hasDynamicColors`() = runTest {
        listOf(false, true).forEach { value ->
            every { appServicesMock.hasDynamicColors } returns value

            assertEquals(value, sut.hasDynamicColorsSupport)
        }
    }
}
