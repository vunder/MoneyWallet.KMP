package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator
import ru.alexeystarchikov.moneywallet.navigation.flowScopeOwner
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.dialogs.CategoryAndAccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ProjectSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReceiverSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.SelectTagsDialogContent
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes
import ru.alexeystarchikov.moneywallet.transactions.application.TransactionsListViewModel
import ru.alexeystarchikov.moneywallet.transactions.domain.ActionOverSelection
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsRoutes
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
    navigator: AppNavigator
) {
    composable<TransactionsRoutes.List>(
        deepLinks = listOf(navDeepLink { uriPattern = TransactionsRoutes.List.DEEP_LINK })
    ) { backStackEntry ->
        val reviewType = backStackEntry.toRoute<TransactionsRoutes.List>().type

        val viewModel = koinViewModel<TransactionsListViewModel>()
        viewModel.setReviewType(reviewType)
        val selectedItems by viewModel.selectedIds.collectAsState(emptyList())

        TransactionsListScreen(
            viewModel = viewModel,
            onTransactionEdit = {
                navigator.navigate(TransactionEditRoutes.Editor.edit(it))
            },
            onNavigateBack = { navigator.popBackStack() },
            onActionOverSelection = {
                when (it) {
                    ActionOverSelection.Confirm ->
                        navigator.navigate(TransactionsRoutes.Confirm)

                    ActionOverSelection.Delete ->
                        navigator.navigate(TransactionsRoutes.Delete)

                    ActionOverSelection.Duplicate -> {
                        navigator.navigate(
                            TransactionEditRoutes.Editor.duplicate(
                                selectedItems.first()
                            )
                        )
                        viewModel.clearSelectedIds()
                    }

                    ActionOverSelection.Schedule -> {
                        navigator.navigate(
                            TransactionEditRoutes.Editor.scheduleRegular(
                                selectedItems.first()
                            )
                        )
                        viewModel.clearSelectedIds()
                    }

                    ActionOverSelection.ClearReceiver ->
                        navigator.navigate(TransactionsRoutes.ClearReceiver)

                    ActionOverSelection.ChangeReceiver ->
                        navigator.navigate(TransactionsRoutes.ChangeReceiver)

                    ActionOverSelection.ChangeCategory ->
                        navigator.navigate(TransactionsRoutes.ChangeCategory)

                    ActionOverSelection.ChangeProject ->
                        navigator.navigate(TransactionsRoutes.ChangeProject)

                    ActionOverSelection.ClearProject ->
                        navigator.navigate(TransactionsRoutes.ClearProject)

                    ActionOverSelection.ClearTags ->
                        navigator.navigate(TransactionsRoutes.ClearTags)

                    ActionOverSelection.ChangeTags ->
                        navigator.navigate(TransactionsRoutes.ChangeTags)

                    ActionOverSelection.RemoveLocationData ->
                        navigator.navigate(TransactionsRoutes.RemoveLocationData)
                }
            },
            onAddTransaction = {
                navigator.navigate(TransactionEditRoutes.Editor())
            }
        )
    }

    dialog<TransactionsRoutes.Confirm> {
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = flowScopeOwner<TransactionsRoutes.List>())
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())

        MarkSelectedAsConfirmedDialogContent(
            count = selectedItems.size,
            onConfirm = {
                transactionsViewModel.maskSelectedAsConfirmed()
                navigator.popBackStack()
            },
            onDismiss = { navigator.popBackStack() }
        )
    }

    dialog<TransactionsRoutes.Delete> {
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = flowScopeOwner<TransactionsRoutes.List>())
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())

        DeleteSelectedDialogContent(
            count = selectedItems.size,
            onConfirm = {
                transactionsViewModel.deleteSelected()
                navigator.popBackStack()
            },
            onDismiss = { navigator.popBackStack() }
        )
    }

    dialog<TransactionsRoutes.ClearReceiver> {
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = flowScopeOwner<TransactionsRoutes.List>())
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())

        ClearReceiverDialogContent(
            count = selectedItems.size,
            onConfirm = {
                transactionsViewModel.clearReceiverForSelected()
                navigator.popBackStack()
            },
            onDismiss = { navigator.popBackStack() }
        )
    }

    dialog<TransactionsRoutes.ChangeReceiver> {
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = flowScopeOwner<TransactionsRoutes.List>())
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())
        var confirmationDialog by remember { mutableStateOf(false) }
        var selectedReceiver by remember { mutableStateOf<ReceiverUiModel?>(null) }

        if (confirmationDialog) {
            if (selectedReceiver == null) {
                navigator.popBackStack()
            } else {
                ChangeReceiverDialog(
                    name = selectedReceiver!!.name,
                    count = selectedItems.size,
                    onConfirm = {
                        transactionsViewModel.changeReceiverForSelected(selectedReceiver!!.id)
                        navigator.popBackStack()
                    },
                    onDismiss = { navigator.popBackStack() }
                )
            }
        } else {
            val receiversViewModel = koinViewModel<ReceiversViewModel>()
            val uiState by receiversViewModel.uiState.collectAsState(initial = ReceiversViewModel.UiState.EMPTY)

            ReceiverSelectDialogContent(
                receivers = uiState.receivers,
                onQueryChange = { receiversViewModel.setQuery(it) },
                onSelected = { receiver ->
                    selectedReceiver = receiver
                    confirmationDialog = true
                },
                isSearchActive = uiState.activateReceiverSearch
            )
        }
    }

    dialog<TransactionsRoutes.ChangeCategory> {
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = flowScopeOwner<TransactionsRoutes.List>())
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())
        var confirmationDialog by remember { mutableStateOf(false) }
        var selectedCategory by remember { mutableStateOf<CategoryUiModel?>(null) }

        if (confirmationDialog) {
            if (selectedCategory == null) {
                navigator.popBackStack()
            } else {
                ChangeCategoryDialog(
                    name = selectedCategory!!.fullName,
                    count = selectedItems.size,
                    onConfirm = {
                        navigator.popBackStack()
                        transactionsViewModel.changeCategoryForSelected(selectedCategory!!.id)
                    },
                    onDismiss = { navigator.popBackStack() }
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

    dialog<TransactionsRoutes.ClearProject> {
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = flowScopeOwner<TransactionsRoutes.List>())
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())

        ClearProjectDialogContent(
            count = selectedItems.size,
            onConfirm = {
                transactionsViewModel.clearProjectForSelected()
                navigator.popBackStack()
            },
            onDismiss = { navigator.popBackStack() }
        )
    }

    dialog<TransactionsRoutes.ChangeProject> {
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = flowScopeOwner<TransactionsRoutes.List>())
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())
        var confirmationDialog by remember { mutableStateOf(false) }
        var selectedProject by remember { mutableStateOf<Project?>(null) }

        if (confirmationDialog) {
            if (selectedProject == null) {
                navigator.popBackStack()
            } else {
                ChangeProjectDialog(
                    name = selectedProject!!.fullName ?: selectedProject!!.name,
                    count = selectedItems.size,
                    onConfirm = {
                        transactionsViewModel.changeProjectForSelected(selectedProject!!.id)
                        navigator.popBackStack()
                    },
                    onDismiss = { navigator.popBackStack() }
                )
            }
        } else {
            val projectsViewModel = koinViewModel<ProjectsViewModel>()
            val uiState by projectsViewModel.uiState.collectAsState(initial = ProjectsViewModel.UiState.EMPTY)

            ProjectSelectDialogContent(
                projects = uiState.projects,
                onQueryChange = { projectsViewModel.setQuery(it) },
                onSelected = { category ->
                    selectedProject = category
                    confirmationDialog = true
                },
                isSearchActive = uiState.activateProjectSearch
            )
        }
    }

    dialog<TransactionsRoutes.ClearTags> {
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = flowScopeOwner<TransactionsRoutes.List>())
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())

        ClearTagsDialogContent(
            count = selectedItems.size,
            onConfirm = {
                transactionsViewModel.clearTagsForSelected()
                navigator.popBackStack()
            },
            onDismiss = { navigator.popBackStack() }
        )
    }

    dialog<TransactionsRoutes.ChangeTags> {
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = flowScopeOwner<TransactionsRoutes.List>())
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())
        var confirmationDialog by remember { mutableStateOf(false) }
        val selectedTags = remember { mutableStateListOf<String>() }

        if (confirmationDialog) {
            ChangeTagsDialog(
                names = selectedTags.joinToString(", "),
                count = selectedItems.size,
                onConfirm = {
                    transactionsViewModel.changeTagsForSelected(selectedTags)
                    navigator.popBackStack()
                },
                onDismiss = { navigator.popBackStack() }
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
                onDismiss = { navigator.popBackStack() }
            )
        }
    }

    dialog<TransactionsRoutes.RemoveLocationData> {
        val transactionsViewModel =
            koinViewModel<TransactionsListViewModel>(viewModelStoreOwner = flowScopeOwner<TransactionsRoutes.List>())
        val selectedItems by transactionsViewModel.selectedIds.collectAsState(emptyList())

        RemoveLocationDataDialog(
            count = selectedItems.size,
            onConfirm = {
                transactionsViewModel.removeLocationForSelected()
                navigator.popBackStack()
            },
            onDismiss = { navigator.popBackStack() }
        )
    }
}
