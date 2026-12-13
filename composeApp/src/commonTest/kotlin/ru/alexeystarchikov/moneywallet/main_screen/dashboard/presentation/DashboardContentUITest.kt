package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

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
import kotlin.test.Test
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class DashboardContentUITest {

    @Test
    fun rendersWithoutCrashWhenNoSchedulesAndBudgetsExist() = runComposeUiTest {
        setContent {
            DashboardContent(
                valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
                format = { it.toPlainString() },
                schedules = persistentListOf(),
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
                valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
                format = { it.toPlainString() },
                schedules = persistentListOf(ScheduleUiModel.EMPTY.copy(id = Uuid.random())),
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
                valuesState = remember { mutableStateOf(DashboardValuesState.Empty) },
                format = { it.toPlainString() },
                schedules = persistentListOf(),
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
        listOf("CHART", "CATEGORIES", "ACCOUNTS", "RECENT_OPERATIONS").forEach {
            onNodeWithTag("dashboard-placeholder-$it").assertExists()
        }
        onNodeWithTag("dashboard-column-0").assertExists()
    }
}
