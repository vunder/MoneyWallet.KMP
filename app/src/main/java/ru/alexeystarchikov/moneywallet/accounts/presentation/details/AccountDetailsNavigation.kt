package ru.alexeystarchikov.moneywallet.accounts.presentation.details

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.accounts.AccountEditActivity
import ru.alexeystarchikov.moneywallet.accounts.AccountProjectionActivity
import ru.alexeystarchikov.moneywallet.accounts.application.AccountDetailsViewModel
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsScreen
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.DeleteAccountDialog
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.SelectCategoryDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.SelectProjectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.SelectReceiverDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.SelectTagsDialogContent
import ru.alexeystarchikov.moneywallet.transactions.domain.ActionOverSelection
import ru.alexeystarchikov.moneywallet.transactions.presentation.ChangeCategoryDialog
import ru.alexeystarchikov.moneywallet.transactions.presentation.ChangeProjectDialog
import ru.alexeystarchikov.moneywallet.transactions.presentation.ChangeReceiverDialog
import ru.alexeystarchikov.moneywallet.transactions.presentation.RemoveLocationDataDialog
import ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs.ChangeTagsDialog
import ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs.ClearProjectDialogContent
import ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs.ClearReceiverDialogContent
import ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs.ClearTagsDialogContent
import ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs.DeleteSelectedDialogContent
import ru.alexeystarchikov.moneywallet.transactions.presentation.dialogs.MarkSelectedAsConfirmedDialogContent
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailsNavigation(
    modifier: Modifier = Modifier,
    accountId: UUID,
    navController: NavHostController,
    onNavigateBack: () -> Unit
) {
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = AccountDetailsScreen.Details.route
    ) {
        composable(route = AccountDetailsScreen.Details.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route) }
            val viewModel = hiltViewModel<AccountDetailsViewModel>(entry)
            viewModel.setAccountId(accountId)
            val selectedItems by viewModel.selectedIds.collectAsState()

            val localContext = LocalContext.current

            AccountDetailsScreen(
                viewModel = viewModel,
                onNavigateBack = onNavigateBack,
                onActionOverSelection = {
                    when (it) {
                        ActionOverSelection.Confirm ->
                            navController.navigate(AccountDetailsScreen.Confirm.route)

                        ActionOverSelection.Delete ->
                            navController.navigate(AccountDetailsScreen.Delete.route)

                        ActionOverSelection.Duplicate -> {
//                            navController.navigate(AccountDetailsScreen.Duplicate.route)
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
//                            navController.navigate(AccountDetailsScreen.Schedule.route)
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
                            navController.navigate(AccountDetailsScreen.ClearReceiver.route)

                        ActionOverSelection.ChangeReceiver ->
                            navController.navigate(AccountDetailsScreen.ChangeReceiver.route)

                        ActionOverSelection.ChangeCategory ->
                            navController.navigate(AccountDetailsScreen.ChangeCategory.route)

                        ActionOverSelection.ChangeProject ->
                            navController.navigate(AccountDetailsScreen.ChangeProject.route)

                        ActionOverSelection.ClearProject ->
                            navController.navigate(AccountDetailsScreen.ClearProject.route)

                        ActionOverSelection.ClearTags ->
                            navController.navigate(AccountDetailsScreen.ClearTags.route)

                        ActionOverSelection.ChangeTags ->
                            navController.navigate(AccountDetailsScreen.ChangeTags.route)

                        ActionOverSelection.RemoveLocationData ->
                            navController.navigate(AccountDetailsScreen.RemoveLocationData.route)
                    }
                },
                onMatchBalance = { navController.navigate(AccountDetailsScreen.MatchBalanceConfirmation.route) },
                onProjection = {
                    localContext.startActivity(
                        AccountProjectionActivity.newIntent(
                            localContext,
                            accountId
                        )
                    )
                },
                onEdit = { accountType ->
                    val accountEditIntent =
                        AccountEditActivity.newIntent(localContext, accountId, accountType)
                    localContext.startActivity(accountEditIntent)
                },
                onDelete = { name ->
                    navController.navigate(
                        AccountDetailsScreen.RemoveAccount.delete(name)
                    )
                }
            )
        }

        dialog(route = AccountDetailsScreen.Confirm.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route) }
            val accountDetailsViewModel = hiltViewModel<AccountDetailsViewModel>(entry)
            val selectedItems by accountDetailsViewModel.selectedIds.collectAsState()

            MarkSelectedAsConfirmedDialogContent(
                count = selectedItems.size,
                onConfirm = {
                    accountDetailsViewModel.maskSelectedAsConfirmed()
                    navController.popBackStack()
                },
                onDismiss = { navController.popBackStack() }
            )
        }

        dialog(route = AccountDetailsScreen.Delete.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route) }
            val accountDetailsViewModel = hiltViewModel<AccountDetailsViewModel>(entry)
            val selectedItems by accountDetailsViewModel.selectedIds.collectAsState()
            val localContext = LocalContext.current

            DeleteSelectedDialogContent(
                count = selectedItems.size,
                onConfirm = {
                    accountDetailsViewModel.deleteSelected()
                    WidgetHelper.updateAllWidgets(localContext)
                    navController.popBackStack()
                },
                onDismiss = { navController.popBackStack() }
            )
        }

//        dialog(route = AccountDetailsScreen.Duplicate.route) { backStackEntry ->}
//        dialog(route = AccountDetailsScreen.Schedule.route) { backStackEntry ->}

        dialog(route = AccountDetailsScreen.ClearReceiver.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route) }
            val accountDetailsViewModel = hiltViewModel<AccountDetailsViewModel>(entry)
            val selectedItems by accountDetailsViewModel.selectedIds.collectAsState()

            ClearReceiverDialogContent(
                count = selectedItems.size,
                onConfirm = {
                    accountDetailsViewModel.clearReceiverForSelected()
                    navController.popBackStack()
                },
                onDismiss = { navController.popBackStack() }
            )
        }

        dialog(route = AccountDetailsScreen.ChangeReceiver.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route) }
            val accountDetailsViewModel = hiltViewModel<AccountDetailsViewModel>(entry)
            val selectedItems by accountDetailsViewModel.selectedIds.collectAsState()
            var confirmationDialog by remember { mutableStateOf(false) }
            var selectedReceiver by remember { mutableStateOf<Receiver?>(null) }

            if (confirmationDialog) {
                if (selectedReceiver == null) {
                    navController.popBackStack()
                } else {
                    ChangeReceiverDialog(
                        name = selectedReceiver!!.name,
                        count = selectedItems.size,
                        onConfirm = {
                            accountDetailsViewModel.changeReceiverForSelected(selectedReceiver!!.id)
                            navController.popBackStack()
                        },
                        onDismiss = { navController.popBackStack() }
                    )
                }
            } else {
                val receiversViewModel = hiltViewModel<ReceiversViewModel>()
                val receivers by receiversViewModel.receivers.collectAsState(initial = emptyList())

                SelectReceiverDialogContent(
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

        dialog(route = AccountDetailsScreen.ChangeCategory.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route) }
            val accountDetailsViewModel = hiltViewModel<AccountDetailsViewModel>(entry)
            val selectedItems by accountDetailsViewModel.selectedIds.collectAsState()
            var confirmationDialog by remember { mutableStateOf(false) }
            var selectedCategory by remember { mutableStateOf<Category?>(null) }

            if (confirmationDialog) {
                if (selectedCategory == null) {
                    navController.popBackStack()
                } else {
                    ChangeCategoryDialog(
                        name = selectedCategory!!.fullName ?: selectedCategory!!.name,
                        count = selectedItems.size,
                        onConfirm = {
                            navController.popBackStack()
                            accountDetailsViewModel.changeCategoryForSelected(selectedCategory!!.id)
                        },
                        onDismiss = { navController.popBackStack() }
                    )
                }
            } else {
                val categoriesViewModel = hiltViewModel<CategorySelectViewModel>()
                val topCategories by categoriesViewModel.topFrequentCategories.collectAsState(
                    initial = emptyList()
                )
                val categories by categoriesViewModel.categories.collectAsState(initial = emptyList())

                SelectCategoryDialogContent(
                    topCategories = topCategories.toImmutableList(),
                    categories = categories.toImmutableList(),
                    onQueryChange = { categoriesViewModel.setFilter(it) },
                    onSelected = { category ->
                        selectedCategory = category
                        confirmationDialog = true
                    },
                    isSearchActive = categoriesViewModel.activateCategorySearch
                )
            }
        }

        dialog(route = AccountDetailsScreen.ClearProject.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route) }
            val accountDetailsViewModel = hiltViewModel<AccountDetailsViewModel>(entry)
            val selectedItems by accountDetailsViewModel.selectedIds.collectAsState()

            ClearProjectDialogContent(
                count = selectedItems.size,
                onConfirm = {
                    accountDetailsViewModel.clearProjectForSelected()
                    navController.popBackStack()
                },
                onDismiss = { navController.popBackStack() }
            )
        }

        dialog(route = AccountDetailsScreen.ChangeProject.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route) }
            val accountDetailsViewModel = hiltViewModel<AccountDetailsViewModel>(entry)
            val selectedItems by accountDetailsViewModel.selectedIds.collectAsState()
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
                            accountDetailsViewModel.changeProjectForSelected(selectedProject!!.id)
                            navController.popBackStack()
                        },
                        onDismiss = { navController.popBackStack() }
                    )
                }
            } else {
                val projectsViewModel = hiltViewModel<ProjectsViewModel>()
                val projects by projectsViewModel.projectsTree.collectAsState(initial = emptyList())

                SelectProjectDialogContent(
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

        dialog(route = AccountDetailsScreen.ClearTags.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route) }
            val accountDetailsViewModel = hiltViewModel<AccountDetailsViewModel>(entry)
            val selectedItems by accountDetailsViewModel.selectedIds.collectAsState()

            ClearTagsDialogContent(
                count = selectedItems.size,
                onConfirm = {
                    accountDetailsViewModel.clearTagsForSelected()
                    navController.popBackStack()
                },
                onDismiss = { navController.popBackStack() }
            )
        }

        dialog(route = AccountDetailsScreen.ChangeTags.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route) }
            val accountDetailsViewModel = hiltViewModel<AccountDetailsViewModel>(entry)
            val selectedItems by accountDetailsViewModel.selectedIds.collectAsState()
            var confirmationDialog by remember { mutableStateOf(false) }
            val selectedTags = remember { mutableStateListOf<String>() }

            if (confirmationDialog) {
                ChangeTagsDialog(
                    names = selectedTags.joinToString(", "),
                    count = selectedItems.size,
                    onConfirm = {
                        accountDetailsViewModel.changeTagsForSelected(selectedTags)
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

        dialog(route = AccountDetailsScreen.RemoveLocationData.route) { backStackEntry ->
            val entry =
                remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route) }
            val accountDetailsViewModel = hiltViewModel<AccountDetailsViewModel>(entry)
            val selectedItems by accountDetailsViewModel.selectedIds.collectAsState()

            RemoveLocationDataDialog(
                count = selectedItems.size,
                onConfirm = {
                    accountDetailsViewModel.removeLocationForSelected()
                    navController.popBackStack()
                },
                onDismiss = { navController.popBackStack() }
            )
        }

        dialog(
            route = AccountDetailsScreen.RemoveAccount.route + "/{name}",
            arguments = listOf(
                navArgument("name") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val accountName = backStackEntry.arguments?.getString("name") ?: ""
            val accountDetailsViewModel =
                hiltViewModel<AccountDetailsViewModel>(navController.previousBackStackEntry!!)
            val localContext = LocalContext.current

            DeleteAccountDialog(
                accountName = accountName,
                onDismiss = { navController.popBackStack() },
                onConfirm = {
                    navController.popBackStack()
                    onNavigateBack()
                    accountDetailsViewModel.deleteAccount(accountId, localContext)
                }
            )
        }

        dialog(route = AccountDetailsScreen.MatchBalanceConfirmation.route) {
            AccountBalanceMatchDialog(
                onDismiss = { navController.popBackStack() },
                onConfirm = {
                    navController.navigate(AccountDetailsScreen.MatchBalanceAmountDialog.route) {
                        popUpTo(AccountDetailsScreen.Details.route)
                    }
                }
            )
        }

        dialog(route = AccountDetailsScreen.MatchBalanceAmountDialog.route) {
            val accountDetailsViewModel =
                hiltViewModel<AccountDetailsViewModel>(navController.previousBackStackEntry!!)
            val account by accountDetailsViewModel.accountRaw.collectAsState()

            if (account.currency != Currency.UNKNOWN) {
                val amountViewModel = hiltViewModel<AmountViewModel>()
                amountViewModel.setup(
                    account.account.balance!!.round(MathContext(account.currency.digits * 2)),
                    account.currency.id,
                    account.account.balance!! <= BigDecimal.ZERO,
                    NegativeSignUsage.DontCare
                )
                BasicAlertDialog(onDismissRequest = { navController.popBackStack() }) {
                    AmountSelectDialogContent(
                        viewModel = amountViewModel,
                        onDismiss = { navController.popBackStack() },
                        onAmountSelected = {
                            amountViewModel.equals()
                            navController.navigate(
                                AccountDetailsScreen.MatchBalanceApplyDialog.amount(
                                    amountViewModel.currentNumber
                                )
                            ) {
                                popUpTo(AccountDetailsScreen.Details.route)
                            }
                        }
                    )
                }
            }
        }

        dialog(
            route = AccountDetailsScreen.MatchBalanceApplyDialog.route + "/{base}/{scale}",
            arguments = listOf(
                navArgument("base") {
                    type = NavType.StringType
                },
                navArgument("scale") {
                    type = NavType.IntType
                }
            )
        ) {
            val base = BigInteger(it.arguments?.getString("base") ?: "0")
            val scale = it.arguments?.getInt("scale") ?: 2
            val accountDetailsViewModel =
                hiltViewModel<AccountDetailsViewModel>(navController.previousBackStackEntry!!)
            val account by accountDetailsViewModel.accountRaw.collectAsState()

            val value = BigDecimal(base, scale)
            val difference = value.subtract(account.account.balance!!)
            val diff = difference
                .scaleByPowerOfTen(account.currency.digits)
                .abs()
            if (diff > BigDecimal.ONE) {
                val localContext = LocalContext.current
                AlertDialog(
                    title = { Text(stringResource(id = R.string.account_details_matching_balance)) },
                    text = {
                        Text(
                            stringResource(
                                id = R.string.account_details_matching_balance_create_transaction,
                                account.currency.amountToText(difference),
                                account.account.name,
                                account.currency.amountToText(value)
                            )
                        )
                    },
                    onDismissRequest = { navController.popBackStack() },
                    confirmButton = {
                        TextButton(onClick = {
                            accountDetailsViewModel.matchBalanceTo(
                                account.account,
                                difference,
                                localContext.getString(R.string.account_details_matching_balance)
                            )
                            WidgetHelper.updateAllWidgets(localContext)
                            navController.popBackStack()
                        }) {
                            Text(stringResource(id = R.string.dialog_yes))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { navController.popBackStack() }) {
                            Text(stringResource(id = R.string.dialog_no))
                        }
                    }
                )
            } else {
                AlertDialog(
                    title = { Text(stringResource(id = R.string.account_details_matching_balance)) },
                    text = {
                        Text(
                            stringResource(
                                id = R.string.account_details_matching_balance_nothing_to_match,
                                "",
                                account.currency.amountToText(value),
                                account.account.name,
                                account.currency.amountToText(account.account.balance)
                            )
                        )
                    },
                    onDismissRequest = { navController.popBackStack() },
                    confirmButton = {
                        TextButton(onClick = { navController.popBackStack() }) {
                            Text(stringResource(id = R.string.dialog_ok))
                        }
                    }
                )
            }
        }
    }
}
