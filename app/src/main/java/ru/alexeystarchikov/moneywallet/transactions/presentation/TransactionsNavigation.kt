package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.transactions.domain.ActionOverSelection
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsScreen
import ru.alexeystarchikov.moneywallet.viewModels.TransactionsListViewModel

@Composable
fun TransactionsNavigation(
    navController: NavHostController,
    modifier: Modifier,
    onNavigateBack: () -> Unit,
    reviewType: ReviewType
) {
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = TransactionsScreen.List.route
    ) {
        composable(route = TransactionsScreen.List.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val viewModel = hiltViewModel<TransactionsListViewModel>(entry)
            viewModel.setReviewType(reviewType)

            TransactionsListScreen(
                viewModel = viewModel,
                onNavigateBack = onNavigateBack,
                onActionOverSelection = {
                    when (it) {
                        ActionOverSelection.ChangeReceiver ->
                            navController.navigate(TransactionsScreen.ChangeReceiver.route)

                        ActionOverSelection.ChangeCategory ->
                            navController.navigate(TransactionsScreen.ChangeCategory.route)

                        ActionOverSelection.ChangeProject ->
                            navController.navigate(TransactionsScreen.ChangeProject.route)

                        ActionOverSelection.RemoveLocationData ->
                            navController.navigate(TransactionsScreen.RemoveLocationData.route)
                    }
                }
            )
        }

        dialog(route = TransactionsScreen.ChangeReceiver.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)

            ChangeReceiverDialog {
                transactionsViewModel.changeReceiverForSelected(it)
            }
        }

        dialog(route = TransactionsScreen.ChangeCategory.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)

            ChangeCategoryDialog {
                transactionsViewModel.changeCategoryForSelected(it)
            }
        }

        dialog(route = TransactionsScreen.ChangeProject.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)

            ChangeProjectDialog {
                transactionsViewModel.changeProjectForSelected(it)
            }
        }

        dialog(route = TransactionsScreen.RemoveLocationData.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)
            val selectedItems by transactionsViewModel.selectedIds.collectAsState()

            RemoveLocationDataDialog(
                count = selectedItems.size,
                onConfirm = {
                    transactionsViewModel.removeLocationForSelected()
                    navController.popBackStack()
                },
                onDismiss = { navController.popBackStack() }
            )
        }
    }
}
