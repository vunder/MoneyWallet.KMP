package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.models.ReviewType
import java.math.BigDecimal
import java.util.Calendar
import java.util.Locale
import java.util.UUID

@Composable
fun DashboardScreen(
    dashboardViewModel: DashboardViewModel,
    scheduleViewModel: ScheduledTransactionsViewModel,
    budgetsViewModel: BudgetsViewModel,
    onDashboardTransactions: (ReviewType) -> Unit,
    onAddTransaction: () -> Unit,
    onScheduleClick: (UUID) -> Unit,
    onEditAndExecuteSchedule: (UUID) -> Unit,
    onBudgetClick: (UUID) -> Unit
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
        val calendar =
            Calendar.getInstance(Locale.getDefault()).apply { resetTime() }
        calendar.add(Calendar.DATE, 3)
        schedules
            .filter { it.date.value < calendar.time }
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
