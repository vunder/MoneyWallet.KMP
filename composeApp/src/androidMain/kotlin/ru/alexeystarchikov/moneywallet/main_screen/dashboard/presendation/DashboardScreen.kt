package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.toImmutableList
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Composable
fun DashboardScreen(
    dashboardViewModel: DashboardViewModel,
    scheduleViewModel: ScheduledTransactionsViewModel,
    budgetsViewModel: BudgetsViewModel,
    onDashboardTransactions: (ReviewType) -> Unit,
    onAddTransaction: () -> Unit,
    onScheduleClick: (Uuid) -> Unit,
    onEditAndExecuteSchedule: (Uuid) -> Unit,
    onBudgetClick: (Uuid) -> Unit
) {
    val budgets by budgetsViewModel.budgets.collectAsState()
    val filteredBudgets = remember(budgets) {
        val factor = BigDecimal.valueOf(0.7)
        budgets
            .filter { it.balance.abs() > it.limit.abs() * factor }
            .toImmutableList()
    }
    val schedules by scheduleViewModel.schedules.collectAsState()
    val filteredSchedules = remember(schedules) {
        val calendar = currentLocalDateTime().date
            .plus(3, DateTimeUnit.DAY)
            .atTime(0, 0)
        schedules
            .filter { it.date.value < calendar }
            .toImmutableList()
    }
    val dashboardValues = dashboardViewModel.totalValues.collectAsState()

    DashboardContent(
        valuesState = dashboardValues,
        schedules = filteredSchedules,
        budgets = filteredBudgets,
        hasNoAccounts = dashboardViewModel::noAccounts,
        onDashboardTransactions = onDashboardTransactions,
        onAddTransaction = onAddTransaction,
        needAskScheduleExecution = scheduleViewModel::needAskScheduleExecution,
        executeSchedule = scheduleViewModel::execute,
        editAndExecuteSchedule = onEditAndExecuteSchedule,
        skipSchedule = scheduleViewModel::skip,
        postponeSchedule = scheduleViewModel::postpone,
        onBudgetClick = onBudgetClick,
        onScheduleClick = onScheduleClick
    )

    LaunchedEffect(Unit) {
        Log.d("", "DashboardScreen LaunchedEffect->triggerDate")
        dashboardViewModel.triggerDate()
    }
}
