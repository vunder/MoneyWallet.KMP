package ru.alexeystarchikov.moneywallet.currencies

import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navigation
import androidx.savedstate.read
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyListViewModel
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyViewModel
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrencyEditScreen
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrencyListScreen
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUuidOrNull

fun NavGraphBuilder.currenciesNavigation(navController: NavController) {
    navigation(route = "currencies", startDestination = Screen.CurrenciesScreen.route) {
        composable(route = Screen.CurrenciesScreen.route) { backStackEntry ->
            val viewModel =
                koinViewModel<CurrencyListViewModel>(viewModelStoreOwner = backStackEntry)

            CurrencyListScreen(
                viewModel = viewModel,
                onCurrencyEdit = {
                    navController.navigate(Screen.CurrencyEditScreen.withArgs(it.asString()))
                },
                onGoBack = { navController.navigateUp() }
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
                backStackEntry.arguments?.read { getUuidOrNull("currencyId") } ?: emptyGuid()
            val currencyViewModel = koinViewModel<CurrencyViewModel>()
            currencyViewModel.setCurrencyId(currencyId)
            val coroutineScope = rememberCoroutineScope()

            CurrencyEditScreen(
                viewModel = currencyViewModel,
                onGoBack = { coroutineScope.launch { navController.navigateUp() } }
            )
        }
    }
}