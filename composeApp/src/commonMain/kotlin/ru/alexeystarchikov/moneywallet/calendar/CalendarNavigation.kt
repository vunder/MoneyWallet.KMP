package ru.alexeystarchikov.moneywallet.calendar

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.calendar.application.CalendarViewModel
import ru.alexeystarchikov.moneywallet.calendar.presentation.CalendarScreen
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes

fun NavGraphBuilder.calendarNavigation(navigator: AppNavigator) {
    composable<MainRoutes.Calendar> {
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
