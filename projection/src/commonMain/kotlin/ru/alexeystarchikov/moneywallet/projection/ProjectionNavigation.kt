package ru.alexeystarchikov.moneywallet.projection

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import org.koin.compose.module.rememberKoinModules
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import ru.alexeystarchikov.moneywallet.projection.application.ProjectionViewModel
import ru.alexeystarchikov.moneywallet.projection.presentation.ProjectionScreen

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
