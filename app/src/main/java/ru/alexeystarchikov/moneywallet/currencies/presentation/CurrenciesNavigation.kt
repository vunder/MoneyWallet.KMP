package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import ru.alexeystarchikov.moneywallet.currencies.CurrencyViewModel
import ru.alexeystarchikov.moneywallet.currencies.Screen
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.toUUID

@Composable
fun CurrenciesNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController,
    startDestination: String
) {
    val snackbarHostState = remember { SnackbarHostState() }

    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = startDestination
    ) {
        composable(route = Screen.CurrenciesScreen.route) {
            CurrenciesScreen(
                navController = navController,
                snackbarHostState = snackbarHostState
            )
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
                snackbarHostState = snackbarHostState,
                onGoBack = { navController.popBackStack() }
            )
        }
    }
}
