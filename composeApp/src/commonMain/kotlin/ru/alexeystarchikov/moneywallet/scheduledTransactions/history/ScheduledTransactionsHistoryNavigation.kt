package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application.ScheduledTransactionHistoryViewModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.ScheduledTransactionsHistoryScreen
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes

fun NavGraphBuilder.scheduledTransactionsHistoryNavigation(navController: NavController) {
    composable<MainRoutes.ScheduleHistory> { backStackEntry ->
        val viewModel = koinViewModel<ScheduledTransactionHistoryViewModel>(viewModelStoreOwner = backStackEntry)
        val coroutineScope = rememberCoroutineScope()

        ScheduledTransactionsHistoryScreen(
            viewModel = viewModel,
            onEditTransaction = {
                coroutineScope.launch {
                    // Running on main thread
                    navController.navigate(TransactionEditRoutes.Editor.edit(it))
                }
            },
            onBack = { navController.navigateUp() }
        )
    }
}
