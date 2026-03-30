package ru.alexeystarchikov.moneywallet.projection

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import org.koin.compose.module.rememberKoinModules
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.projection.application.AccountProjectionViewModel
import ru.alexeystarchikov.moneywallet.projection.application.ProjectionViewModel
import ru.alexeystarchikov.moneywallet.projection.presentation.AccountProjectionScreen
import ru.alexeystarchikov.moneywallet.projection.presentation.ProjectionScreen
import kotlin.uuid.Uuid

@OptIn(KoinExperimentalAPI::class)
fun NavGraphBuilder.projectionNavigation(navController: NavController) {
    composable<Routes.Projection> {
        rememberKoinModules(
            unloadOnForgotten = true,
            modules = { listOf(projectionModule) }
        )
        val viewModel = koinViewModel<ProjectionViewModel>()
        ProjectionScreen(
            viewModel = viewModel,
            onGoBack = { navController.navigateUp() }
        )
    }
}

fun NavController.navigateToProjection() =
    navigate(Routes.Projection)

@OptIn(KoinExperimentalAPI::class)
fun NavGraphBuilder.accountProjectionNavigation(navController: NavController) {
    composable<Routes.AccountProjection> { backStackEntry ->
        rememberKoinModules(
            unloadOnForgotten = true,
            modules = { listOf(accountProjectionModule) }
        )

        val route = backStackEntry.toRoute<Routes.AccountProjection>()
        val viewModel =
            koinViewModel<AccountProjectionViewModel>(viewModelStoreOwner = backStackEntry)
        viewModel.setAccountId(route.accountId.toUUID())

        AccountProjectionScreen(
            viewModel = viewModel,
            onGoBack = { navController.navigateUp() }
        )
    }
}

fun NavController.navigateToAccountProjection(accountId: Uuid) =
    navigate(Routes.AccountProjection(accountId))
