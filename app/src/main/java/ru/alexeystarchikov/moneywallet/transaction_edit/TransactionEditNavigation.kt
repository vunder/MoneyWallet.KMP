package ru.alexeystarchikov.moneywallet.transaction_edit

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.CategoryAndAccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ProjectSelectDialogContent
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.TransactionEditViewModel

fun NavGraphBuilder.transactionEditNavigation(
    navController: NavHostController
) {
    dialog(
        route = TransactionEditScreen.AccountSelectScreen.route + "?accountId={accountId}",
        arguments = listOf(
            navArgument("accountId") {
                type = NavType.StringType
                nullable = true
            }
        )
    ) {
        val accountListViewModel = hiltViewModel<AccountListViewModel>()
        val accounts by accountListViewModel.accounts.collectAsState()

        AccountSelectDialogContent(accounts = accounts) {
            /// TODO: Set transaction's account
            accountListViewModel.setAccountId(it.id)
            navController.popBackStack()
        }
    }

    dialog(
        route = TransactionEditScreen.CategorySelectScreen.route + "?showAccounts={showAccounts}&categoryId={categoryId}&accountId={accountId}",
        arguments = listOf(
            navArgument("categoryId") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("accountId") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("showAccounts") {
                type = NavType.BoolType
                nullable = true
                defaultValue = false
            }
        )
    ) { backStackEntry ->
        val categoryId = backStackEntry.arguments?.getString("categoryId")?.toUUID()
        val accountId = backStackEntry.arguments?.getString("accountId")?.toUUID()
        val showAccounts = backStackEntry.arguments?.getBoolean("showAccounts") ?: false

        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(TransactionEditScreen.EditorScreen.route + "/{transactionId}") }
        val transactionEditViewModel = hiltViewModel<TransactionEditViewModel>(entry)

        val categoriesViewModel = hiltViewModel<CategorySelectViewModel>()
        val accountListViewModel = hiltViewModel<AccountListViewModel>()
        val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())
        val topCategories by categoriesViewModel.topFrequentCategories.collectAsState(initial = persistentListOf())
        val accounts by accountListViewModel.accounts.collectAsState()

        CategoryAndAccountSelectDialogContent(
            topCategories = topCategories,
            categories = categories,
            onFilterChange = categoriesViewModel::setFilter,
            accounts = if (showAccounts) accounts else persistentListOf(),
            onCategorySelect = {
                categoriesViewModel.setLastUsedCategoryId(it.id)
                transactionEditViewModel.setCategory(null)
                navController.popBackStack()
            },
            onAccountSelect = {
                categoriesViewModel.setLastUsedTransferAccountId(it.id)
                transactionEditViewModel.otherAccount = null
                navController.popBackStack()
            },
            searchActive = categoriesViewModel.activateCategorySearch,
            selectedCategory = categoryId,
            selectedAccount = accountId
        )
    }

    dialog(
        route = TransactionEditScreen.ProjectSelectScreen.route + "?projectId={projectId}",
        arguments = listOf(
            navArgument("projectId") {
                type = NavType.StringType
                nullable = true
            }
        )
    ) { backStackEntry ->
        val projectId = backStackEntry.arguments?.getString("projectId")?.toUUID()

        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(TransactionEditScreen.EditorScreen.route + "/{transactionId}") }
        val transactionEditViewModel = hiltViewModel<TransactionEditViewModel>(entry)

        val projectsViewModel = hiltViewModel<ProjectsViewModel>()
        val projects by projectsViewModel.projectsTree.collectAsState(initial = persistentListOf())

        ProjectSelectDialogContent(
            projects = projects,
            scrollToItem = projectId,
            onQueryChange = projectsViewModel::setQuery,
            onSelected = {
                projectsViewModel.setLastUsedProjectId(it.id)
                transactionEditViewModel.project = null
                navController.popBackStack()
            },
            isSearchActive = projectsViewModel.activateProjectSearch
        )
    }
}