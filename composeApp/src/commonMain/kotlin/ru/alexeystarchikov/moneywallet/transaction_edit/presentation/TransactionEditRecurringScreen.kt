package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ScheduledTransactionEditViewModel

@Composable
fun TransactionEditRecurringScreen(
    modifier: Modifier = Modifier,
    viewModel: ScheduledTransactionEditViewModel,
) {
    val date = viewModel.date.collectAsState()
    val type = viewModel.scheduleType.collectAsState(ScheduleType.Once)

    val repeatCount = remember(type) { mutableStateOf("") }
    LaunchedEffect(Unit) {
        snapshotFlow { viewModel.repeatCount.value }.collect { a ->
            repeatCount.value = a?.toString() ?: ""
        }
    }
    val repeatPeriod = remember(type) { mutableStateOf("") }
    LaunchedEffect(Unit) {
        snapshotFlow { viewModel.repeatPeriod.value }.collect { a ->
            repeatPeriod.value = a?.toString() ?: ""
        }
    }
    val daysOfWeek = viewModel.daysOfWeek.collectAsState(initial = persistentListOf())
    val dayOfWeek = viewModel.dayOfWeek.collectAsState(initial = 0)
    val weekOfMonth = viewModel.weekOfMonth.collectAsState(initial = 0)
    val businessDaysOnly = viewModel.businessDaysOnly.collectAsState()
    val executeAutomatically = viewModel.executeAutomatically.collectAsState()
    val generateNumber = viewModel.generateNumber.collectAsState()
    val firstDayOfWeek = remember { currentPlatform.firstDayOfWeek }
    val weekDays = remember { currentPlatform.getWeekNames().toImmutableList() }

    TransactionEditRecurringContent(
        modifier = modifier.padding(16.dp),
        type = type,
        onTypeChange = viewModel::setScheduleType,
        date = date,
        period = repeatPeriod,
        onPeriodChange = {
            repeatPeriod.value = it
            it.toIntOrNull()?.let { v -> viewModel.setRepeatPeriod(v) }
        },
        firstDayOfWeek = firstDayOfWeek,
        weekDays = weekDays,
        dayOfWeek = dayOfWeek,
        onDayOfWeekChange = viewModel::setDayOfWeek,
        daysOfWeek = daysOfWeek,
        onDaysOfWeekChange = viewModel::setDaysOfWeek,
        weekOfMonth = weekOfMonth,
        onWeekOfMonthChange = viewModel::setWeekOfMonth,
        repeatCount = repeatCount,
        onRepeatCountChange = {
            repeatCount.value = it
            it.toIntOrNull()?.let { v -> viewModel.setRepeatCount(v) }
        },
        businessDays = businessDaysOnly,
        onBusinessDaysChange = viewModel::setBusinessDaysOnly,
        executeAutomatically = executeAutomatically,
        onExecuteAutomaticallyChange = viewModel::setExecuteAutomatically,
        generateNumber = generateNumber,
        onGenerateNumberChange = viewModel::setGenerateNumber
    )
}
