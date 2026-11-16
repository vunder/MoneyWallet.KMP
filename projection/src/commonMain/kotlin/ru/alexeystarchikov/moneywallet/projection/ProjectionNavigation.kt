package ru.alexeystarchikov.moneywallet.projection

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator
import ru.alexeystarchikov.moneywallet.projection.application.AccountProjectionViewModel
import ru.alexeystarchikov.moneywallet.projection.application.ProjectionViewModel
import ru.alexeystarchikov.moneywallet.projection.presentation.AccountProjectionScreen
import ru.alexeystarchikov.moneywallet.projection.presentation.ProjectionScreen
import kotlin.uuid.Uuid

fun NavGraphBuilder.projectionNavigation(navigator: AppNavigator) {
    composable<Routes.Projection> {
        val viewModel = koinViewModel<ProjectionViewModel>()
        ProjectionScreen(
            viewModel = viewModel,
            onGoBack = { navigator.navigateUp() }
        )
    }
}

fun AppNavigator.navigateToProjection() =
    navigate(Routes.Projection)

fun NavGraphBuilder.accountProjectionNavigation(navigator: AppNavigator) {
    composable<Routes.AccountProjection> { backStackEntry ->
        val route = backStackEntry.toRoute<Routes.AccountProjection>()
        val viewModel =
            koinViewModel<AccountProjectionViewModel>(viewModelStoreOwner = backStackEntry)
        viewModel.setAccountId(route.accountId.toUUID())

        AccountProjectionScreen(
            viewModel = viewModel,
            onGoBack = { navigator.navigateUp() }
        )
    }
}

fun AppNavigator.navigateToAccountProjection(accountId: Uuid) =
    navigate(Routes.AccountProjection(accountId))
