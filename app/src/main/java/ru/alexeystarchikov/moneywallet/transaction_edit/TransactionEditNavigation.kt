package ru.alexeystarchikov.moneywallet.transaction_edit

import android.Manifest
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.CategoryAndAccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditCategoryDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditProjectDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditReceiverDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.LocationPermissionRationaleDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ProjectSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReceiverSelectDialogContent
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.CategoryData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.TransactionEditScreen
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import java.math.BigDecimal

@OptIn(ExperimentalPermissionsApi::class)
fun NavGraphBuilder.transactionEditNavigation(
    navController: NavHostController
) {
    composable(
        route = TransactionEditScreen.EditorScreen.route + "?transactionId={transactionId}&duplicate={duplicate}",
        arguments = listOf(
            navArgument("transactionId") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("duplicate") {
                type = NavType.BoolType
                defaultValue = false
            }
        )
    ) { backStackEntry ->
        val transactionId =
            backStackEntry.arguments?.getString("transactionId")?.toUUID() ?: emptyGuid()
        val duplicate = backStackEntry.arguments?.getBoolean("duplicate") ?: false

        val transactionEditViewModel = hiltViewModel<TransactionEditViewModel1>(backStackEntry)
        transactionEditViewModel.setId(transactionId)
        transactionEditViewModel.setDuplicate(duplicate)

        TransactionEditScreen(
            viewModel = transactionEditViewModel,
            onAmountChangeRequest = { navController.navigate(TransactionEditScreen.AmountScreen.route) },
            onAmountSplitChangeRequest = { navController.navigate(TransactionEditScreen.AmountSplitScreen.route) },
            onTransactionCategoryChangeRequest = { navController.navigate(TransactionEditScreen.CategoryTransactionSelectScreen.route) },
            onSplitCategoryChangeRequest = { navController.navigate(TransactionEditScreen.CategorySplitSelectScreen.route) },
            onReceiverChangeRequest = { navController.navigate(TransactionEditScreen.ReceiverSelectScreen.route) },
            onAccountSelectRequest = { navController.navigate(TransactionEditScreen.AccountSelectScreen.route) },
            onProjectSelectRequest = { navController.navigate(TransactionEditScreen.ProjectSelectScreen.route) },
            onSplitProjectSelectRequest = { navController.navigate(TransactionEditScreen.ProjectSplitSelectScreen.route) },
            onAddSplit = { navController.navigate(TransactionEditScreen.SplitEditScreen.route) },
            onGoBack = { navController.popBackStack() }
        )
    }

    dialog(route = TransactionEditScreen.AccountSelectScreen.route) {
        val transactionEditViewModel =
            hiltViewModel<TransactionEditViewModel1>(navController.previousBackStackEntry!!)

        val accountListViewModel = hiltViewModel<AccountListViewModel>()
        val accounts by accountListViewModel.accounts.collectAsState()

        AccountSelectDialogContent(
            accounts = accounts,
            onAccountSelected = {
                accountListViewModel.setAccountId(it.id)
                transactionEditViewModel.accountId = it.id
                navController.popBackStack()
            },
            selectedAccount = transactionEditViewModel.accountId
        )
    }

    dialog(route = TransactionEditScreen.CategoryTransactionSelectScreen.route) {
        val transactionEditViewModel =
            hiltViewModel<TransactionEditViewModel1>(navController.previousBackStackEntry!!)

        val categoriesViewModel = hiltViewModel<CategorySelectViewModel>()
        val accountListViewModel = hiltViewModel<AccountListViewModel>()
        val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())
        val topCategories by categoriesViewModel.topFrequentCategories.collectAsState(initial = persistentListOf())
        val accounts by accountListViewModel.accounts.collectAsState()

        CategoryAndAccountSelectDialogContent(
            topCategories = topCategories,
            categories = categories,
            onFilterChange = categoriesViewModel::setFilter,
            accounts = accounts,
            onCategorySelect = {
                categoriesViewModel.setLastUsedCategoryId(it.id)
                transactionEditViewModel.categoryId = it.id
                navController.popBackStack()
            },
            onAccountSelect = {
                categoriesViewModel.setLastUsedTransferAccountId(it.id)
                transactionEditViewModel.otherAccountId = it.id
                navController.popBackStack()
            },
            searchActive = categoriesViewModel.activateCategorySearch,
            selectedCategory = transactionEditViewModel.preferredCategoryId,
            selectedAccount = transactionEditViewModel.preferredAccountId,
            onAddCategory = { navController.navigate(TransactionEditScreen.AddCategoryScreen.route) }
        )
    }

    dialog(route = TransactionEditScreen.AddCategoryScreen.route) { backStackEntry ->
        val categoriesViewModel = hiltViewModel<CategorySelectViewModel>()
        val entry = remember(backStackEntry) {
            navController.getBackStackEntry(TransactionEditScreen.EditorScreen.route + "?transactionId={transactionId}&duplicate={duplicate}")
        }
        val transactionEditViewModel =
            hiltViewModel<TransactionEditViewModel1>(entry)
        val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())

        EditCategoryDialog(
            "", "", null, null,
            categories,
            onConfirm = { name, description, income, parent ->
                val category = categoriesViewModel.add(name, description, income, parent)
                transactionEditViewModel.categoryId = category.id
                navController.popBackStack(
                    TransactionEditScreen.EditorScreen.route + "?transactionId={transactionId}&duplicate={duplicate}",
                    false
                )
            },
            onDismiss = { navController.popBackStack() }
        )
    }

    dialog(route = TransactionEditScreen.ProjectSelectScreen.route) {
        val transactionEditViewModel =
            hiltViewModel<TransactionEditViewModel1>(navController.previousBackStackEntry!!)

        val projectsViewModel = hiltViewModel<ProjectsViewModel>()
        val projects by projectsViewModel.projectsTree.collectAsState(initial = persistentListOf())

        ProjectSelectDialogContent(
            projects = projects,
            scrollToItem = transactionEditViewModel.preferredProjectId,
            onQueryChange = projectsViewModel::setQuery,
            onSelected = {
                projectsViewModel.setLastUsedProjectId(it.id)
                transactionEditViewModel.projectId = it.id
                navController.popBackStack()
            },
            isSearchActive = projectsViewModel.activateProjectSearch,
            onAddProject = { navController.navigate(TransactionEditScreen.AddProjectScreen.route) }
        )
    }

    dialog(route = TransactionEditScreen.AddProjectScreen.route) { backStackEntry ->
        val projectsViewModel = hiltViewModel<ProjectsViewModel>()
        val entry = remember(backStackEntry) {
            navController.getBackStackEntry(TransactionEditScreen.EditorScreen.route + "?transactionId={transactionId}&duplicate={duplicate}")
        }
        val transactionEditViewModel = hiltViewModel<TransactionEditViewModel1>(entry)
        val projects by projectsViewModel.projectsTree.collectAsState(initial = persistentListOf())
        val extendedProjects = remember(projects) { (listOf(null) + projects).toImmutableList() }

        EditProjectDialog("", "", null, extendedProjects,
            onConfirm = { name, description, parent ->
                val project = projectsViewModel.add(name, description, parent)
                transactionEditViewModel.projectId = project.id
                navController.popBackStack(
                    TransactionEditScreen.EditorScreen.route + "?transactionId={transactionId}&duplicate={duplicate}",
                    false
                )
            },
            onDismiss = { navController.popBackStack() }
        )
    }

    dialog(route = TransactionEditScreen.ReceiverSelectScreen.route) {
        val transactionEditViewModel =
            hiltViewModel<TransactionEditViewModel1>(navController.previousBackStackEntry!!)

        val receiversViewModel = hiltViewModel<ReceiversViewModel>()
        val receivers by receiversViewModel.receivers.collectAsState(initial = persistentListOf())

        var showLocationRationalDialog by rememberSaveable { mutableStateOf(false) }
        val locationPermission = rememberMultiplePermissionsState(
            permissions = listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            onPermissionsResult = { transactionEditViewModel.setCanTrackLocation(it.values.contains(true)) }
        )
        LaunchedEffect(Unit) {
            if (locationPermission.permissions.all { !it.status.isGranted } && locationPermission.shouldShowRationale) {
                showLocationRationalDialog = true
            } else if (locationPermission.permissions.any { it.status.isGranted })
                transactionEditViewModel.setCanTrackLocation(true)
        }
        if (showLocationRationalDialog) {
            LocationPermissionRationaleDialog(
                onDismiss = { showLocationRationalDialog = false },
                onRequest = {
                    showLocationRationalDialog = false
                    locationPermission.launchMultiplePermissionRequest()
                },
                onDeny = { showLocationRationalDialog = false }
            )
        }

        val closestReceivers by receiversViewModel.closestReceivers.collectAsState(initial = persistentListOf())

        ReceiverSelectDialogContent(
            closestReceivers = closestReceivers,
            receivers = receivers,
            scrollToItem = transactionEditViewModel.receiverId,
            onQueryChange = receiversViewModel::setQuery,
            onSelected = {
                transactionEditViewModel.receiverId = it.id
                navController.popBackStack()
            },
            isSearchActive = receiversViewModel.activateReceiverSearch,
            onAddReceiver = { navController.navigate(TransactionEditScreen.AddReceiverScreen.route) }
        )
    }

    dialog(route = TransactionEditScreen.AddReceiverScreen.route) { backStackEntry ->
        val receiversViewModel =
            hiltViewModel<ReceiversViewModel>(navController.previousBackStackEntry!!)
        val entry = remember(backStackEntry) {
            navController.getBackStackEntry(TransactionEditScreen.EditorScreen.route + "?transactionId={transactionId}&duplicate={duplicate}")
        }
        val transactionEditViewModel =
            hiltViewModel<TransactionEditViewModel1>(entry)

        EditReceiverDialog("", "",
            onConfirm = { name, description ->
                val receiver = receiversViewModel.add(name, description)
                transactionEditViewModel.receiverId = receiver.id
                navController.popBackStack(
                    TransactionEditScreen.EditorScreen.route + "?transactionId={transactionId}&duplicate={duplicate}",
                    false
                )
            },
            onDismiss = { navController.popBackStack() }
        )
    }

    dialog(route = TransactionEditScreen.AmountScreen.route) {
        val amountViewModel = hiltViewModel<AmountViewModel>()
        val transactionEditViewModel =
            hiltViewModel<TransactionEditViewModel1>(navController.previousBackStackEntry!!)
        val sourceAccount by transactionEditViewModel.sourceAccount.collectAsState(initial = null)
        val category by transactionEditViewModel.category.collectAsState()

        amountViewModel.setup(
            amount = transactionEditViewModel.amount,
            currencyId = sourceAccount?.currency?.id ?: emptyGuid(),
            isNegative = category?.let {
                it is CategoryData.Category && it.value is CategoryUiModel.IncomeCategoryUiModel
            } == false
                    || transactionEditViewModel.amount < BigDecimal.ZERO,
            signUsage = NegativeSignUsage.DontCare
        )

        AmountSelectDialogContent(
            viewModel = amountViewModel,
            onDismiss = { navController.popBackStack() },
            onAmountSelected = {
                transactionEditViewModel.amount = amountViewModel.currentNumber
                navController.popBackStack()
            }
        )
    }
}