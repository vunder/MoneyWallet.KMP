package ru.alexeystarchikov.moneywallet.calendar

import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.calendar.application.CalendarViewModel
import ru.alexeystarchikov.moneywallet.calendar.presentation.CalendarScreen
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import java.math.BigDecimal

fun NavGraphBuilder.calendarNavigation(navController: NavController) {
    composable(route = "calendar") {
        val viewModel = hiltViewModel<CalendarViewModel>()
        val localContent = LocalContext.current

        CalendarScreen(
            viewModel = viewModel,
            onAddTransaction = {
                localContent.startActivity(
                    TransactionActivity.newIntent(localContent, it, BigDecimal.ZERO, null)
                )
            },
            onEditTransaction = { navController.navigate(TransactionEditScreen.EditorScreen.edit(it)) },
            onEditScheduledTransaction = {
                localContent.startActivity(TransactionActivity.newScheduledIntent(localContent, it))
            }
        )
    }
}