package ru.alexeystarchikov.moneywallet.main_screen

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable

@Composable
fun MainNavigation(
    navController: NavHostController,
    onGoBack: () -> Unit
) {
    NavHost(navController = navController, startDestination = "main") {
//        navigation(startDestination = "main", route = "main") {}
        composable(route = "main") {
            MainScreen(
                navController = navController,
                builder = this@NavHost,
                onGoBack = onGoBack
            )
        }
    }
}
