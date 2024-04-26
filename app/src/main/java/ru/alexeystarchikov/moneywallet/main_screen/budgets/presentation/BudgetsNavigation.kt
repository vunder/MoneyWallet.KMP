package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetEditViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.Screen
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit.BudgetEditScreen
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list.BudgetListScreen
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import java.math.BigDecimal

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
            val budgetId =
                backStackEntry.arguments?.getString("budgetId")?.toUUID() ?: emptyGuid()
            val editViewModel = hiltViewModel<BudgetEditViewModel>(backStackEntry)
            editViewModel.setId(budgetId)

            BudgetEditScreen(
                viewModel = editViewModel,
                onLimitRequest = { navController.navigate(Screen.BudgetEditAmount.route) },
                onCategoriesClick = { navController.navigate(Screen.BudgetEditCategories.route) },
                onDateRangeClick = { navController.navigate(Screen.BudgetEditDateRange.route) },
                onProjectsClick = { navController.navigate(Screen.BudgetEditProjects.route) },
                onAccountsClick = { navController.navigate(Screen.BudgetEditAccounts.route) },
                onReceiversClick = { navController.navigate(Screen.BudgetEditReceivers.route) },
                onGoBack = { navController.popBackStack() }
            )
        }

        dialog(
            route = Screen.BudgetDelete.route + "/{budgetId}/{budgetName}",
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

            BudgetDeleteDialog(
                name = budgetName ?: "",
                onConfirm = {
                    viewModel.delete(budgetId!!)
                    navController.popBackStack()
                },
                onDismiss = { navController.popBackStack() }
            )
        }

        dialog(route = Screen.BudgetEditAmount.route) { backStackEntry ->
            val amountViewModel = hiltViewModel<AmountViewModel>()
            val budgetEditViewModel =
                hiltViewModel<BudgetEditViewModel>(navController.previousBackStackEntry!!)
            amountViewModel.setup(
                budgetEditViewModel.getLimit(),
                emptyGuid(),
                budgetEditViewModel.getLimit() <= BigDecimal.ZERO,
                NegativeSignUsage.DontCare
            )

            AmountSelectDialogContent(
                viewModel = amountViewModel,
                onDismiss = { navController.popBackStack() },
                onAmountSelected = {
                    amountViewModel.equals()
                    budgetEditViewModel.setLimit(amountViewModel.currentNumber)
                    navController.popBackStack()
                }
            )
        }

        dialog(route = Screen.BudgetEditCategories.route) { backStackEntry ->
            val budgetEditViewModel =
                hiltViewModel<BudgetEditViewModel>(navController.previousBackStackEntry!!)
        }
    }
}
