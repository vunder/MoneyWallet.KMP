package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application.ScheduledTransactionHistoryViewModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.ScheduledTransactionsHistoryScreen
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen

fun NavGraphBuilder.scheduledTransactionsHistoryNavigation(navController: NavController) {
    composable(
        route = "schedule-history/{scheduleId}",
        arguments = listOf(navArgument("scheduleId") {
            type = NavType.StringType
        })
    ) { backStackEntry ->
        val viewModel = koinViewModel<ScheduledTransactionHistoryViewModel>(viewModelStoreOwner = backStackEntry)
        val coroutineScope = rememberCoroutineScope()

        ScheduledTransactionsHistoryScreen(
            viewModel = viewModel,
            onEditTransaction = {
                coroutineScope.launch {
                    // Running on main thread
                    navController.navigate(TransactionEditScreen.EditorScreen.edit(it))
                }
            },
            onBack = { navController.navigateUp() }
        )
    }
}