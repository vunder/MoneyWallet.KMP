package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.paging.compose.collectAsLazyPagingItems
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsScreen
import ru.alexeystarchikov.moneywallet.viewModels.TransactionsListViewModel
import java.util.UUID

@Composable
fun TransactionsListNavigation(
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
            val transactions = viewModel.transactions.collectAsLazyPagingItems()
            val localContext = LocalContext.current
            val selectedItems = remember { mutableStateListOf<UUID>() }
            var selectionMode by remember { mutableStateOf(false) }

            BackHandler(selectionMode) {
                selectedItems.clear()
                selectionMode = false
            }

            TransactionsListContent(
                transactions = transactions,
                selectedItems = selectedItems,
                onItemClick = { id ->
                    if (selectedItems.isNotEmpty()) {
                        if (selectedItems.contains(id))
                            selectedItems.remove(id)
                        else
                            selectedItems.add(id)
                    } else {
                        val transactionIntent = TransactionActivity.newIntent(localContext, id)
                        localContext.startActivity(transactionIntent)
                    }
                },
                onItemLongClick = { id ->
                    if (selectedItems.contains(id))
                        selectedItems.remove(id)
                    else
                        selectedItems.add(id)
                    selectionMode = selectedItems.isNotEmpty()
                }
            )
        }
    }
}
