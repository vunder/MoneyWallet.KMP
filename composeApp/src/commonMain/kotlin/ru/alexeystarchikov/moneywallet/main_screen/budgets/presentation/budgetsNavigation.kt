package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_categories
import moneywallet.composeapp.generated.resources.budget_projects
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.getUuidOrNull
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.zero
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetDetailsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetEditViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.Screen
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details.BudgetDetailsScreen
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit.BudgetEditScreen
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit.BudgetRangeSelector
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list.BudgetListScreen
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AccountSelectDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.CategoriesSelectDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ProjectsSelectDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReceiversSelectDialog
import ru.alexeystarchikov.moneywallet.reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel

fun NavGraphBuilder.budgetsNavigation(
    navController: NavHostController
) {
    composable(route = Screen.BudgetsList.route) { backStackEntry ->
        val viewModel = koinViewModel<BudgetsViewModel>(viewModelStoreOwner = backStackEntry)
        val additionalActions =
            remember { mutableStateMapOf<Int, @Composable ColumnScope.() -> Unit>() }
        BudgetListScreen(
            viewModel = viewModel,
            onDetails = { navController.navigate(Screen.BudgetDetails.details(it)) },
            onAdd = { navController.navigate(Screen.BudgetEdit.route) },
            onEdit = { navController.navigate(Screen.BudgetEdit.edit(it)) },
            onDelete = { id, name ->
                navController.navigate(Screen.BudgetDelete.delete(id, name))
            },
            additionalActions = additionalActions,
            onCloseMenu = {}
        )
    }

    composable(
        route = Screen.BudgetDetails.route + "/{budgetId}",
        arguments = listOf(navArgument("budgetId") { type = NavType.StringType })
    ) { backStackEntry ->
        val budgetDetailsViewModel =
            koinViewModel<BudgetDetailsViewModel>(viewModelStoreOwner = backStackEntry)

        BudgetDetailsScreen(
            viewModel = budgetDetailsViewModel,
            onEdit = {
                navController.navigate(Screen.BudgetEdit.edit(budgetDetailsViewModel.budgetId))
            },
            onTransactionClick = {
                navController.navigate(TransactionEditScreen.EditorScreen.edit(it))
            },
            onGoBack = { navController.navigateUp() }
        )
    }

    composable(
        route = Screen.BudgetEdit.route + "?budgetId={budgetId}",
        arguments = listOf(navArgument("budgetId") {
            type = NavType.StringType
            nullable = true
        })
    ) { backStackEntry ->
        val editViewModel = koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = backStackEntry)
        val coroutineScope = rememberCoroutineScope()

        BudgetEditScreen(
            viewModel = editViewModel,
            onLimitRequest = {
                navController.navigate(
                    Screen.BudgetEditAmount.edit(editViewModel.getLimit(), 2)
                )
            },
            onCategoriesClick = { navController.navigate(Screen.BudgetEditCategories.route) },
            onDateRangeClick = { navController.navigate(Screen.BudgetEditDateRange.route) },
            onProjectsClick = { navController.navigate(Screen.BudgetEditProjects.route) },
            onAccountsClick = { navController.navigate(Screen.BudgetEditAccounts.route) },
            onReceiversClick = { navController.navigate(Screen.BudgetEditReceivers.route) },
            onGoBack = {
                coroutineScope.launch {
                    navController.navigateUp()
                }
            }
        )
    }

    dialog(
        route = Screen.BudgetDelete.route + "/{budgetId}/{budgetName}",
        arguments = listOf(
            navArgument("budgetId") { type = NavType.StringType },
            navArgument("budgetName") { type = NavType.StringType },
        )
    ) { backStackEntry ->
        val budgetId = backStackEntry.arguments?.read { getUuidOrNull("budgetId") }
        val budgetName = backStackEntry.arguments?.read { getStringOrNull("budgetName") }
        if (budgetId == null || budgetId.isEmpty()) {
            CrashesHelper.logError(
                Throwable("budgetId is null or empty, $budgetName"),
                "Navigation.budget-delete"
            )
            navController.navigateUp()
            return@dialog
        }
//        val entry =
//            remember(backStackEntry) { navController.getBackStackEntry(Screen.BudgetsList.route) }
        val viewModel =
            koinViewModel<BudgetsViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)
        val coroutineScope = rememberCoroutineScope()

        BudgetDeleteDialog(
            name = budgetName ?: "",
            onConfirm = {
                viewModel.delete(budgetId) {
                    coroutineScope.launch {
                        navController.navigateUp()
                    }
                }
            },
            onDismiss = { navController.navigateUp() }
        )
    }

    dialog(
        route = Screen.BudgetEditAmount.routeTemplate,
        arguments = listOf(
            navArgument("amount") {
                type = NavType.StringType
            },
            navArgument("precision") {
                type = NavType.IntType
            }
        )
    ) { backStackEntry ->
        val amount =
            backStackEntry.arguments?.read { getStringOrNull("amount")?.convertToBigDecimal() }
                ?: BigDecimal.zero()
        val precision = backStackEntry.arguments?.read { getIntOrNull("precision") } ?: 2

        val amountViewModel = koinViewModel<AmountViewModel>()
        val budgetEditViewModel =
            koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)
        amountViewModel.setup(
            amount,
            precision,
            amount <= BigDecimal.ZERO
        )

        AmountSelectDialogContent(
            viewModel = amountViewModel,
            onDismiss = { navController.popBackStack() },
            onAmountSelected = {
                budgetEditViewModel.setLimit(amountViewModel.getCurrentNumber())
                navController.popBackStack()
            }
        )
    }

    dialog(route = Screen.BudgetEditDateRange.route) {
        val budgetEditViewModel =
            koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)
        val type by budgetEditViewModel.type.collectAsState(initial = BudgetType.Monthly)
        val start by budgetEditViewModel.dateStart.collectAsState()
        val end by budgetEditViewModel.dateEnd.collectAsState()

        BudgetRangeSelector(
            type = type,
            start = start,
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
            koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)
        val categories by budgetEditViewModel.sourceCategories.collectAsState(initial = emptyList())
        val selectedCategories = remember { budgetEditViewModel.getSelectedCategories() }

        CategoriesSelectDialog(
            title = stringResource(Res.string.budget_categories),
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
            koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)
        val projects by budgetEditViewModel.sourceProjects.collectAsState(initial = emptyList())
        val nullProject = remember { budgetEditViewModel.getNullProject() }
        val selectedProjects by budgetEditViewModel.selectedProjects.collectAsState(emptyList())

        ProjectsSelectDialog(
            title = stringResource(Res.string.budget_projects),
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
            koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)
        val accounts by budgetEditViewModel.sourceAccounts.collectAsState(initial = emptyList())
        val selectedAccounts by budgetEditViewModel.selectedAccounts.collectAsState(emptyList())

        AccountSelectDialog(
            allAccounts = accounts,
            selectedIds = selectedAccounts,
            currentSettings = ReportSettings.Accounts,
            onDismiss = { navController.popBackStack() },
            onConfirm = {
                budgetEditViewModel.setSelectedAccounts(it)
                navController.popBackStack()
            }
        )
    }

    dialog(route = Screen.BudgetEditReceivers.route) {
        val budgetEditViewModel =
            koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)
        val receivers by budgetEditViewModel.sourceReceivers.collectAsState(initial = persistentListOf())
        val nullReceiver = remember { budgetEditViewModel.getNullReceiver() }
        val selectedReceivers by budgetEditViewModel.selectedReceivers.collectAsState(emptyList())

        ReceiversSelectDialog(
            title = stringResource(Res.string.budget_projects),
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
