package ru.alexeystarchikov.moneywallet.budgets.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import ru.alexeystarchikov.moneywallet.budgets.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.budgets.domain.Screen
import ru.alexeystarchikov.moneywallet.budgets.presentation.list.BudgetListScreen
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID

@Composable
fun BudgetsNavigation(
    modifier: Modifier,
    navController: NavHostController,
    viewModel: BudgetsViewModel,
    onNavigateBack: () -> Unit
) {
    NavHost(
        navController = navController,
        modifier = modifier,
        startDestination = Screen.BudgetsList.route
    ) {
        composable(route = Screen.BudgetsList.route) { backStackEntry ->
            BudgetListScreen(
                viewModel = viewModel,
                onDetails = { navController.navigate(Screen.BudgetDetails.details(it)) },
                onAdd = { navController.navigate(Screen.BudgetEdit.route) },
                onEdit = { navController.navigate(Screen.BudgetEdit.edit(it)) },
                onDelete = { id, name ->
                    navController.navigate(Screen.BudgetDelete.delete(id, name))
                },
                onNavigateBack = onNavigateBack
            )
        }

        composable(
            route = Screen.BudgetDetails.route + "/{budgetId}",
            arguments = listOf(navArgument("budgetId") { type = NavType.StringType })
        ) { backStackEntry ->
//            val budgetId =
//                backStackEntry.arguments?.getString("budgetId")?.toUUID() ?: emptyGuid()
        }

        composable(route = Screen.BudgetEdit.route + "?budgetId={budgetId}") { backStackEntry ->
//            val budgetId =
//                backStackEntry.arguments?.getString("budgetId")?.toUUID() ?: emptyGuid()
        }


        dialog(
            route = Screen.BudgetDetails.route + "/{budgetId}/{budgetName}",
            arguments = listOf(
                navArgument("budgetId") { type = NavType.StringType },
                navArgument("budgetName") { type = NavType.StringType },
            )
        ) { backStackEntry ->
            val budgetId = backStackEntry.arguments?.getString("budgetId")?.toUUID()
            val budgetName = backStackEntry.arguments?.getString("budgetName")
            if (budgetId == null || budgetId.isEmpty()) {
                CrashesHelper.logError(
                    Throwable("budgetId is null or empty, $budgetName"),
                    "Navigation.budget-delete"
                )
                navController.popBackStack()
            }

            BudgetDeleteDialogContent(
                name = budgetName ?: "",
                onConfirm = {
                    viewModel.delete(budgetId!!)
                    navController.popBackStack()
                },
                onDismiss = { navController.popBackStack() }
            )
        }
    }
}
