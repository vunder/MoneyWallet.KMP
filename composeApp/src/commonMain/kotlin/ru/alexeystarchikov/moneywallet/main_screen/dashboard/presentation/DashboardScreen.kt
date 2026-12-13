package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@Composable
fun DashboardScreen(
    dashboardViewModel: DashboardViewModel,
    scheduleViewModel: ScheduledTransactionsViewModel,
    budgetsViewModel: BudgetsViewModel,
    onDashboardTransactions: (ReviewType) -> Unit,
    onScheduleClick: (Uuid) -> Unit,
    onEditAndExecuteSchedule: (Uuid) -> Unit,
    onBudgetClick: (Uuid) -> Unit,
    onAccountClick: (Uuid) -> Unit,
    onAllAccounts: () -> Unit,
    onOperationClick: (Uuid) -> Unit
) {
    val budgets by budgetsViewModel.budgets.collectAsStateWithLifecycle()
    val filteredBudgets = remember(budgets) {
        val factor = BigDecimal.fromDouble(0.7)
        budgets
            .filter { it.balance.abs() > it.limit.abs() * factor }
            .toImmutableList()
    }
    val schedules by scheduleViewModel.schedules.collectAsStateWithLifecycle()
    val filteredSchedules = remember(schedules) {
        val calendar = currentLocalDateTime().date
            .plus(3, DateTimeUnit.DAY)
            .atTime(0, 0)
        schedules
            .filter { it.date.value < calendar }
            .toImmutableList()
    }
    val dashboardValues = dashboardViewModel.totalValues.collectAsStateWithLifecycle()
    val period by dashboardViewModel.period.collectAsStateWithLifecycle()
    val accounts by dashboardViewModel.accounts.collectAsStateWithLifecycle()
    val recentOperations by dashboardViewModel.recentOperations.collectAsStateWithLifecycle()
    val categoriesPie by dashboardViewModel.categoriesPie.collectAsStateWithLifecycle()
    val pace by dashboardViewModel.pace.collectAsStateWithLifecycle()
    val window by dashboardViewModel.window.collectAsStateWithLifecycle()
    val chartMode by dashboardViewModel.chartMode.collectAsStateWithLifecycle()
    val dayChart by dashboardViewModel.dayChart.collectAsStateWithLifecycle()

    DashboardContent(
        valuesState = dashboardValues,
        format = remember { dashboardViewModel::format },
        schedules = filteredSchedules,
        budgets = filteredBudgets,
        onDashboardTransactions = onDashboardTransactions,
        period = period,
        onPeriodChange = dashboardViewModel::setPeriod,
        needAskScheduleExecution = scheduleViewModel::needAskScheduleExecution,
        executeSchedule = scheduleViewModel::execute,
        editAndExecuteSchedule = onEditAndExecuteSchedule,
        getNextPayDate = scheduleViewModel::getNextPayDate,
        skipSchedule = scheduleViewModel::skip,
        postponeSchedule = scheduleViewModel::postpone,
        onBudgetClick = onBudgetClick,
        onScheduleClick = onScheduleClick,
        accounts = accounts,
        recentOperations = recentOperations,
        onOperationClick = onOperationClick,
        categoriesPie = categoriesPie,
        pace = pace,
        window = window,
        chartMode = chartMode,
        onChartModeChange = dashboardViewModel::setChartMode,
        dayChart = dayChart,
        onAccountClick = onAccountClick,
        onAllAccounts = onAllAccounts
    )

    // ON_START, not first composition: iOS resumes the app without recomposing, so the day may have changed
    LifecycleStartEffect(Unit) {
        Log.d("DashboardScreen", "DashboardScreen LifecycleStartEffect->triggerDate")
        dashboardViewModel.triggerDate()
        onStopOrDispose {}
    }
}
