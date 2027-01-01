package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performTouchInput
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.schedule_postpone
import moneywallet.composeapp.generated.resources.schedule_postpone_custom
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.schedule_postpone_wrong_date_title
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextDaysRow
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextSevenDaysUiState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValuesState
import ru.alexeystarchikov.moneywallet.persistentListOf
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardAccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardAccountsUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardOperationUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.CategoriesPieUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.PaceUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardChartMode
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.WindowUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DayChartUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.PaceChart
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import kotlinx.datetime.LocalDate
import androidx.compose.ui.test.ComposeUiTest
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.CategorySliceUiModel
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.test.Test
import ru.alexeystarchikov.moneywallet.models.KpiDrillDown
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class DashboardContentUITest {

    @Test
    fun rendersWithoutCrashWhenNoSchedulesAndBudgetsExist() = runComposeUiTest {
        setContent {
            DashboardContent(
                today = currentLocalDateTime().date,
                valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
                format = { it.toPlainString() },
                nextDays = NextSevenDaysUiState.Empty,
                budgets = persistentListOf(),
                onDashboardTransactions = {},
                needAskScheduleExecution = { false },
                executeSchedule = {},
                editAndExecuteSchedule = {},
                getNextPayDate = { _, _ -> "" },
                skipSchedule = { _, _ -> },
                postponeSchedule = { _, _ -> },
                onScheduleClick = {},
                onBudgetClick = {}
            )
        }
        onNodeWithTag("schedules-title").assertDoesNotExist()
        onNodeWithTag("budgets-title").assertDoesNotExist()
    }

    @Test
    fun `should display lists when have items to show`() = runComposeUiTest {
        setContent {
            DashboardContent(
                today = currentLocalDateTime().date,
                valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
                format = { it.toPlainString() },
                nextDays = NextSevenDaysUiState(upcoming = persistentListOf(NextDaysRow(ScheduleUiModel.EMPTY.copy(id = Uuid.random()), isNearest = true))),
                budgets = persistentListOf(BudgetUiModel.Empty),
                onDashboardTransactions = {},
                needAskScheduleExecution = { false },
                executeSchedule = {},
                editAndExecuteSchedule = {},
                getNextPayDate = { _, _ -> "" },
                skipSchedule = { _, _ -> },
                postponeSchedule = { _, _ -> },
                onScheduleClick = {},
                onBudgetClick = {}
            )
        }

        onNodeWithTag("schedules-title").assertIsDisplayed()
        onNodeWithTag("budgets-title").assertIsDisplayed()
    }

    @Test
    fun `shows placeholders for widgets not built yet`() = runComposeUiTest {
        setContent {
            DashboardContent(
                today = currentLocalDateTime().date,
                valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
                format = { it.toPlainString() },
                nextDays = NextSevenDaysUiState.Empty,
                budgets = persistentListOf(),
                onDashboardTransactions = {},
                needAskScheduleExecution = { false },
                executeSchedule = {},
                editAndExecuteSchedule = {},
                getNextPayDate = { _, _ -> "" },
                skipSchedule = { _, _ -> },
                postponeSchedule = { _, _ -> },
                onScheduleClick = {},
                onBudgetClick = {}
            )
        }
        emptyList<String>().forEach {
            onNodeWithTag("dashboard-placeholder-$it").assertExists()
        }
        onNodeWithTag("dashboard-column-0").assertExists()
        onNodeWithTag("dashboard-accounts").assertDoesNotExist()
    }

    @Test
    fun `accounts widget lists accounts and routes clicks`() = runComposeUiTest {
        val cash = DashboardAccountUiModel(Uuid.random(), "Cash", AccountBalance(BigDecimal.ONE, "1 Kc"), muted = false)
        val savings = DashboardAccountUiModel(Uuid.random(), "Savings", AccountBalance(BigDecimal.TEN, "10 Kc"), muted = true)
        var clicked: Uuid? = null
        var all = 0
        setContent {
            DashboardContent(
                today = currentLocalDateTime().date,
                valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
                format = { it.toPlainString() },
                nextDays = NextSevenDaysUiState.Empty,
                budgets = persistentListOf(),
                onDashboardTransactions = {},
                needAskScheduleExecution = { false },
                executeSchedule = {},
                editAndExecuteSchedule = {},
                getNextPayDate = { _, _ -> "" },
                skipSchedule = { _, _ -> },
                postponeSchedule = { _, _ -> },
                onScheduleClick = {},
                onBudgetClick = {},
                accounts = DashboardAccountsUiState(persistentListOf(cash, savings), openCount = 2),
                onAccountClick = { clicked = it },
                onAllAccounts = { all++ }
            )
        }
        onNodeWithTag("dashboard-accounts").assertExists()
        onNodeWithText("Savings").assertExists()
        onNodeWithText("10 Kc").assertExists()
        onNodeWithTag("dashboard-placeholder-ACCOUNTS").assertDoesNotExist()
        onNodeWithTag("dashboard-account-${cash.id}").performScrollTo().performClick()
        assertEquals(cash.id, clicked)
        onNodeWithTag("dashboard-accounts-all").assertDoesNotExist()
    }

    @Test
    fun `recent operations shows transfer row and received line only across currencies`() = runComposeUiTest {
        val same = DashboardOperationUiModel(Uuid.random(), "Cash → Card", null, AccountBalance(BigDecimal.fromInt(-100), "-100 Kc"), null, isTransfer = true)
        var clickedOp: Uuid? = null
        val cross = DashboardOperationUiModel(Uuid.random(), "Cash → Euro", null, AccountBalance(BigDecimal.fromInt(-2500), "-2500 Kc"), "100 EUR", isTransfer = true)
        setContent {
            DashboardContent(
                today = currentLocalDateTime().date,
                valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
                format = { it.toPlainString() },
                nextDays = NextSevenDaysUiState.Empty,
                budgets = persistentListOf(),
                onDashboardTransactions = {},
                needAskScheduleExecution = { false },
                executeSchedule = {},
                editAndExecuteSchedule = {},
                getNextPayDate = { _, _ -> "" },
                skipSchedule = { _, _ -> },
                postponeSchedule = { _, _ -> },
                onScheduleClick = {},
                onBudgetClick = {},
                recentOperations = persistentListOf(same, cross),
                onOperationClick = { clickedOp = it }
            )
        }
        onNodeWithTag("dashboard-recent").assertExists()
        onNodeWithText("Cash → Card").assertExists()
        onNodeWithText("100 EUR").assertExists()
        onAllNodesWithTag("dashboard-operation-received", useUnmergedTree = true).assertCountEquals(1)
        onNodeWithTag("dashboard-placeholder-RECENT_OPERATIONS").assertDoesNotExist()
        onNodeWithTag("dashboard-operation-${cross.id}").performScrollTo().performClick()
        assertEquals(cross.id, clickedOp)
    }

    @Test
    fun `recent operations all button opens whole transactions list`() = runComposeUiTest {
        val op = DashboardOperationUiModel(Uuid.random(), "Cafe", null, AccountBalance(BigDecimal.fromInt(-100), "-100 Kc"), null, isTransfer = false)
        var drillDown: KpiDrillDown? = null
        setContent {
            DashboardContent(
                today = currentLocalDateTime().date,
                valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
                format = { it.toPlainString() },
                nextDays = NextSevenDaysUiState.Empty,
                budgets = persistentListOf(),
                onDashboardTransactions = { drillDown = it },
                needAskScheduleExecution = { false },
                executeSchedule = {},
                editAndExecuteSchedule = {},
                getNextPayDate = { _, _ -> "" },
                skipSchedule = { _, _ -> },
                postponeSchedule = { _, _ -> },
                onScheduleClick = {},
                onBudgetClick = {},
                recentOperations = persistentListOf(op)
            )
        }
        onNodeWithTag("dashboard-recent-all").performScrollTo().performClick()
        assertEquals(KpiDrillDown.Total, drillDown)
    }

    @Test
    fun `categories pie shows legend with shares and other`() = runComposeUiTest {
        setContent {
            DashboardContent(
                today = currentLocalDateTime().date,
                valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
                format = { it.toPlainString() },
                nextDays = NextSevenDaysUiState.Empty,
                budgets = persistentListOf(),
                onDashboardTransactions = {},
                needAskScheduleExecution = { false },
                executeSchedule = {},
                editAndExecuteSchedule = {},
                getNextPayDate = { _, _ -> "" },
                skipSchedule = { _, _ -> },
                postponeSchedule = { _, _ -> },
                onScheduleClick = {},
                onBudgetClick = {},
                categoriesPie = CategoriesPieUiState(
                    persistentListOf(CategorySliceUiModel("Food", "75", 0.75f), CategorySliceUiModel(null, "25", 0.25f)),
                    totalText = "100 Kc"
                )
            )
        }
        onNodeWithTag("dashboard-categories").assertExists()
        onNodeWithText("Food").assertExists()
        onNodeWithText("75%").assertExists()
        onNodeWithText("100 Kc").assertExists()
        onAllNodesWithTag("dashboard-category-slice").assertCountEquals(2)
        onNodeWithTag("dashboard-placeholder-CATEGORIES").assertDoesNotExist()
    }

    private fun ComposeUiTest.setPace(
        pace: PaceUiState?,
        window: WindowUiState? = null,
        mode: DashboardChartMode = DashboardChartMode.PACE,
        day: DayChartUiState? = null,
        onModeChange: (DashboardChartMode) -> Unit = {}
    ) = setContent {
        DashboardContent(
            today = currentLocalDateTime().date,
            valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
            format = { it.toPlainString() },
            nextDays = NextSevenDaysUiState.Empty,
            budgets = persistentListOf(),
            onDashboardTransactions = {},
            needAskScheduleExecution = { false },
            executeSchedule = {},
            editAndExecuteSchedule = {},
            getNextPayDate = { _, _ -> "" },
            skipSchedule = { _, _ -> },
            postponeSchedule = { _, _ -> },
            onScheduleClick = {},
            onBudgetClick = {},
            pace = pace,
            window = window,
            chartMode = mode,
            onChartModeChange = onModeChange,
            dayChart = day
        )
    }

    @Test
    fun `pace shows current total and previous amount at mark`() = runComposeUiTest {
        setPace(PaceUiState(
                    period = DashboardPeriod.MONTH,
                    currentStart = LocalDate(2026, 11, 1),
                    previousStart = LocalDate(2026, 10, 1),
                    current = persistentListOf(1f, 2f),
                    previous = persistentListOf(1f, 2f, 3f),
                    bucketCount = 30,
                    mark = PaceChart.Mark.DayOfMonth(8),
                    currentTotalText = "-7981",
                    previousAtMarkText = "-3420"
                ))
        onNodeWithTag("dashboard-pace").assertExists()
        onNodeWithText("-7981").assertExists()
        onNodeWithText("-3420", substring = true).assertExists()
        onNodeWithTag("dashboard-pace-empty").assertDoesNotExist()
        onNodeWithTag("dashboard-placeholder-CHART").assertDoesNotExist()
    }

    @Test
    fun `pace with empty current period shows only the no-operations text`() = runComposeUiTest {
        setPace(PaceUiState(
                    period = DashboardPeriod.MONTH,
                    currentStart = LocalDate(2026, 11, 1),
                    previousStart = LocalDate(2026, 10, 1),
                    current = persistentListOf(),
                    previous = persistentListOf(1f, 2f, 3f),
                    bucketCount = 30,
                    mark = PaceChart.Mark.DayOfMonth(8),
                    currentTotalText = "-7981",
                    previousAtMarkText = "-3420"
                ))
        onNodeWithTag("dashboard-pace-empty").assertExists()
        onNodeWithText("-7981").assertDoesNotExist()
    }

    private val testWindow = WindowUiState(
        period = DashboardPeriod.MONTH,
        start = LocalDate(2026, 10, 10),
        end = LocalDate(2026, 11, 8),
        bars = persistentListOf(*Array(30) { 1f }),
        currentFrom = 22,
        currentStart = LocalDate(2026, 11, 1),
        totalText = "-20530"
    )

    @Test
    fun `window mode shows window total and range`() = runComposeUiTest {
        setPace(null, testWindow, DashboardChartMode.WINDOW)
        onNodeWithTag("dashboard-window-total").assertTextEquals("-20530")
        onNodeWithText("10.10 – 8.11").assertExists()
        onNodeWithTag("dashboard-window-bars").assertExists()
        onNodeWithTag("dashboard-pace-subtitle").assertDoesNotExist()
    }

    @Test
    fun `tapping a tab requests that mode`() = runComposeUiTest {
        var chosen: DashboardChartMode? = null
        setPace(null, testWindow, DashboardChartMode.WINDOW) { chosen = it }
        onNodeWithTag("dashboard-chart-mode-PACE").performClick()
        assertEquals(DashboardChartMode.PACE, chosen)
    }

    @Test
    fun `card is hidden when the chosen view has no state`() = runComposeUiTest {
        setPace(PaceUiState(
                    period = DashboardPeriod.MONTH,
                    currentStart = LocalDate(2026, 11, 1),
                    previousStart = LocalDate(2026, 10, 1),
                    current = persistentListOf(1f),
                    previous = persistentListOf(1f),
                    bucketCount = 30,
                    mark = PaceChart.Mark.DayOfMonth(8),
                    currentTotalText = "-1",
                    previousAtMarkText = "-1"
                ), window = null, mode = DashboardChartMode.WINDOW)
        onNodeWithTag("dashboard-pace").assertDoesNotExist()
    }

    @Test
    fun `day mode shows today and average without switch`() = runComposeUiTest {
        setPace(null, day = DayChartUiState(LocalDate(2026, 11, 26), persistentListOf(*Array(14) { 1f }), 1f, "-1270", "-429"))
        onNodeWithText("-1270", substring = true).assertExists()
        onNodeWithText("-429", substring = true).assertExists()
        onNodeWithTag("dashboard-day-bars").assertExists()
        onNodeWithTag("dashboard-chart-mode-WINDOW").assertDoesNotExist()
    }

    @Test
    fun `pace is not shown without state in DAY mode`() = runComposeUiTest {
        setPace(null)
        onNodeWithTag("dashboard-pace").assertDoesNotExist()
    }

    @Test
    fun `all link shows open count when more than five`() = runComposeUiTest {
        val rows = List(5) { DashboardAccountUiModel(Uuid.random(), "a$it", AccountBalance(BigDecimal.ONE, "1"), muted = false) }
        var all = 0
        setContent {
            DashboardContent(
                today = currentLocalDateTime().date,
                valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
                format = { it.toPlainString() },
                nextDays = NextSevenDaysUiState.Empty,
                budgets = persistentListOf(),
                onDashboardTransactions = {},
                needAskScheduleExecution = { false },
                executeSchedule = {},
                editAndExecuteSchedule = {},
                getNextPayDate = { _, _ -> "" },
                skipSchedule = { _, _ -> },
                postponeSchedule = { _, _ -> },
                onScheduleClick = {},
                onBudgetClick = {},
                accounts = DashboardAccountsUiState(rows.toImmutableList(), openCount = 6),
                onAllAccounts = { all++ }
            )
        }
        onNodeWithText("(6)", substring = true).assertExists()
        onNodeWithTag("dashboard-accounts-all").performScrollTo().performClick()
        assertEquals(1, all)
    }

    @Test
    fun `postponing to the same date shows an error until it is confirmed`() = runComposeUiTest {
        val due = LocalDateTime(2026, 12, 15, 0, 0)
        val schedule = ScheduleUiModel(
            id = Uuid.random(),
            date = TransactionDate(null, "15.12", "", due),
            receiverName = "Rent"
        )
        var postponed = false
        var postpone = ""
        var customDate = ""
        var ok = ""
        var errorTitle = ""
        setContent {
            postpone = stringResource(Res.string.schedule_postpone)
            customDate = stringResource(Res.string.schedule_postpone_custom)
            ok = stringResource(Res.string.dialog_ok)
            errorTitle = stringResource(Res.string.schedule_postpone_wrong_date_title)
            DashboardContent(
                today = due.date,
                valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
                format = { it.toPlainString() },
                nextDays = NextSevenDaysUiState(upcoming = persistentListOf(NextDaysRow(schedule, isNearest = true))),
                budgets = persistentListOf(),
                onDashboardTransactions = {},
                needAskScheduleExecution = { false },
                executeSchedule = {},
                editAndExecuteSchedule = {},
                getNextPayDate = { _, _ -> "" },
                skipSchedule = { _, _ -> },
                postponeSchedule = { _, _ -> postponed = true },
                onScheduleClick = {},
                onBudgetClick = {}
            )
        }

        onNodeWithTag("dashboard-next-days-row").performScrollTo().performTouchInput { longClick() }
        onNodeWithText(postpone).performClick()
        onNodeWithText(customDate).performClick()
        onNodeWithText(ok).performClick()

        onNodeWithText(errorTitle).assertIsDisplayed()
        onNodeWithText(ok).performClick()
        onNodeWithText(errorTitle).assertDoesNotExist()
        assertEquals(false, postponed)
    }
}
