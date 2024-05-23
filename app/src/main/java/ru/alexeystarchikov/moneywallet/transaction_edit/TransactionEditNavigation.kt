package ru.alexeystarchikov.moneywallet.transaction_edit

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen

fun NavGraphBuilder.transactionEditNavigation(
    navController: NavHostController
) {
    dialog(
        route = TransactionEditScreen.AccountSelectScreen.route + "?accountId={accountId}",
        arguments = listOf(
            navArgument("accountId") {
                type = NavType.StringType
                nullable = true
            })
    ) {
        val accountListViewModel = hiltViewModel<AccountListViewModel>()
        val accounts by accountListViewModel.accounts.collectAsState()

        AccountSelectDialogContent(accounts = accounts) {
            /// TODO: Set transaction's account
            accountListViewModel.setAccountId(it.id)
            navController.popBackStack()
        }
    }
}