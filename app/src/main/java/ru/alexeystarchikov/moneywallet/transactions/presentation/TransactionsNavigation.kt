package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import ru.alexeystarchikov.moneywallet.models.ReviewType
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

            TransactionsListScreen(viewModel = viewModel, onNavigateBack = onNavigateBack)
        }

        dialog(route = TransactionsScreen.ChangeReceiver.route) {

        }
    }
}
