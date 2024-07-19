package ru.alexeystarchikov.moneywallet.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import ru.alexeystarchikov.moneywallet.map.presentation.MapViewScreen

fun NavGraphBuilder.mapViewNavigation(navController: NavController) {
    composable(route = "map-view") {
        MapViewScreen(
            modifier = Modifier.fillMaxSize(),
            onGoBack = { navController.navigateUp() }
        )
    }
}