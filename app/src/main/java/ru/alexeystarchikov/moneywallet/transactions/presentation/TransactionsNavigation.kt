package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.CategoryAndAccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ProjectSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReceiverSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.SelectTagsDialogContent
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

@Composable
fun TransactionsNavigation(
    navController: NavHostController,
    modifier: Modifier,
    onNavigateBack: () -> Unit,
    reviewType: ReviewType
) {
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = TransactionsScreen.List.route
    ) {
        composable(route = TransactionsScreen.List.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val viewModel = hiltViewModel<TransactionsListViewModel>(entry)
            viewModel.setReviewType(reviewType)
            val selectedItems by viewModel.selectedIds.collectAsState()

            val localContext = LocalContext.current

            TransactionsListScreen(
                viewModel = viewModel,
                onNavigateBack = onNavigateBack,
                onActionOverSelection = {
                    when (it) {
                        ActionOverSelection.Confirm ->
                            navController.navigate(TransactionsScreen.Confirm.route)

                        ActionOverSelection.Delete ->
                            navController.navigate(TransactionsScreen.Delete.route)

                        ActionOverSelection.Duplicate -> {
//                            navController.navigate(TransactionsScreen.Duplicate.route)
                            viewModel.clearSelectedIds()
                            val transactionIntent =
                                TransactionActivity.newIntent(
                                    localContext,
                                    transactionId = selectedItems.first(),
                                    duplicate = true
                                )
                            localContext.startActivity(transactionIntent)
                        }

                        ActionOverSelection.Schedule -> {
//                            navController.navigate(TransactionsScreen.Schedule.route)
                            viewModel.clearSelectedIds()
                            val transactionIntent =
                                TransactionActivity.newIntent(
                                    localContext,
                                    transactionId = selectedItems.first(),
                                    schedule = true
                                )
                            localContext.startActivity(transactionIntent)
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
                }
            )
        }

        dialog(route = TransactionsScreen.Confirm.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)
            val selectedItems by transactionsViewModel.selectedIds.collectAsState()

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
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)
            val selectedItems by transactionsViewModel.selectedIds.collectAsState()
            val localContext = LocalContext.current

            DeleteSelectedDialogContent(
                count = selectedItems.size,
                onConfirm = {
                    transactionsViewModel.deleteSelected()
                    WidgetHelper.updateAllWidgets(localContext)
                    navController.popBackStack()
                },
                onDismiss = { navController.popBackStack() }
            )
        }

//        dialog(route = TransactionsScreen.Duplicate.route) { backStackEntry ->}
//        dialog(route = TransactionsScreen.Schedule.route) { backStackEntry ->}

        dialog(route = TransactionsScreen.ClearReceiver.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)
            val selectedItems by transactionsViewModel.selectedIds.collectAsState()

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
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)
            val selectedItems by transactionsViewModel.selectedIds.collectAsState()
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
                val receiversViewModel = hiltViewModel<ReceiversViewModel>()
                val receivers by receiversViewModel.receivers.collectAsState(initial = emptyList())

                ReceiverSelectDialogContent(
                    receivers = receivers.toImmutableList(),
                    onQueryChange = { receiversViewModel.setQuery(it) },
                    onSelected = { receiver ->
                        selectedReceiver = receiver
                        confirmationDialog = true
                    },
                    isSearchActive = receiversViewModel.activateReceiverSearch
                )
            }
        }

        dialog(route = TransactionsScreen.ChangeCategory.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)
            val selectedItems by transactionsViewModel.selectedIds.collectAsState()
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
                val categoriesViewModel = hiltViewModel<CategorySelectViewModel>()
                val topCategories by categoriesViewModel.topFrequentCategories.collectAsState(
                    initial = persistentListOf()
                )
                val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())

                CategoryAndAccountSelectDialogContent(
                    topCategories = topCategories,
                    categories = categories,
                    onFilterChange = categoriesViewModel::setFilter,
                    onCategorySelect = { category ->
                        selectedCategory = category
                        confirmationDialog = true
                    },
                    searchActive = categoriesViewModel.activateCategorySearch
                )
            }
        }

        dialog(route = TransactionsScreen.ClearProject.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)
            val selectedItems by transactionsViewModel.selectedIds.collectAsState()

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
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)
            val selectedItems by transactionsViewModel.selectedIds.collectAsState()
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
                val projectsViewModel = hiltViewModel<ProjectsViewModel>()
                val projects by projectsViewModel.projectsTree.collectAsState(initial = emptyList())

                ProjectSelectDialogContent(
                    projects = projects.toImmutableList(),
                    onQueryChange = { projectsViewModel.setQuery(it) },
                    onSelected = { category ->
                        selectedProject = category
                        confirmationDialog = true
                    },
                    isSearchActive = projectsViewModel.activateProjectSearch
                )
            }
        }

        dialog(route = TransactionsScreen.ClearTags.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)
            val selectedItems by transactionsViewModel.selectedIds.collectAsState()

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
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)
            val selectedItems by transactionsViewModel.selectedIds.collectAsState()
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
                val tagsViewModel = hiltViewModel<TagsViewModel>()
                val tags by tagsViewModel.tagsFlat.collectAsState(initial = emptyList())

                SelectTagsDialogContent(
                    tags = tags.toImmutableList(),
                    selected = emptyList<String>().toImmutableList(),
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
                remember(backStackEntry) { navController.getBackStackEntry(TransactionsScreen.List.route) }
            val transactionsViewModel = hiltViewModel<TransactionsListViewModel>(entry)
            val selectedItems by transactionsViewModel.selectedIds.collectAsState()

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
}
