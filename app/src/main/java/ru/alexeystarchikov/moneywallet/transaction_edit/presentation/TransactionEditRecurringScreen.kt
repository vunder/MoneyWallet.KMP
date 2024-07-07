package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ScheduledTransactionEditViewModel

@Composable
fun TransactionEditRecurringScreen(
    modifier: Modifier = Modifier,
    viewModel: ScheduledTransactionEditViewModel,
) {
    val date = viewModel.date.collectAsState()
    val type = viewModel.scheduleType.collectAsState()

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
    val businessDaysOnly = viewModel.businessDaysOnly.collectAsState()
    val executeAutomatically = viewModel.executeAutomatically.collectAsState()
    val generateNumber = viewModel.generateNumber.collectAsState()

    TransactionEditRecurringContent(
        modifier = modifier,
        type = type,
        onTypeChange = viewModel::setScheduleType,
        date = date,
        period = repeatPeriod,
        onPeriodChange = {
            repeatPeriod.value = it
            it.toIntOrNull()?.let { v -> viewModel.setRepeatPeriod(if (v > 0) v else null) }
        },
        dayOfWeek = remember { mutableIntStateOf(1) },
        onDayOfWeekChange = {},
        daysOfWeek = remember { mutableStateOf(listOf(1)) },
        onDaysOfWeekChange = {},
        weekOfMonth = remember { mutableIntStateOf(1) },
        onWeekOfMonthChange = {},
        repeatCount = repeatCount,
        onRepeatCountChange = {
            repeatCount.value = it
            it.toIntOrNull()?.let { v -> viewModel.setRepeatCount(if (v > 0) v else null) }
        },
        businessDays = businessDaysOnly,
        onBusinessDaysChange = viewModel::setBusinessDaysOnly,
        executeAutomatically = executeAutomatically,
        onExecuteAutomaticallyChange = viewModel::setExecuteAutomatically,
        generateNumber = generateNumber,
        onGenerateNumberChange = viewModel::setGenerateNumber
    )
}