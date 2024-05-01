package ru.alexeystarchikov.moneywallet.main_screen

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountGroupListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.main_screen.application.MainViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel

@Composable
fun MainNavigation(
    navController: NavHostController,
    onGoBack: () -> Unit
) {
    NavHost(navController = navController, startDestination = "main") {
//        navigation(startDestination = "main", route = "main") {}
        composable(route = "main") {
            val mainViewModel = hiltViewModel<MainViewModel>()
            val dashboardVM = hiltViewModel<DashboardViewModel>()
            val scheduleVM = hiltViewModel<ScheduledTransactionsViewModel>()
            val budgetsVM = hiltViewModel<BudgetsViewModel>()
            val accountsVM = hiltViewModel<AccountListViewModel>()
            val accountGroupsVM = hiltViewModel<AccountGroupListViewModel>()

            MainScreen(
                viewModel = mainViewModel,
                dashboardViewModel = dashboardVM,
                scheduleViewModel = scheduleVM,
                budgetsViewModel = budgetsVM,
                accountListViewModel = accountsVM,
                accountGroupsViewModel = accountGroupsVM
            )
        }
    }
}
