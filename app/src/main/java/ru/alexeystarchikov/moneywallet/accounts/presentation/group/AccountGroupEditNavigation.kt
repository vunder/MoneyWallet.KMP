package ru.alexeystarchikov.moneywallet.accounts.presentation.group

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsScreen
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountGroupScreen
import ru.alexeystarchikov.moneywallet.accounts.groups.AccountGroupEditViewModel
import java.util.UUID

@Composable
fun AccountGroupEditNavigation(
    modifier: Modifier = Modifier,
    groupId: UUID,
    navController: NavHostController,
    onGoBack: () -> Unit
) {
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = AccountGroupScreen.GroupEdit.route
    ) {
        composable(route = AccountGroupScreen.GroupEdit.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountGroupScreen.GroupEdit.route) }
            val viewModel = hiltViewModel<AccountGroupEditViewModel>(entry)
            viewModel.setGroupId(groupId)

            AccountGroupEditScreen(
                viewModel = viewModel,
                onAddAccount = { navController.navigate(AccountGroupScreen.AddAccount.route) },
                onGoBack = onGoBack
            )
        }

        dialog(route = AccountGroupScreen.AddAccount.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountGroupScreen.GroupEdit.route) }
            val groupEditViewModel = hiltViewModel<AccountGroupEditViewModel>(entry)
        }

        dialog(route = AccountGroupScreen.DeleteAccount.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountGroupScreen.GroupEdit.route) }
            val groupEditViewModel = hiltViewModel<AccountGroupEditViewModel>(entry)
        }
    }
}
