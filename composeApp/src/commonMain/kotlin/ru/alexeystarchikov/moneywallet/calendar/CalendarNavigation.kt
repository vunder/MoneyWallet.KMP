package ru.alexeystarchikov.moneywallet.calendar

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.calendar.application.CalendarViewModel
import ru.alexeystarchikov.moneywallet.calendar.presentation.CalendarScreen
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes

fun EntryProviderScope<NavKey>.calendarNavigation(navigator: AppNavigator) {
    entry<MainRoutes.Calendar> {
        val viewModel = koinViewModel<CalendarViewModel>()

        CalendarScreen(
            viewModel = viewModel,
            onAddTransaction = {
                navigator.navigate(TransactionEditRoutes.Editor.atDate(it))
            },
            onEditTransaction = { navigator.navigate(TransactionEditRoutes.Editor.edit(it)) },
            onEditScheduledTransaction = {
                navigator.navigate(TransactionEditRoutes.Editor.editSchedule(it))
            },
            onGoBack = { navigator.navigateUp() }
        )
    }
}
