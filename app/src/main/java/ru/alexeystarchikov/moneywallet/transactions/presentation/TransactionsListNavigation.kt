package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsScreen

@Composable
fun TransactionsListNavigation(
    navController: NavHostController,
    modifier: Modifier,
    onNavigateBack: () -> Unit
) {
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = TransactionsScreen.List.route
    ) {
        composable(route = TransactionsScreen.List.route) {
            TransactionsListContent()
        }
    }
}
