package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyViewModel
import ru.alexeystarchikov.moneywallet.currencies.Screen
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyListViewModel
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.toUUID

@Composable
fun CurrenciesNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController
) {
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = Screen.CurrenciesScreen.route
    ) {
        composable(route = Screen.CurrenciesScreen.route) {
            val viewModel = hiltViewModel<CurrencyListViewModel>()
            CurrencyListScreen(viewModel) {
                navController.navigate(Screen.CurrencyEditScreen.withArgs(it.asString()))
            }
        }

        composable(
            route = Screen.CurrencyEditScreen.route + "/{currencyId}",
            arguments = listOf(
                navArgument("currencyId") {
                    type = NavType.StringType
                    defaultValue = null
                    nullable = true
                }
            )
        ) { backStackEntry ->
            val currencyId =
                backStackEntry.arguments?.getString("currencyId")?.toUUID() ?: emptyGuid()
            val viewModel = hiltViewModel<CurrencyViewModel>()
            viewModel.setCurrencyId(currencyId)

            CurrencyEditScreen(
                viewModel = viewModel,
                onGoBack = { navController.popBackStack() }
            )
        }
    }
}
