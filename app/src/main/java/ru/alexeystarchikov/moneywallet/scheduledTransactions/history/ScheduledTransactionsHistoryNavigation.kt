package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application.ScheduledTransactionHistoryViewModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.ScheduledTransactionsHistoryScreen

fun NavGraphBuilder.scheduledTransactionsHistoryNavigation(navController: NavController) {
    composable(
        route = "schedule-history/{scheduleId}",
        arguments = listOf(navArgument("scheduleId") {
            type = NavType.StringType
        })
    ) { backStackEntry ->
        val viewModel = hiltViewModel<ScheduledTransactionHistoryViewModel>(backStackEntry)

        ScheduledTransactionsHistoryScreen(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}