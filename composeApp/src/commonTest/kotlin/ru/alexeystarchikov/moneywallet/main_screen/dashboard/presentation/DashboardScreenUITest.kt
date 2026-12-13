package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ConfirmationsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdueCalculator
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardChartMode
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class DashboardScreenUITest {

    @Test
    fun rendersWithoutCrashWhenNoAccountsExist() = runComposeUiTest {
        setDashboard(today = { LocalDate(2026, 6, 21) }, savedStateHandle = SavedStateHandle())
    }

    @Test
    fun returningToForegroundOnNextDayRefreshesDate() = runComposeUiTest {
        var today = LocalDate(2026, 6, 21)
        val savedState = SavedStateHandle()
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this)
        }
        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        setDashboard(today = { today }, savedStateHandle = savedState, lifecycleOwner = owner)
        waitForIdle()
        assertEquals("21.06.2026", savedState.get<String>("Date"))

        runOnIdle { owner.lifecycle.currentState = Lifecycle.State.CREATED }
        today = LocalDate(2026, 6, 22)
        runOnIdle { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        waitForIdle()

        assertEquals("22.06.2026", savedState.get<String>("Date"))
    }

    private fun ComposeUiTest.setDashboard(
        today: () -> LocalDate,
        savedStateHandle: SavedStateHandle,
        lifecycleOwner: LifecycleOwner? = null,
    ) {
        val currency = Currency(id = Uuid.random(), name = "US Dollar", isoCode = "USD", isMain = true)
        val accountDaoMock = mock<AccountDao>(MockMode.autofill) {
            every { all } returns MutableStateFlow(emptyList())
        }
        val scheduledTransactionDaoMock = mock<ScheduledTransactionDao>(MockMode.autofill) {
            every { getScheduleDetails() } returns flowOf(emptyList())
        }
        val currencyRateDaoMock = mock<CurrencyRateDao> {
            every { latestRates() } returns flowOf(emptyList())
        }
        val budgetDaoMock = mock<BudgetDao> {
            every { allObservable } returns flowOf(emptyList())
        }
        val currencyRepoMock = mock<CurrencyRepository> {
            every { mainCurrency } returns MutableStateFlow(currency)
            every { observeAll } returns MutableStateFlow(listOf(currency))
        }
        val transactionDaoMock = mock<TransactionDao>(MockMode.autofill) {
            every { getTransactionsDetailsList(any()) } returns flowOf(emptyList())
            every { getCategoryAmounts(any()) } returns flowOf(emptyList())
            every { getDayAmounts(any()) } returns flowOf(emptyList())
        }
        val categoryDaoMock = mock<CategoryDao>(MockMode.autofill) {
            every { all } returns flowOf(emptyList())
        }
        val dbMock = mock<IMoneyWalletDatabase> {
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { currencyRepo } returns currencyRepoMock
            every { scheduledTransactionDao } returns scheduledTransactionDaoMock
            every { currencyRateDao } returns currencyRateDaoMock
            every { budgetDao } returns budgetDaoMock
            every { transactionDao } returns transactionDaoMock
            every { categoryDao } returns categoryDaoMock
        }
        // autofill for unstubbed flows; directly-assigned flows that autofill nulls are stubbed explicitly
        val txPrefsMock = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
            every { transactionTemplateFieldsFlow } returns flowOf(TransactionTemplateFields(0))
            every { dateFormatFlow } returns flowOf("dd/MM/yyyy")
            every { preserveDecimalsFlow } returns flowOf(false)
        }
        val appPrefsMock = mock<ApplicationPreferenceAccessor>(MockMode.autofill) {
            every { dashboardPeriodFlow } returns flowOf(DashboardPeriod.MONTH)
            every { dashboardChartModeFlow } returns flowOf(DashboardChartMode.PACE)
            every { accountsOrderFlow } returns flowOf(emptyList())
            // used in DashboardViewModel.init combine and updateValues(); autofill returns null for Flow<Int>
            every { yearlyDashboardValuesMonthFlow } returns flowOf(1)
            every { budgetsOrderFlow } returns flowOf(emptyList())
        }
        val platformMock = mock<Platform>(MockMode.autofill) {
            every { getShortMonthNames() } returns (1..12).map { it.toString() }
        }
        val timeServiceMock = mock<TimeService> {
            every { getLocalDate() } calls { today() }
        }
        val dashboardStorageMock = mock<DashboardTotalsStorage>(MockMode.autofill) {
            every { data } returns flowOf(null)
        }

        val dashboardVm = DashboardViewModel(
            database = dbMock,
            savedStateHandle = savedStateHandle,
            appPreferenceAccessor = appPrefsMock,
            dashboardStorage = dashboardStorageMock,
            platform = platformMock,
            transactionPreferences = txPrefsMock,
            timeService = timeServiceMock
        )
        val scheduleVm = ScheduledTransactionsViewModel(
            database = dbMock,
            confirmationsPreferenceAccessor = mock<ConfirmationsPreferenceAccessor>(MockMode.autofill) {
                // collected directly in init block; autofill returns null for Flow<Boolean>
                every { scheduledTransactionExecutionFlow } returns flowOf(false)
            },
            transactionPrefsAccessor = txPrefsMock,
            memoProcessor = mock(MockMode.autofill),
            overdueCalculator = mock(MockMode.autofill),
            timeService = timeServiceMock,
            platform = platformMock
        )
        val budgetsVm = BudgetsViewModel(
            database = dbMock,
            preferenceAccessor = appPrefsMock,
            platform = platformMock,
            transactionPreferences = txPrefsMock
        )

        setContent {
            CompositionLocalProvider(
                LocalSnackbarHostState provides SnackbarHostState(),
                LocalLifecycleOwner provides (lifecycleOwner ?: LocalLifecycleOwner.current)
            ) {
                DashboardScreen(
                    dashboardViewModel = dashboardVm,
                    scheduleViewModel = scheduleVm,
                    budgetsViewModel = budgetsVm,
                    onDashboardTransactions = {},
                    onScheduleClick = {},
                    onEditAndExecuteSchedule = {},
                    onBudgetClick = {},
                    onAccountClick = {},
                    onAllAccounts = {},
                    onAllBudgets = {},
                    onOperationClick = {}
                )
            }
        }
    }
}
