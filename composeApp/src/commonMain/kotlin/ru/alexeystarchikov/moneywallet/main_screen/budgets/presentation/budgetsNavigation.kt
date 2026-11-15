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
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.toRoute
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_categories
import moneywallet.composeapp.generated.resources.budget_projects
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.extensions.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetDetailsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetEditViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetRoutes
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details.BudgetDetailsScreen
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit.BudgetEditScreen
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit.BudgetRangeSelector
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list.BudgetListScreen
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.navigation.flowScopeOwner
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AccountSelectDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.CategoriesSelectDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ProjectsSelectDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReceiversSelectDialog
import ru.alexeystarchikov.moneywallet.reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel

fun NavGraphBuilder.budgetsNavigation(
    navController: NavHostController
) {
    composable<BudgetRoutes.List> { backStackEntry ->
        val viewModel = koinViewModel<BudgetsViewModel>(viewModelStoreOwner = backStackEntry)
        val additionalActions =
            remember { mutableStateMapOf<Int, @Composable ColumnScope.() -> Unit>() }
        BudgetListScreen(
            viewModel = viewModel,
            onDetails = { navController.navigate(BudgetRoutes.Details(it.asString())) },
            onAdd = { navController.navigate(BudgetRoutes.Edit()) },
            onEdit = { navController.navigate(BudgetRoutes.Edit(it.asString())) },
            onDelete = { id, name ->
                navController.navigate(BudgetRoutes.Delete(id.asString(), name))
            },
            additionalActions = additionalActions,
            onCloseMenu = {}
        )
    }

    composable<BudgetRoutes.Details> { backStackEntry ->
        val budgetDetailsViewModel =
            koinViewModel<BudgetDetailsViewModel>(viewModelStoreOwner = backStackEntry)

        BudgetDetailsScreen(
            viewModel = budgetDetailsViewModel,
            onEdit = {
                navController.navigate(BudgetRoutes.Edit(budgetDetailsViewModel.budgetId.asString()))
            },
            onTransactionClick = {
                navController.navigate(TransactionEditRoutes.Editor.edit(it))
            },
            onGoBack = { navController.navigateUp() }
        )
    }

    composable<BudgetRoutes.Edit> { backStackEntry ->
        val editViewModel = koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = backStackEntry)
        val coroutineScope = rememberCoroutineScope()

        BudgetEditScreen(
            viewModel = editViewModel,
            onLimitRequest = {
                navController.navigate(
                    BudgetRoutes.Amount(editViewModel.getLimit().convertToString(), 2)
                )
            },
            onCategoriesClick = { navController.navigate(BudgetRoutes.Categories) },
            onDateRangeClick = { navController.navigate(BudgetRoutes.DateRange) },
            onProjectsClick = { navController.navigate(BudgetRoutes.Projects) },
            onAccountsClick = { navController.navigate(BudgetRoutes.Accounts) },
            onReceiversClick = { navController.navigate(BudgetRoutes.Receivers) },
            onGoBack = {
                coroutineScope.launch {
                    navController.navigateUp()
                }
            }
        )
    }

    dialog<BudgetRoutes.Delete> { backStackEntry ->
        val route = backStackEntry.toRoute<BudgetRoutes.Delete>()
        if (route.budgetId.isEmpty()) {
            koinInject<CrashLogger>().logError(
                Throwable("budgetId is null or empty, ${route.budgetName}"),
                "Navigation.budget-delete"
            )
            navController.navigateUp()
            return@dialog
        }
        // Deleting is offered both from the main screen's budgets tab and from the budgets list
        val viewModel = koinViewModel<BudgetsViewModel>(
            viewModelStoreOwner = flowScopeOwner(MainRoutes.Main::class, BudgetRoutes.List::class)
        )
        val coroutineScope = rememberCoroutineScope()

        BudgetDeleteDialog(
            name = route.budgetName,
            onConfirm = {
                viewModel.delete(route.budgetId.toUUID()) {
                    coroutineScope.launch {
                        navController.navigateUp()
                    }
                }
            },
            onDismiss = { navController.navigateUp() }
        )
    }

    dialog<BudgetRoutes.Amount> { backStackEntry ->
        val route = backStackEntry.toRoute<BudgetRoutes.Amount>()

        val amountViewModel = koinViewModel<AmountViewModel>()
        val budgetEditViewModel =
            koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = flowScopeOwner<BudgetRoutes.Edit>())
        amountViewModel.setup(
            route.value.convertToBigDecimal(),
            route.precision,
            route.value.convertToBigDecimal() <= BigDecimal.ZERO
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

    dialog<BudgetRoutes.DateRange> {
        val budgetEditViewModel =
            koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = flowScopeOwner<BudgetRoutes.Edit>())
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

    dialog<BudgetRoutes.Categories> {
        val budgetEditViewModel =
            koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = flowScopeOwner<BudgetRoutes.Edit>())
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

    dialog<BudgetRoutes.Projects> {
        val budgetEditViewModel =
            koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = flowScopeOwner<BudgetRoutes.Edit>())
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

    dialog<BudgetRoutes.Accounts> {
        val budgetEditViewModel =
            koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = flowScopeOwner<BudgetRoutes.Edit>())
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

    dialog<BudgetRoutes.Receivers> {
        val budgetEditViewModel =
            koinViewModel<BudgetEditViewModel>(viewModelStoreOwner = flowScopeOwner<BudgetRoutes.Edit>())
        val receivers by budgetEditViewModel.sourceReceivers.collectAsState(initial = persistentListOf())
        val nullReceiver = remember { budgetEditViewModel.getNullReceiver() }
        val selectedReceivers by budgetEditViewModel.selectedReceivers.collectAsState(
            persistentListOf()
        )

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
