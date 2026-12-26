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
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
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
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsRoutes
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountRoutes
import ru.alexeystarchikov.moneywallet.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.roundBy
import ru.alexeystarchikov.moneywallet.extensions.stripTrailingZeros
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.DeleteAccountDialog
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.accountSharedModifiers
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.navigation.AppNavigator
import ru.alexeystarchikov.moneywallet.navigation.ListDetailPanes
import ru.alexeystarchikov.moneywallet.navigation.dialog
import ru.alexeystarchikov.moneywallet.navigation.flowScopeOwner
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

/**
 * List-detail scene key of the main screen (accounts tab) and account details (see [ListDetailPanes]).
 * The main screen has no detail placeholder, so it stays full screen until an account is opened.
 */
const val ACCOUNTS_PANES = "accounts"

@OptIn(ExperimentalMaterial3Api::class)
fun EntryProviderScope<NavKey>.accountDetailsNavigation(
    navigator: AppNavigator
) {
    entry<AccountDetailsRoutes.Details>(metadata = ListDetailPanes.detailPane(ACCOUNTS_PANES)) { route ->
        val viewModel = koinViewModel<AccountDetailsViewModel>()
        val selectedItems by viewModel.selectedIds.collectAsState(emptyList())
        val coroutineScope = rememberCoroutineScope()

        AccountDetailsScreen(
            viewModel = viewModel,
            onAddTransaction = {
                navigator.navigate(TransactionEditRoutes.Editor.toAccount(it))
            },
            onEditTransaction = {
                navigator.navigate(TransactionEditRoutes.Editor.edit(it))
            },
            onNavigateBack = { navigator.navigateUp() },
            onActionOverSelection = {
                when (it) {
                    ActionOverSelection.Confirm ->
                        navigator.navigate(AccountDetailsRoutes.Confirm)

                    ActionOverSelection.Delete ->
                        navigator.navigate(AccountDetailsRoutes.Delete)

                    ActionOverSelection.Duplicate -> {
                        navigator.navigate(
                            TransactionEditRoutes.Editor.duplicate(selectedItems.first())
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
                        navigator.navigate(AccountDetailsRoutes.ClearReceiver)

                    ActionOverSelection.ChangeReceiver ->
                        navigator.navigate(AccountDetailsRoutes.ChangeReceiver)

                    ActionOverSelection.ChangeCategory ->
                        navigator.navigate(AccountDetailsRoutes.ChangeCategory)

                    ActionOverSelection.ChangeProject ->
                        navigator.navigate(AccountDetailsRoutes.ChangeProject)

                    ActionOverSelection.ClearProject ->
                        navigator.navigate(AccountDetailsRoutes.ClearProject)

                    ActionOverSelection.ClearTags ->
                        navigator.navigate(AccountDetailsRoutes.ClearTags)

                    ActionOverSelection.ChangeTags ->
                        navigator.navigate(AccountDetailsRoutes.ChangeTags)

                    ActionOverSelection.RemoveLocationData ->
                        navigator.navigate(AccountDetailsRoutes.RemoveLocationData)
                }
            },
            onMatchBalance = { navigator.navigate(AccountDetailsRoutes.MatchBalanceConfirmation) },
            onProjection = { navigator.navigateToAccountProjection(it) },
            onSetupInterest = { account, day, hour, minute ->
                coroutineScope.launch {
                    navigator.navigate(
                        AccountDetailsRoutes.InterestSetup.setupFor(
                            account,
                            day,
                            hour,
                            minute
                        )
                    )
                }
            },
            onEdit = { navigator.navigate(AccountRoutes.Edit(it)) },
            onDelete = { id, name ->
                navigator.navigate(AccountDetailsRoutes.RemoveAccount(id, name))
            },
            sharedModifiers = accountSharedModifiers(route.accountId.toUUID())
        )
    }

    dialog<AccountDetailsRoutes.Confirm> {
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = flowScopeOwner<AccountDetailsRoutes.Details>())
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())

        MarkSelectedAsConfirmedDialogContent(
            count = selectedItems.size,
            onConfirm = {
                accountDetailsViewModel.maskSelectedAsConfirmed()
                navigator.popBackStack()
            },
            onDismiss = { navigator.popBackStack() }
        )
    }

    dialog<AccountDetailsRoutes.Delete> {
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = flowScopeOwner<AccountDetailsRoutes.Details>())
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())

        DeleteSelectedDialogContent(
            count = selectedItems.size,
            onConfirm = {
                accountDetailsViewModel.deleteSelected()
                navigator.popBackStack()
            },
            onDismiss = { navigator.popBackStack() }
        )
    }

    dialog<AccountDetailsRoutes.ClearReceiver> {
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = flowScopeOwner<AccountDetailsRoutes.Details>())
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())

        ClearReceiverDialogContent(
            count = selectedItems.size,
            onConfirm = {
                accountDetailsViewModel.clearReceiverForSelected()
                navigator.popBackStack()
            },
            onDismiss = { navigator.popBackStack() }
        )
    }

    dialog<AccountDetailsRoutes.ChangeReceiver> {
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = flowScopeOwner<AccountDetailsRoutes.Details>())
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())
        var confirmationDialog by remember { mutableStateOf(false) }
        var selectedReceiver by remember { mutableStateOf<ReceiverUiModel?>(null) }

        if (confirmationDialog) {
            if (selectedReceiver == null) {
                navigator.popBackStack()
            } else {
                ChangeReceiverDialog(
                    name = selectedReceiver!!.fullName,
                    count = selectedItems.size,
                    onConfirm = {
                        accountDetailsViewModel.changeReceiverForSelected(selectedReceiver!!.id)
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

    dialog<AccountDetailsRoutes.ChangeCategory> {
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = flowScopeOwner<AccountDetailsRoutes.Details>())
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())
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
                        accountDetailsViewModel.changeCategoryForSelected(selectedCategory!!.id)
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

    dialog<AccountDetailsRoutes.ClearProject> {
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = flowScopeOwner<AccountDetailsRoutes.Details>())
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())

        ClearProjectDialogContent(
            count = selectedItems.size,
            onConfirm = {
                accountDetailsViewModel.clearProjectForSelected()
                navigator.popBackStack()
            },
            onDismiss = { navigator.popBackStack() }
        )
    }

    dialog<AccountDetailsRoutes.ChangeProject> {
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = flowScopeOwner<AccountDetailsRoutes.Details>())
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())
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
                        accountDetailsViewModel.changeProjectForSelected(selectedProject!!.id)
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

    dialog<AccountDetailsRoutes.ClearTags> {
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = flowScopeOwner<AccountDetailsRoutes.Details>())
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())

        ClearTagsDialogContent(
            count = selectedItems.size,
            onConfirm = {
                accountDetailsViewModel.clearTagsForSelected()
                navigator.popBackStack()
            },
            onDismiss = { navigator.popBackStack() }
        )
    }

    dialog<AccountDetailsRoutes.ChangeTags> {
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = flowScopeOwner<AccountDetailsRoutes.Details>())
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())
        var confirmationDialog by remember { mutableStateOf(false) }
        val selectedTags = remember { mutableStateListOf<String>() }

        if (confirmationDialog) {
            ChangeTagsDialog(
                names = selectedTags.joinToString(", "),
                count = selectedItems.size,
                onConfirm = {
                    accountDetailsViewModel.changeTagsForSelected(selectedTags)
                    navigator.popBackStack()
                },
                onDismiss = { navigator.popBackStack() }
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
                onDismiss = { navigator.popBackStack() }
            )
        }
    }

    dialog<AccountDetailsRoutes.RemoveLocationData> {
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = flowScopeOwner<AccountDetailsRoutes.Details>())
        val selectedItems by accountDetailsViewModel.selectedIds.collectAsState(emptyList())

        RemoveLocationDataDialog(
            count = selectedItems.size,
            onConfirm = {
                accountDetailsViewModel.removeLocationForSelected()
                navigator.popBackStack()
            },
            onDismiss = { navigator.popBackStack() }
        )
    }

    dialog<AccountDetailsRoutes.RemoveAccount> { route ->
        val accountId = route.accountId.toUUID()
        val accountName = route.name
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = flowScopeOwner<AccountDetailsRoutes.Details>())

        DeleteAccountDialog(
            item = remember { mutableStateOf(accountId to accountName) },
            onDismiss = { navigator.popBackStack() },
            onConfirm = {
                navigator.popBackStack()
                navigator.popBackStack()
                accountDetailsViewModel.deleteAccount(it)
            }
        )
    }

    dialog<AccountDetailsRoutes.MatchBalanceConfirmation> {
        AccountBalanceMatchDialog(
            onDismiss = { navigator.popBackStack() },
            onConfirm = {
                navigator.navigate(
                    AccountDetailsRoutes.MatchBalanceAmount,
                    popUpTo = AccountDetailsRoutes.Details::class
                )
            }
        )
    }

    dialog<AccountDetailsRoutes.MatchBalanceAmount> {
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = flowScopeOwner<AccountDetailsRoutes.Details>())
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
            BasicAlertDialog(onDismissRequest = { navigator.popBackStack() }) {
                AmountSelectDialogContent(
                    viewModel = amountViewModel,
                    onDismiss = { navigator.popBackStack() },
                    onAmountSelected = {
                        navigator.navigate(
                            AccountDetailsRoutes.MatchBalanceApply(
                                amountViewModel.getCurrentNumber()
                            ),
                            popUpTo = AccountDetailsRoutes.Details::class
                        )
                    }
                )
            }
        }
    }

    dialog<AccountDetailsRoutes.MatchBalanceApply> {
        val value = it.value
        val accountDetailsViewModel =
            koinViewModel<AccountDetailsViewModel>(viewModelStoreOwner = flowScopeOwner<AccountDetailsRoutes.Details>())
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
                onDismissRequest = { navigator.popBackStack() },
                confirmButton = {
                    TextButton(onClick = {
                        accountDetailsViewModel.matchBalanceTo(
                            account.first,
                            difference,
                            accountDetailsMatchingBalanceString
                        )
                        navigator.popBackStack()
                    }) {
                        Text(stringResource(Res.string.dialog_yes))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { navigator.popBackStack() }) {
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
                onDismissRequest = { navigator.popBackStack() },
                confirmButton = {
                    TextButton(onClick = { navigator.popBackStack() }) {
                        Text(stringResource(Res.string.dialog_ok))
                    }
                }
            )
        }
    }

    dialog<AccountDetailsRoutes.InterestSetup> { route ->
        val accountId = route.accountId.toUUID()
        val dayValue = route.day
        val hourValue = route.hour
        val minuteValue = route.minute

        val viewModel = koinViewModel<InterestRateSetupViewModel>()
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
            onDismissRequest = { navigator.navigateUp() },
            dismissButton = {
                TextButton(onClick = { navigator.popBackStack() }) {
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
                                navigator.popBackStack()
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
