package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.savedstate.read
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.CategoryAndAccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ProjectSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReceiverSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.SelectTagsDialogContent
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import ru.alexeystarchikov.moneywallet.transactions.application.TransactionsListViewModel
import ru.alexeystarchikov.moneywallet.transactions.domain.ActionOverSelection
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsScreen
import ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs.ChangeTagsDialog
import ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs.ClearProjectDialogContent
import ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs.ClearReceiverDialogContent
import ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs.ClearTagsDialogContent
import ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs.DeleteSelectedDialogContent
import ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs.MarkSelectedAsConfirmedDialogContent
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel

fun NavGraphBuilder.transactionsNavigation(
    navController: NavHostController
) {
    composable(
        route = TransactionsScreen.List.route + "/{reviewType}",
        deepLinks = listOf(
            navDeepLink { uriPattern = "mwapp://${TransactionsScreen.List.route}/{reviewType}" }
        ),
        arguments = listOf(navArgument("reviewType") { type = NavType.StringType })
    ) { backStackEntry ->
        val reviewType = ReviewType.valueOf(
            backStackEntry.arguments?.read { getStringOrNull("reviewType") } ?: "Total"
        )

        val viewModel = koinViewModel<TransactionsListViewModel>()
        viewModel.setReviewType(reviewType)
        val selectedItems by viewModel.selectedIds.collectAsState(emptyList())

        TransactionsListScreen(
            viewModel = viewModel,
            onTransactionEdit = {
                navController.navigate(TransactionEditScreen.EditorScreen.edit(it))
            },
            onNavigateBack = { navController.popBackStack() },
            onActionOverSelection = {
                when (it) {
                    ActionOverSelection.Confirm ->
                        navController.navigate(TransactionsScreen.Confirm.route)

                    ActionOverSelection.Delete ->
                        navController.navigate(TransactionsScreen.Delete.route)

                    ActionOverSelection.Duplicate -> {
                        navController.navigate(
                            TransactionEditScreen.EditorScreen.duplicate(
                                selectedItems.first()
                            )
                        )
                        viewModel.clearSelectedIds()
                    }

                    ActionOverSelection.Schedule -> {
                        navController.navigate(
                            TransactionEditScreen.EditorScreen.scheduleRegular(
                                selectedItems.first()
                            )
                        )
                        viewModel.clearSelectedIds()
                    }

                    ActionOverSelection.ClearReceiver ->
                        navController.navigate(TransactionsScreen.ClearReceiver.route)

                    ActionOverSelection.ChangeReceiver ->
                        navController.navigate(TransactionsScreen.ChangeReceiver.route)

                    ActionOverSelection.ChangeCategory ->
                        navController.navigate(TransactionsScreen.ChangeCategory.route)

                    ActionOverSelection.ChangeProject ->
                        navController.navigate(TransactionsScreen.ChangeProject.route)

                    ActionOverSelection.ClearProject ->
                        navController.navigate(TransactionsScreen.ClearProject.route)

                    ActionOverSelection.ClearTags ->
                        navController.navigate(TransactionsScreen.ClearTags.route)

                    ActionOverSelection.ChangeTags ->
                        navController.navigate(TransactionsScreen.ChangeTags.route)

                    ActionOverSelection.RemoveLocationData ->
                        navController.navigate(TransactionsScreen.RemoveLocationData.route)
                }
            },
            onAddTransaction = {
                navController.navigate(TransactionEditScreen.EditorScreen.route)
            }
        )
    }

    dialog(route = TransactionsScreen.Confirm.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route + "/{reviewType}") }
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = entry)
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())

        MarkSelectedAsConfirmedDialogContent(
            count = selectedItems.size,
            onConfirm = {
                transactionsViewModel.maskSelectedAsConfirmed()
                navController.popBackStack()
            },
            onDismiss = { navController.popBackStack() }
        )
    }

    dialog(route = TransactionsScreen.Delete.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route + "/{reviewType}") }
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = entry)
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())

        DeleteSelectedDialogContent(
            count = selectedItems.size,
            onConfirm = {
                transactionsViewModel.deleteSelected()
                navController.popBackStack()
            },
            onDismiss = { navController.popBackStack() }
        )
    }

//        dialog(route = TransactionsScreen.Duplicate.route) { backStackEntry ->}
//        dialog(route = TransactionsScreen.Schedule.route) { backStackEntry ->}

    dialog(route = TransactionsScreen.ClearReceiver.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route + "/{reviewType}") }
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = entry)
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())

        ClearReceiverDialogContent(
            count = selectedItems.size,
            onConfirm = {
                transactionsViewModel.clearReceiverForSelected()
                navController.popBackStack()
            },
            onDismiss = { navController.popBackStack() }
        )
    }

    dialog(route = TransactionsScreen.ChangeReceiver.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route + "/{reviewType}") }
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = entry)
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())
        var confirmationDialog by remember { mutableStateOf(false) }
        var selectedReceiver by remember { mutableStateOf<ReceiverUiModel?>(null) }

        if (confirmationDialog) {
            if (selectedReceiver == null) {
                navController.popBackStack()
            } else {
                ChangeReceiverDialog(
                    name = selectedReceiver!!.name,
                    count = selectedItems.size,
                    onConfirm = {
                        transactionsViewModel.changeReceiverForSelected(selectedReceiver!!.id)
                        navController.popBackStack()
                    },
                    onDismiss = { navController.popBackStack() }
                )
            }
        } else {
            val receiversViewModel = koinViewModel<ReceiversViewModel>()
            val receivers by receiversViewModel.receivers.collectAsState()
            val activateReceiverSearch by receiversViewModel.activateReceiverSearch.collectAsState()

            ReceiverSelectDialogContent(
                receivers = receivers,
                onQueryChange = { receiversViewModel.setQuery(it) },
                onSelected = { receiver ->
                    selectedReceiver = receiver
                    confirmationDialog = true
                },
                isSearchActive = activateReceiverSearch
            )
        }
    }

    dialog(route = TransactionsScreen.ChangeCategory.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route + "/{reviewType}") }
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = entry)
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())
        var confirmationDialog by remember { mutableStateOf(false) }
        var selectedCategory by remember { mutableStateOf<CategoryUiModel?>(null) }

        if (confirmationDialog) {
            if (selectedCategory == null) {
                navController.popBackStack()
            } else {
                ChangeCategoryDialog(
                    name = selectedCategory!!.fullName,
                    count = selectedItems.size,
                    onConfirm = {
                        navController.popBackStack()
                        transactionsViewModel.changeCategoryForSelected(selectedCategory!!.id)
                    },
                    onDismiss = { navController.popBackStack() }
                )
            }
        } else {
            val categoriesViewModel = koinViewModel<CategorySelectViewModel>()
            val topCategories by categoriesViewModel.topFrequentCategories.collectAsState(
                initial = persistentListOf()
            )
            val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())
            val activateCategorySearch by categoriesViewModel.activateCategorySearch.collectAsState()

            CategoryAndAccountSelectDialogContent(
                topCategories = topCategories,
                categories = categories,
                onFilterChange = categoriesViewModel::setFilter,
                onCategorySelect = { category ->
                    selectedCategory = category
                    confirmationDialog = true
                },
                isSearchActive = activateCategorySearch
            )
        }
    }

    dialog(route = TransactionsScreen.ClearProject.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route + "/{reviewType}") }
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = entry)
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())

        ClearProjectDialogContent(
            count = selectedItems.size,
            onConfirm = {
                transactionsViewModel.clearProjectForSelected()
                navController.popBackStack()
            },
            onDismiss = { navController.popBackStack() }
        )
    }

    dialog(route = TransactionsScreen.ChangeProject.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route + "/{reviewType}") }
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = entry)
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())
        var confirmationDialog by remember { mutableStateOf(false) }
        var selectedProject by remember { mutableStateOf<Project?>(null) }

        if (confirmationDialog) {
            if (selectedProject == null) {
                navController.popBackStack()
            } else {
                ChangeProjectDialog(
                    name = selectedProject!!.fullName ?: selectedProject!!.name,
                    count = selectedItems.size,
                    onConfirm = {
                        transactionsViewModel.changeProjectForSelected(selectedProject!!.id)
                        navController.popBackStack()
                    },
                    onDismiss = { navController.popBackStack() }
                )
            }
        } else {
            val projectsViewModel = koinViewModel<ProjectsViewModel>()
            val projects by projectsViewModel.projectsTree.collectAsState()
            val activateProjectSearch by projectsViewModel.activateProjectSearch.collectAsState()

            ProjectSelectDialogContent(
                projects = projects,
                onQueryChange = { projectsViewModel.setQuery(it) },
                onSelected = { category ->
                    selectedProject = category
                    confirmationDialog = true
                },
                isSearchActive = activateProjectSearch
            )
        }
    }

    dialog(route = TransactionsScreen.ClearTags.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route + "/{reviewType}") }
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = entry)
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())

        ClearTagsDialogContent(
            count = selectedItems.size,
            onConfirm = {
                transactionsViewModel.clearTagsForSelected()
                navController.popBackStack()
            },
            onDismiss = { navController.popBackStack() }
        )
    }

    dialog(route = TransactionsScreen.ChangeTags.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route + "/{reviewType}") }
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = entry)
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())
        var confirmationDialog by remember { mutableStateOf(false) }
        val selectedTags = remember { mutableStateListOf<String>() }

        if (confirmationDialog) {
            ChangeTagsDialog(
                names = selectedTags.joinToString(", "),
                count = selectedItems.size,
                onConfirm = {
                    transactionsViewModel.changeTagsForSelected(selectedTags)
                    navController.popBackStack()
                },
                onDismiss = { navController.popBackStack() }
            )
        } else {
            val tagsViewModel = koinViewModel<TagsViewModel>()
            val tags by tagsViewModel.tagsFlat.collectAsState(initial = persistentListOf())

            SelectTagsDialogContent(
                tags = tags,
                selected = persistentListOf(),
                onConfirm = {
                    selectedTags.addAll(it)
                    confirmationDialog = true
                },
                onDismiss = { navController.popBackStack() }
            )
        }
    }

    dialog(route = TransactionsScreen.RemoveLocationData.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route + "/{reviewType}") }
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = entry)
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())

        RemoveLocationDataDialog(
            count = selectedItems.size,
            onConfirm = {
                transactionsViewModel.removeLocationForSelected()
                navController.popBackStack()
            },
            onDismiss = { navController.popBackStack() }
        )
    }
}
