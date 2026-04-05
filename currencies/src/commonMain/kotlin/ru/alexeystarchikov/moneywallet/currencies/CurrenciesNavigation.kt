package ru.alexeystarchikov.moneywallet.currencies

import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import androidx.navigation.toRoute
import kotlinx.coroutines.launch
import org.koin.compose.module.rememberKoinModules
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyListViewModel
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyViewModel
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyRoutes
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrencyEditScreen
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrencyListScreen
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID

@OptIn(KoinExperimentalAPI::class)
fun NavGraphBuilder.currenciesNavigation(navController: NavController) {
    navigation<CurrencyRoutes.Root>(startDestination = CurrencyRoutes.List::class) {
        composable<CurrencyRoutes.List> { backStackEntry ->
            rememberKoinModules(
                unloadOnForgotten = true,
                modules = { listOf(currenciesModule) }
            )
            val viewModel =
                koinViewModel<CurrencyListViewModel>(viewModelStoreOwner = backStackEntry)

            CurrencyListScreen(
                viewModel = viewModel,
                onCurrencyEdit = {
                    navController.navigate(CurrencyRoutes.Details(it.asString()))
                },
                onGoBack = { navController.navigateUp() }
            )
        }

        composable<CurrencyRoutes.Details> { backStackEntry ->
            val route = backStackEntry.toRoute<CurrencyRoutes.Details>()
            val currencyViewModel = koinViewModel<CurrencyViewModel>()
            currencyViewModel.setCurrencyId(route.currencyId.toUUID())
            val coroutineScope = rememberCoroutineScope()

            CurrencyEditScreen(
                viewModel = currencyViewModel,
                onGoBack = { coroutineScope.launch { navController.navigateUp() } }
            )
        }
    }
}

fun NavController.navigateToCurrencies() = this.navigate(CurrencyRoutes.Root)
