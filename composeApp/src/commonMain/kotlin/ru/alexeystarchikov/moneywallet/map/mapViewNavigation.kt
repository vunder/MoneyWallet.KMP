package ru.alexeystarchikov.moneywallet.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.map.application.MapViewModel
import ru.alexeystarchikov.moneywallet.map.presentation.MapViewScreen
import ru.alexeystarchikov.moneywallet.map.presentation.TransactionsOnMapScreen
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen

fun NavGraphBuilder.mapViewNavigation(navController: NavController) {
    composable(route = "map-view") { backStackEntry ->
        val viewModel = koinViewModel<MapViewModel>(viewModelStoreOwner = backStackEntry)

//        MapViewScreen(
        TransactionsOnMapScreen(
            modifier = Modifier.fillMaxSize(),
            viewModel = viewModel,
            onMarkerClick = { navController.navigate(TransactionEditScreen.EditorScreen.edit(it)) },
            onGoBack = { navController.navigateUp() }
        )
    }
}