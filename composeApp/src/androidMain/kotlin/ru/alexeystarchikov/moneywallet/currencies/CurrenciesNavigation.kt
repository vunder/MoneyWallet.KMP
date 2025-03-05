package ru.alexeystarchikov.moneywallet.currencies

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navigation
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyListViewModel
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyViewModel
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrencyEditScreen
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrencyListScreen
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
fun NavGraphBuilder.currenciesNavigation(navController: NavController) {
    navigation(route = "currencies", startDestination = Screen.CurrenciesScreen.route) {
        composable(route = Screen.CurrenciesScreen.route) { backStackEntry ->
            val viewModel = koinViewModel<CurrencyListViewModel>(viewModelStoreOwner = backStackEntry)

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
                backStackEntry.arguments?.getString("currencyId")?.toUUID() ?: emptyGuid()
            val currencyViewModel = koinViewModel<CurrencyViewModel>()
            currencyViewModel.setCurrencyId(currencyId)

            CurrencyEditScreen(
                viewModel = currencyViewModel,
                onGoBack = { navController.navigateUp() }
            )
        }
    }
}