package ru.alexeystarchikov.moneywallet.accounts.presentation.details

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.InputChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.savedstate.read
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.TimeText
import moneywallet.composeapp.generated.resources.account_details_interest_pay_day
import moneywallet.composeapp.generated.resources.account_details_interest_setup
import moneywallet.composeapp.generated.resources.account_details_matching_balance
import moneywallet.composeapp.generated.resources.account_details_matching_balance_create_transaction
import moneywallet.composeapp.generated.resources.account_details_matching_balance_nothing_to_match
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_no
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.dialog_yes
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.AccountDetailsViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.InterestRateSetupViewModel
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsScreen
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountRoutes
import ru.alexeystarchikov.moneywallet.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.extensions.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.getUuidOrNull
import ru.alexeystarchikov.moneywallet.extensions.roundBy
import ru.alexeystarchikov.moneywallet.extensions.stripTrailingZeros
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.DeleteAccountDialog
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.CategoryAndAccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ProjectSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReceiverSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.SelectTagsDialogContent
import ru.alexeystarchikov.moneywallet.projection.navigateToAccountProjection
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes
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

@OptIn(ExperimentalMaterial3Api::class)
fun NavGraphBuilder.accountDetailsNavigation(
    navController: NavHostController
) {
    composable(
        route = AccountDetailsScreen.Details.route + "/{accountId}",
        deepLinks = listOf(navDeepLink {
            uriPattern = "mwapp://${AccountDetailsScreen.Details.route}/{accountId}"
        }),
        arguments = listOf(navArgument("accountId") { type = NavType.StringType })
    ) { backStackEntry ->
        val viewModel = koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = backStackEntry)
        val selectedItems by viewModel.selectedIds.collectAsState(emptyList())
        val coroutineScope = rememberCoroutineScope()

        AccountDetailsScreen(
            viewModel = viewModel,
            onAddTransaction = {
                navController.navigate(TransactionEditRoutes.Editor.toAccount(it))
            },
            onEditTransaction = {
                navController.navigate(TransactionEditRoutes.Editor.edit(it))
            },
            onNavigateBack = { navController.navigateUp() },
            onActionOverSelection = {
                when (it) {
                    ActionOverSelection.Confirm ->
                        navController.navigate(AccountDetailsScreen.Confirm.route)

                    ActionOverSelection.Delete ->
                        navController.navigate(AccountDetailsScreen.Delete.route)

                    ActionOverSelection.Duplicate -> {
                        navController.navigate(
                            TransactionEditRoutes.Editor.duplicate(selectedItems.first())
                        )
                        viewModel.clearSelectedIds()
                    }

                    ActionOverSelection.Schedule -> {
                        navController.navigate(
                            TransactionEditRoutes.Editor.scheduleRegular(
                                selectedItems.first()
                            )
                        )
                        viewModel.clearSelectedIds()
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
            onProjection = { navController.navigateToAccountProjection(it) },
            onSetupInterest = { account, day, hour, minute ->
                coroutineScope.launch {
                    navController.navigate(
                        AccountDetailsScreen.AccountInterestSetup.setupFor(
                            account,
                            day,
                            hour,
                            minute
                        )
                    )
                }
            },
            onEdit = { navController.navigate(AccountRoutes.Edit(it)) },
            onDelete = { id, name ->
                navController.navigate(AccountDetailsScreen.RemoveAccount.delete(id, name))
            }
        )
    }

    dialog(route = AccountDetailsScreen.Confirm.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route + "/{accountId}") }
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = entry)
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())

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
            remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route + "/{accountId}") }
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = entry)
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())

        DeleteSelectedDialogContent(
            count = selectedItems.size,
            onConfirm = {
                accountDetailsViewModel.deleteSelected()
                navController.popBackStack()
            },
            onDismiss = { navController.popBackStack() }
        )
    }

//        dialog(route = AccountDetailsScreen.Duplicate.route) { backStackEntry ->}
//        dialog(route = AccountDetailsScreen.Schedule.route) { backStackEntry ->}

    dialog(route = AccountDetailsScreen.ClearReceiver.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route + "/{accountId}") }
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = entry)
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())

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
            remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route + "/{accountId}") }
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = entry)
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())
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
                        accountDetailsViewModel.changeReceiverForSelected(selectedReceiver!!.id)
                        navController.popBackStack()
                    },
                    onDismiss = { navController.popBackStack() }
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

    dialog(route = AccountDetailsScreen.ChangeCategory.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route + "/{accountId}") }
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = entry)
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())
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
                        accountDetailsViewModel.changeCategoryForSelected(selectedCategory!!.id)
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

    dialog(route = AccountDetailsScreen.ClearProject.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route + "/{accountId}") }
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = entry)
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())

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
            remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route + "/{accountId}") }
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = entry)
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())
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

    dialog(route = AccountDetailsScreen.ClearTags.route) { backStackEntry ->
        val entry =
            remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route + "/{accountId}") }
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = entry)
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())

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
            remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route + "/{accountId}") }
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = entry)
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())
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
            val tagsViewModel = koinViewModel<TagsViewModel>()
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
            remember(backStackEntry) { navController.getBackStackEntry(AccountDetailsScreen.Details.route + "/{accountId}") }
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = entry)
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())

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
        route = AccountDetailsScreen.RemoveAccount.route + "/{accountId}/{name}",
        arguments = listOf(
            navArgument("accountId") {
                type = NavType.StringType
            },
            navArgument("name") {
                type = NavType.StringType
            }
        )
    ) { backStackEntry ->
        val accountId =
            backStackEntry.arguments?.read { getUuidOrNull("accountId") } ?: emptyGuid()
        val accountName = backStackEntry.arguments?.read { getStringOrNull("name") } ?: ""
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)

        DeleteAccountDialog(
            item = remember { mutableStateOf(accountId to accountName) },
            onDismiss = { navController.popBackStack() },
            onConfirm = {
                navController.popBackStack()
                navController.popBackStack()
                accountDetailsViewModel.deleteAccount(it)
            }
        )
    }

    dialog(route = AccountDetailsScreen.MatchBalanceConfirmation.route) {
        AccountBalanceMatchDialog(
            onDismiss = { navController.popBackStack() },
            onConfirm = {
                navController.navigate(AccountDetailsScreen.MatchBalanceAmountDialog.route) {
                    popUpTo(AccountDetailsScreen.Details.route + "/{accountId}")
                }
            }
        )
    }

    dialog(route = AccountDetailsScreen.MatchBalanceAmountDialog.route) {
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)
        val account by accountDetailsViewModel.accountRaw.collectAsState()

        if (account.second != Currency.UNKNOWN) {
            val amountViewModel = koinViewModel<AmountViewModel>()
            val amountValue = account.first.balance?.let {
                val exponent = it.exponent
                val sv = it.moveDecimalPoint(account.second.digits.toLong() * 2)
                val bi = sv.toBigInteger()
                val nv = BigDecimal.fromBigIntegerWithExponent(bi, exponent)
                    .stripTrailingZeros()
                nv
            } ?: BigDecimal.zero()
            amountViewModel.setup(
                amountValue,
                account.second.digits,
                amountValue <= BigDecimal.ZERO
            )
            BasicAlertDialog(onDismissRequest = { navController.popBackStack() }) {
                AmountSelectDialogContent(
                    viewModel = amountViewModel,
                    onDismiss = { navController.popBackStack() },
                    onAmountSelected = {
                        navController.navigate(
                            AccountDetailsScreen.MatchBalanceApplyDialog.amount(
                                amountViewModel.getCurrentNumber()
                            )
                        ) {
                            popUpTo(AccountDetailsScreen.Details.route + "/{accountId}")
                        }
                    }
                )
            }
        }
    }

    dialog(
        route = AccountDetailsScreen.MatchBalanceApplyDialog.route + "/{amount}",
        arguments = listOf(
            navArgument("amount") {
                type = NavType.StringType
            }
        )
    ) {
        val value =
            it.arguments?.read { getStringOrNull("amount")?.convertToBigDecimal() }
                ?: BigDecimal.zero()
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)
        val account by accountDetailsViewModel.accountRaw.collectAsState()

        val difference = value.subtract(account.first.balance!!)
        val diff = difference
            .roundBy(account.second.digits)
            .abs()
        if (diff > BigDecimal.ONE) {
            val accountDetailsMatchingBalanceString =
                stringResource(Res.string.account_details_matching_balance)
            AlertDialog(
                title = { Text(stringResource(Res.string.account_details_matching_balance)) },
                text = {
                    Text(
                        stringResource(
                            Res.string.account_details_matching_balance_create_transaction,
                            difference.formatWith(currentPlatform, account.second, true),
                            account.first.name,
                            value.formatWith(currentPlatform, account.second, true)
                        )
                    )
                },
                onDismissRequest = { navController.popBackStack() },
                confirmButton = {
                    TextButton(onClick = {
                        accountDetailsViewModel.matchBalanceTo(
                            account.first,
                            difference,
                            accountDetailsMatchingBalanceString
                        )
                        navController.popBackStack()
                    }) {
                        Text(stringResource(Res.string.dialog_yes))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { navController.popBackStack() }) {
                        Text(stringResource(Res.string.dialog_no))
                    }
                }
            )
        } else {
            AlertDialog(
                title = { Text(stringResource(Res.string.account_details_matching_balance)) },
                text = {
                    Text(
                        stringResource(
                            Res.string.account_details_matching_balance_nothing_to_match,
                            "",
                            value.formatWith(currentPlatform, account.second, true),
                            account.first.name,
                            account.first.balance.formatWith(currentPlatform, account.second, true)
                        )
                    )
                },
                onDismissRequest = { navController.popBackStack() },
                confirmButton = {
                    TextButton(onClick = { navController.popBackStack() }) {
                        Text(stringResource(Res.string.dialog_ok))
                    }
                }
            )
        }
    }

    dialog(
        route = AccountDetailsScreen.AccountInterestSetup.routeTemplate,
        arguments = listOf(
            navArgument("accountId") { type = NavType.StringType },
            navArgument("day") {
                type = NavType.IntType
                defaultValue = 0
            },
            navArgument("hour") {
                type = NavType.IntType
                defaultValue = 23
            },
            navArgument("minute") {
                type = NavType.IntType
                defaultValue = 59
            }
        )
    ) { backStackEntry ->
        val accountId = backStackEntry.arguments?.read { getUuidOrNull("accountId") } ?: emptyGuid()
        val dayValue = backStackEntry.arguments?.read { getIntOrNull("day") } ?: 0
        val hourValue = backStackEntry.arguments?.read { getIntOrNull("hour") } ?: 23
        val minuteValue = backStackEntry.arguments?.read { getIntOrNull("minute") } ?: 59

        val viewModel =
            koinViewModel<InterestRateSetupViewModel>(viewModelStoreOwner = backStackEntry)
        val day = remember { mutableIntStateOf(dayValue) }
        val timeState = rememberTimePickerState(
            initialHour = hourValue,
            initialMinute = minuteValue
        )
        val coroutineScope = rememberCoroutineScope()

        AlertDialog(
            properties = DialogProperties(dismissOnClickOutside = false),
            title = { Text(stringResource(Res.string.account_details_interest_setup)) },
            text = {
                Column {
                    Text(stringResource(Res.string.account_details_interest_pay_day))
                    val listState = rememberLazyListState()
                    LaunchedEffect(Unit) {
                        val scrollIndex = when {
                            day.intValue <= 2 -> 0
                            day.intValue in 3..27 -> day.intValue - 2
                            else -> 30
                        }
                        listState.scrollToItem(scrollIndex)
                    }
                    LazyRow(
                        state = listState,
                        modifier = Modifier.draggable(
                            orientation = Orientation.Horizontal,
                            state = rememberDraggableState { delta ->
                                coroutineScope.launch {
                                    listState.scrollBy(-delta)
                                }
                            }
                        )
                    ) {
                        item {
                            InputChip(
                                selected = day.intValue == 0,
                                label = { Text("NONE") },
                                onClick = { day.intValue = 0 }
                            )
                        }
                        items(count = 31) { index ->
                            InputChip(
                                selected = day.intValue == index + 1,
                                label = { Text((index + 1).toString()) },
                                onClick = { day.intValue = index + 1 }
                            )
                        }
                    }
                    Text(stringResource(Res.string.TimeText))
                    TimePicker(timeState)
                }
            },
            onDismissRequest = { navController.navigateUp() },
            dismissButton = {
                TextButton(onClick = { navController.popBackStack() }) {
                    Text(stringResource(Res.string.dialog_cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setupInterestRatePayments(
                            accountId,
                            day.intValue,
                            timeState.hour,
                            timeState.minute
                        ) {
                            coroutineScope.launch {
                                navController.popBackStack()
                            }
                        }
                    },
                    enabled = day.intValue != dayValue
                            || (day.intValue != 0
                            && timeState.hour != hourValue
                            && timeState.minute != minuteValue)
                ) { Text(stringResource(Res.string.dialog_ok)) }
            }
        )
    }
}
