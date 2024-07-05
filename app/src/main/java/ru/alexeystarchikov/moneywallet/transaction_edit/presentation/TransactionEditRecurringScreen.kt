package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ScheduledTransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1

@Composable
fun TransactionEditRecurringScreen(
    modifier: Modifier = Modifier,
    viewModel: ScheduledTransactionEditViewModel,
) {
    TransactionEditRecurringScreen(
        modifier = modifier,
        type=,
        onTypeChange = ,
        date = ,
        period = ,
        onPeriodChange = ,
        dayOfWeek = ,
        onDayOfWeekChange = ,
        daysOfWeek = ,
        onDaysOfWeekChange = ,
        weekOfMonth = ,
        onWeekOfMonthChange = ,
        repeatCount = ,
        onRepeatCountChange = ,
        businessDays =,
        onBusinessDaysChange = ,
        executeAutomatically = ,
        onExecuteAutomaticallyChange = ,
        generateNumber = ,
        onGenerateNumberChange =
    )
}