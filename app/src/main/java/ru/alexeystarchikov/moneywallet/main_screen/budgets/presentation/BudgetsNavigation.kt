package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.AccountSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.CategoriesSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.ProjectsSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.ReceiversSelectDialog
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetEditViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.Screen
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details.BudgetDetailsScreen
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit.BudgetEditScreen
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit.BudgetRangeSelector
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list.BudgetListScreen
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import ru.alexeystarchikov.moneywallet.viewModels.BudgetDetailsViewModel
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
//        composable(route = Screen.BudgetsList.route) {
//            BudgetListScreen(
//                viewModel = viewModel,
//                onDetails = { navController.navigate(Screen.BudgetDetails.details(it)) },
//                onAdd = { navController.navigate(Screen.BudgetEdit.route) },
//                onEdit = { navController.navigate(Screen.BudgetEdit.edit(it)) },
//                onDelete = { id, name ->
//                    navController.navigate(Screen.BudgetDelete.delete(id, name))
//                },
//                onNavigateBack = onNavigateBack
//            )
//        }

        composable(
            route = Screen.BudgetDetails.route + "/{budgetId}",
            arguments = listOf(navArgument("budgetId") { type = NavType.StringType })
        ) { backStackEntry ->
            val budgetId = remember(backStackEntry) {
                backStackEntry.arguments?.getString("budgetId")?.toUUID() ?: emptyGuid()
            }
            val budgetDetailsViewModel = hiltViewModel<BudgetDetailsViewModel>(backStackEntry)
            budgetDetailsViewModel.setBudgetId(budgetId)
            val localContext = LocalContext.current

            BudgetDetailsScreen(
                viewModel = budgetDetailsViewModel,
                onEdit = { navController.navigate(Screen.BudgetEdit.edit(budgetId)) },
                onTransactionClick = {
                    localContext.startActivity(TransactionActivity.newIntent(localContext, it))
                },
                onGoBack = { navController.popBackStack() }
            )
        }

        composable(route = Screen.BudgetEdit.route + "?budgetId={budgetId}") { backStackEntry ->
            val budgetId = backStackEntry.arguments?.getString("budgetId")?.toUUID() ?: emptyGuid()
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

        dialog(route = Screen.BudgetEditAmount.route) {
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

        dialog(route = Screen.BudgetEditDateRange.route) {
            val budgetEditViewModel =
                hiltViewModel<BudgetEditViewModel>(navController.previousBackStackEntry!!)
            val type by budgetEditViewModel.type.collectAsState()
            val start by budgetEditViewModel.dateStart.collectAsState()
            val end by budgetEditViewModel.dateEnd.collectAsState()

            BudgetRangeSelector(
                type = type, start = start,
                end = end,
                onDismiss = { navController.popBackStack() },
                onConfirm = { s, e ->
                    budgetEditViewModel.setDateRange(s, e)
                    navController.popBackStack()
                }
            )
        }

        dialog(route = Screen.BudgetEditCategories.route) {
            val budgetEditViewModel =
                hiltViewModel<BudgetEditViewModel>(navController.previousBackStackEntry!!)
            val categories by budgetEditViewModel.sourceCategories.collectAsState(initial = emptyList())
            val selectedCategories = remember { budgetEditViewModel.getSelectedCategories() }

            CategoriesSelectDialog(
                title = stringResource(id = R.string.budget_categories),
                categories = categories,
                selected = selectedCategories,
                canHasEmptyCategory = false,
                includeEmptyCategory = false,
                onDismiss = { navController.popBackStack() },
                onConfirm = {
                    budgetEditViewModel.setSelectedCategories(it.first?.toList() ?: emptyList())
                    navController.popBackStack()
                }
            )
        }

        dialog(route = Screen.BudgetEditProjects.route) {
            val budgetEditViewModel =
                hiltViewModel<BudgetEditViewModel>(navController.previousBackStackEntry!!)
            val projects by budgetEditViewModel.sourceProjects.collectAsState(initial = emptyList())
            val nullProject = remember { budgetEditViewModel.getNullProject() }
            val selectedProjects = remember { budgetEditViewModel.getSelectedProjects() }

            ProjectsSelectDialog(
                title = stringResource(id = R.string.budget_projects),
                projects = projects,
                selected = selectedProjects,
                canHasEmptyProject = true,
                includeEmptyProject = nullProject,
                onDismiss = { navController.popBackStack() },
                onConfirm = {
                    budgetEditViewModel.setSelectedProjects(it.second, it.first)
                    navController.popBackStack()
                }
            )
        }

        dialog(route = Screen.BudgetEditAccounts.route) {
            val budgetEditViewModel =
                hiltViewModel<BudgetEditViewModel>(navController.previousBackStackEntry!!)
            val accounts by budgetEditViewModel.sourceAccounts.collectAsState(initial = emptyList())
            val selectedAccounts = remember { budgetEditViewModel.getSelectedAccounts() }

            AccountSelectDialog(
                allAccounts = accounts,
                selectedIds = selectedAccounts,
                currentSettings = ReportSettings.Accounts,
                onDismiss = { navController.popBackStack() },
                onConfirm = {
                    budgetEditViewModel.setSelectedAccounts(it ?: emptyList())
                    navController.popBackStack()
                }
            )
        }

        dialog(route = Screen.BudgetEditReceivers.route) {
            val budgetEditViewModel =
                hiltViewModel<BudgetEditViewModel>(navController.previousBackStackEntry!!)
            val receivers by budgetEditViewModel.sourceReceivers.collectAsState(initial = emptyList())
            val nullReceiver = remember { budgetEditViewModel.getNullReceiver() }
            val selectedReceivers = remember { budgetEditViewModel.getSelectedReceivers() }

            ReceiversSelectDialog(
                title = stringResource(id = R.string.budget_projects),
                receivers = receivers,
                selected = selectedReceivers,
                canHasEmptyReceiver = true,
                includeEmptyReceiver = nullReceiver,
                onDismiss = { navController.popBackStack() },
                onConfirm = {
                    budgetEditViewModel.setSelectedReceivers(it.second, it.first)
                    navController.popBackStack()
                }
            )
        }
    }
}
