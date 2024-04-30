package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navigation

@Composable
fun MainScreenNavigation(
    navController: NavHostController,
    builder: NavGraphBuilder
) {
    builder.navigation(route = "main0", startDestination = "main-dashboard") {
        composable(route = "main-dashboard") {
            Text("dashboard")
        }

        composable(route = "main-accounts") {
            Text("accounts")
        }

        composable(route = "main-schedule") {
            Text("schedule")
        }

        composable(route = "main-budgets") {
            Text("budgets")
        }
    }
}
