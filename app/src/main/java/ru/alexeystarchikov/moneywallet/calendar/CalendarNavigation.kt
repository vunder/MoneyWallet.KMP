package ru.alexeystarchikov.moneywallet.calendar

import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import ru.alexeystarchikov.moneywallet.calendar.application.CalendarViewModel
import ru.alexeystarchikov.moneywallet.calendar.presentation.CalendarScreen
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen

fun NavGraphBuilder.calendarNavigation(navController: NavController) {
    composable(route = "calendar") {
        val viewModel = hiltViewModel<CalendarViewModel>()
        val localContent = LocalContext.current

        CalendarScreen(
            viewModel = viewModel,
            onAddTransaction = {
                navController.navigate(TransactionEditScreen.EditorScreen.atDate(it))
            },
            onEditTransaction = { navController.navigate(TransactionEditScreen.EditorScreen.edit(it)) },
            onEditScheduledTransaction = {
                navController.navigate(TransactionEditScreen.EditorScreen.editSchedule(it))
            }
        )
    }
}