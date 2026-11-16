package ru.alexeystarchikov.moneywallet.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.map.application.MapViewModel
import ru.alexeystarchikov.moneywallet.map.presentation.TransactionsOnMapScreen
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes

fun NavGraphBuilder.mapViewNavigation(navigator: AppNavigator) {
    composable<MainRoutes.MapView> { backStackEntry ->
        val viewModel = koinViewModel<MapViewModel>(viewModelStoreOwner = backStackEntry)

        TransactionsOnMapScreen(
            modifier = Modifier.fillMaxSize(),
            viewModel = viewModel,
            onMarkerClick = { navigator.navigate(TransactionEditRoutes.Editor.edit(it)) },
            onGoBack = { navigator.navigateUp() }
        )
    }
}
