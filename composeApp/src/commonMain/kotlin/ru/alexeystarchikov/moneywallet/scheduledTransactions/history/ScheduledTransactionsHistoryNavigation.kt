package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application.ScheduledTransactionHistoryViewModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.ScheduledTransactionsHistoryScreen
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes

fun EntryProviderScope<NavKey>.scheduledTransactionsHistoryNavigation(navigator: AppNavigator) {
    entry<MainRoutes.ScheduleHistory> {
        val viewModel = koinViewModel<ScheduledTransactionHistoryViewModel>()
        val coroutineScope = rememberCoroutineScope()

        ScheduledTransactionsHistoryScreen(
            viewModel = viewModel,
            onEditTransaction = {
                coroutineScope.launch {
                    // Running on main thread
                    navigator.navigate(TransactionEditRoutes.Editor.edit(it))
                }
            },
            onBack = { navigator.navigateUp() }
        )
    }
}
