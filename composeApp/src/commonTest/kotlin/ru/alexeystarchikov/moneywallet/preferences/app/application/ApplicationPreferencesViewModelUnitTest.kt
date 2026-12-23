package ru.alexeystarchikov.moneywallet.preferences.app.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verify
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
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ListDetailExperimentAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.models.Theme
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ApplicationPreferencesViewModelUnitTest {
    private lateinit var preferenceAccessorMock: ApplicationPreferenceAccessor
    private lateinit var dashboardStorageMock: DashboardTotalsStorage
    private lateinit var accountDaoMock: AccountDao
    private lateinit var budgetDaoMock: BudgetDao
    private lateinit var platformMock: Platform
    private lateinit var appServicesMock: AppServices
    private lateinit var databaseMock: IMoneyWalletDatabase
    private lateinit var listDetailExperimentMock: ListDetailExperimentAccessor

    private lateinit var sut: ApplicationPreferencesViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        preferenceAccessorMock = mock(MockMode.autofill)
        dashboardStorageMock = mock(MockMode.autofill)

        accountDaoMock = mock(MockMode.autofill)
        budgetDaoMock = mock(MockMode.autofill)
        databaseMock = mock {
            every { accountDao } returns accountDaoMock
            every { budgetDao } returns budgetDaoMock
        }

        platformMock = mock(MockMode.autofill)
        appServicesMock = mock(MockMode.autofill)
        listDetailExperimentMock = mock(MockMode.autofill)

        createSut()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** The view model takes its flows when created: call again after stubbing another flow. */
    private fun createSut() {
        sut = ApplicationPreferencesViewModel(
            preferenceAccessorMock,
            dashboardStorageMock,
            databaseMock,
            platformMock,
            appServicesMock,
            listDetailExperimentMock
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

    @Test
    fun `setApplyDateOnSelection should set preference value`() = runTest {
        listOf(false, true).forEach { value ->
            sut.setApplyDateOnSelection(value).join()

            verifySuspend { preferenceAccessorMock.setApplyDateOnSelection(value) }
        }
    }

    @Test
    fun `setListDetail should save the choice`() = runTest {
        listOf(false, true).forEach { value ->
            sut.setListDetail(value).join()

            verifySuspend { listDetailExperimentMock.setEnabled(value) }
        }
    }

    @Test
    fun `state flows should expose stored values`() = runTest {
        every { listDetailExperimentMock.enabledFlow } returns flowOf(true)
        every { preferenceAccessorMock.themeFlow } returns flowOf(Theme.Dark)
        every { preferenceAccessorMock.useDynamicColorFlow } returns flowOf(false)
        every { preferenceAccessorMock.languageFlow } returns flowOf("cs")
        every { preferenceAccessorMock.yearlyDashboardValuesMonthFlow } returns flowOf(4)
        every { preferenceAccessorMock.transactionOperationsFlow } returns
                flowOf(TransactionOperations.ChangeCategory)
        every { preferenceAccessorMock.extendedPreferencesFlow } returns flowOf(true)
        every { preferenceAccessorMock.applyDateOnSelectionFlow } returns flowOf(true)
        createSut()

        // Waits for the stored value, which differs from the initial one
        sut.listDetail.first { it }
        sut.theme.first { it == Theme.Dark }
        sut.useDynamicColor.first { !it }
        sut.language.first { it == "cs" }
        sut.yearlyValuesMonth.first { it == 4 }
        sut.transactionOperations.first { it == TransactionOperations.ChangeCategory }
        sut.extendedPreferences.first { it }
        sut.applyDateOnSelection.first { it }
    }

    @Test
    fun `sendEmailWithLogs should send environment and logs to support`() {
        every { platformMock.name } returns "Android 16"
        every { platformMock.deviceName } returns "Pixel 9"
        every { appServicesMock.getApplicationLogs() } returns "log line"

        sut.sendEmailWithLogs()

        verify {
            appServicesMock.launchEmail(
                "support@money-wallet.net",
                "#MoneyWallet ${BuildKonfig.VERSION_NAME} log info",
                matches { body ->
                    listOf("App=${BuildKonfig.VERSION_NAME}", "Android=Android 16", "Device=Pixel 9", "log line")
                        .all { it in body.lines() }
                }
            )
        }
    }

    @Test
    fun `sendEmailWithLogs should omit unknown device`() {
        every { platformMock.deviceName } returns " "

        sut.sendEmailWithLogs()

        verify { appServicesMock.launchEmail(any(), any(), matches { "Device=" !in it }) }
    }
}
