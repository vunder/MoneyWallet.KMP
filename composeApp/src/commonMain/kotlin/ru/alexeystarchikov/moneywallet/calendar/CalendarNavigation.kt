package ru.alexeystarchikov.moneywallet.calendar

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import ru.alexeystarchikov.moneywallet.calendar.application.CalendarViewModel
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarFilter
import ru.alexeystarchikov.moneywallet.calendar.presentation.CalendarScreen
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.rememberScheduleActions
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes

fun EntryProviderScope<NavKey>.calendarNavigation(navigator: AppNavigator) {
    entry<MainRoutes.Calendar> { route ->
        val viewModel = koinViewModel<CalendarViewModel> {
            parametersOf(CalendarFilter(isDoneShown = !route.onlyPlanned))
        }
        val scheduleViewModel = koinViewModel<ScheduledTransactionsViewModel>()

        CalendarScreen(
            viewModel = viewModel,
            scheduleActions = rememberScheduleActions(
                onEditSchedule = { navigator.navigate(TransactionEditRoutes.Editor.editSchedule(it)) },
                onEditAndExecuteSchedule = {
                    navigator.navigate(TransactionEditRoutes.Editor.editAndExecuteSchedule(it))
                },
                onDuplicateSchedule = { navigator.navigate(TransactionEditRoutes.Editor.duplicateSchedule(it)) },
                onScheduleHistory = { navigator.navigate(MainRoutes.ScheduleHistory(it.asString())) },
                needAskScheduleExecution = scheduleViewModel::needAskScheduleExecution,
                executeSchedule = scheduleViewModel::execute,
                getNextPayDate = scheduleViewModel::getNextPayDate,
                skipSchedule = scheduleViewModel::skip,
                postponeSchedule = scheduleViewModel::postpone,
                deleteSchedule = scheduleViewModel::delete
            ),
            onAddTransaction = { navigator.navigate(TransactionEditRoutes.Editor.atDate(it)) },
            onEditTransaction = { navigator.navigate(TransactionEditRoutes.Editor.edit(it)) },
            onGoBack = { navigator.navigateUp() }
        )
    }
}
