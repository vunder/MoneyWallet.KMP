package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import moneywallet.composeapp.generated.resources.baseline_arrow_back_24
import moneywallet.composeapp.generated.resources.baseline_location_on_24
import moneywallet.composeapp.generated.resources.baseline_more_vert_24
import moneywallet.composeapp.generated.resources.baseline_save_24
import moneywallet.composeapp.generated.resources.dialog_save
import moneywallet.composeapp.generated.resources.new_item
import moneywallet.composeapp.generated.resources.recurring_options_are_not_correct
import moneywallet.composeapp.generated.resources.recurring_text
import moneywallet.composeapp.generated.resources.split_sum_not_matches_transaction
import moneywallet.composeapp.generated.resources.splits_text
import moneywallet.composeapp.generated.resources.transaction_create_title
import moneywallet.composeapp.generated.resources.transaction_edit_title
import moneywallet.composeapp.generated.resources.transaction_editor_images
import moneywallet.composeapp.generated.resources.transaction_editor_reorder_fields
import moneywallet.composeapp.generated.resources.transaction_editor_unknown_account
import moneywallet.composeapp.generated.resources.transaction_remove_location
import moneywallet.composeapp.generated.resources.transaction_set_location
import moneywallet.composeapp.generated.resources.transaction_set_location_for_existing_transaction
import moneywallet.composeapp.generated.resources.transaction_text
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.application.ScanQrCodeViewModel
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.presentation.ContextMenuText
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ScheduledTransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.LocationData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitSumAmount
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitUiModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditScreen(
    viewModel: TransactionEditViewModel,
    scanViewModel: ScanQrCodeViewModel,
    onAmountChangeRequest: () -> Unit,
    onTransactionCategoryChangeRequest: () -> Unit,
    onReceiverChangeRequest: () -> Unit,
    onAccountSelectRequest: () -> Unit,
    onProjectSelectRequest: () -> Unit,
    onAddSplit: () -> Unit,
    onEditSplit: (SplitUiModel) -> Unit,
    onDuplicateSplit: (SplitUiModel) -> Unit,
    onCurrencyTransfer: () -> Unit,
    onTransactionImages: () -> Unit,
    onNavigateToFnsLogin: () -> Unit,
    onChangeLocation: (LocationData) -> Unit,
    onGoBack: (Boolean?, Boolean) -> Unit
) {
    val snackbarHostState = LocalSnackbarHostState.current

    val hasRecurring = remember { viewModel is ScheduledTransactionEditViewModel }
    val pagerState = rememberPagerState(pageCount = { if (hasRecurring) 3 else 2 })
    val showLocationRemoveDialog = remember { mutableStateOf(false) }
    LocationRemoveDialog(
        visibleState = showLocationRemoveDialog,
        onConfirm = {
            showLocationRemoveDialog.value = false
            viewModel.removeLocation()
        },
        onDismiss = {
            showLocationRemoveDialog.value = false
        }
    )

    val showFieldsReorderDialog = remember { mutableStateOf(false) }
    val fieldsOrder = viewModel.fieldsOrder.collectAsState()
    TransactionFieldsReorderDialog(
        visibleState = showFieldsReorderDialog,
        fields = fieldsOrder,
        onConfirm = {
            showFieldsReorderDialog.value = false
            viewModel.setFieldsOrder(it)
        },
        onDismiss = { showFieldsReorderDialog.value = false }
    )

    ReceiptScanResultHandler(
        status = viewModel.receiptScanState.collectAsState(),
        onNavigateToFnsLogin = onNavigateToFnsLogin
    )

    Scaffold(
        modifier = Modifier.imePadding() // for iOS
        ,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    val editMode by viewModel.editMode.collectAsState()
                    Text(
                        text = stringResource(
                            if (editMode)
                                Res.string.transaction_edit_title
                            else
                                Res.string.transaction_create_title
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onGoBack(viewModel.hasChanges.value, false) }) {
                        Icon(painterResource(Res.drawable.baseline_arrow_back_24), null)
                    }
                },
                actions = {
                    val canChangeLocation by viewModel.canChangeLocation.collectAsState()
                    AnimatedVisibility(visible = canChangeLocation) {
                        IconButton(onClick = { onChangeLocation(viewModel.getLocationData()) }) {
                            Icon(
                                painterResource(Res.drawable.baseline_location_on_24),
                                stringResource(Res.string.transaction_set_location)
                            )
                        }
                    }

                    AnimatedVisibility(visible = pagerState.currentPage == 1) {
                        IconButton(onClick = onAddSplit) {
                            Icon(
                                painterResource(Res.drawable.baseline_add_24),
                                stringResource(Res.string.new_item)
                            )
                        }
                    }

                    val hasRemain = viewModel.splitsHasRemain.collectAsState()
                    SplitSumMenu(
                        pagerState = pagerState,
                        hasRemain = hasRemain,
                        onShareRemain = viewModel::shareSplit,
                        onChangeAmount = viewModel::changeAmountToSplitSum,
                        onNewSplit = viewModel::newSplitWithExtra
                    )

                    val canSetLocation by viewModel.canSetLocation.collectAsState()
                    val canRemoveLocation by viewModel.canRemoveLocation.collectAsState()
                    val showQrScanIcon by scanViewModel.showQrScanIcon.collectAsState(false)
                    val showMenu =
                        !hasRecurring || canSetLocation || canRemoveLocation || showQrScanIcon || pagerState.currentPage == 0
                    var showDropDown by remember { mutableStateOf(false) }
                    AnimatedVisibility(visible = showMenu) {
                        IconButton(onClick = { showDropDown = true }) {
                            Icon(painterResource(Res.drawable.baseline_more_vert_24), null)
                        }
                    }
                    DropdownMenu(
                        expanded = showDropDown,
                        onDismissRequest = { showDropDown = false }
                    ) {
                        if (!hasRecurring) {
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.transaction_editor_images)) },
                                onClick = {
                                    showDropDown = false
                                    onTransactionImages()
                                }
                            )
                        }
                        if (canSetLocation) {
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.transaction_set_location_for_existing_transaction)) },
                                onClick = {
                                    showDropDown = false
                                    onChangeLocation(LocationData.NoLocation)
                                }
                            )
                        }

                        if (canRemoveLocation) {
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.transaction_remove_location)) },
                                onClick = {
                                    showDropDown = false
                                    showLocationRemoveDialog.value = true
                                }
                            )
                        }

                        if (showQrScanIcon) {
                            val hasNoAccount by viewModel.noAccounts.collectAsState(initial = true)
                            ScanQrCodeMenuItemComponent(
                                showQrButton = showQrScanIcon,
                                hasNoAccounts = hasNoAccount
                            ) {
                                showDropDown = false
                            }
                        }

                        if (pagerState.currentPage == 0) {
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(Res.string.transaction_editor_reorder_fields)) },
                                onClick = {
                                    showDropDown = false
                                    showFieldsReorderDialog.value = true
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            val coroutineScope = rememberCoroutineScope()
            val saving = remember { mutableStateOf(false) }

            FloatingActionButton(onClick = {
                coroutineScope.launch {
                    if (viewModel.splitsSum.first() !is SplitSumAmount.Normal) {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = getString(Res.string.split_sum_not_matches_transaction),
                            duration = SnackbarDuration.Long,
                            withDismissAction = true
                        )
                        pagerState.animateScrollToPage(1)
                    } else if (viewModel is ScheduledTransactionEditViewModel && !viewModel.isScheduleCorrect()) {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = getString(Res.string.recurring_options_are_not_correct),
                            duration = SnackbarDuration.Long,
                            withDismissAction = true
                        )
                        pagerState.animateScrollToPage(2)
                    } else if (viewModel.isCurrencyTransfer) {
                        onCurrencyTransfer()
                    } else if (viewModel.sourceAccount.first().first == Account.UNKNOWN) {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = getString(Res.string.transaction_editor_unknown_account),
                            duration = SnackbarDuration.Long,
                            withDismissAction = true
                        )
                    } else if (!saving.value) {
                        saving.value = true
                        val hadChanges = viewModel.save()
                        onGoBack(hadChanges, true)
                    }
                }
            }) {
                Icon(
                    painterResource(Res.drawable.baseline_save_24),
                    stringResource(Res.string.dialog_save)
                )
            }
        }
    ) { contentPadding ->
        Column(modifier = Modifier.padding(contentPadding)) {
            val coroutineScope = rememberCoroutineScope()

            SecondaryTabRow(selectedTabIndex = pagerState.currentPage) {
                Tab(
                    text = { Text(stringResource(Res.string.transaction_text)) },
                    selected = pagerState.currentPage == 0,
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(0)
                        }
                    }
                )
                Tab(
                    text = { Text(stringResource(Res.string.splits_text)) },
                    selected = pagerState.currentPage == 1,
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(1)
                        }
                    }
                )
                if (hasRecurring) {
                    Tab(
                        text = { Text(stringResource(Res.string.recurring_text)) },
                        selected = pagerState.currentPage == 2,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(2)
                            }
                        }
                    )
                }
            }

            val focusManager = LocalFocusManager.current
            LaunchedEffect(pagerState.currentPage) {
                focusManager.clearFocus()
            }

            HorizontalPager(state = pagerState) { page ->
                when (page) {
                    0 -> {
                        TransactionEditParametersScreen(
                            modifier = Modifier.fillMaxSize(),
                            viewModel = viewModel,
                            onAmountChangeRequest = onAmountChangeRequest,
                            onCategoryChangeRequest = onTransactionCategoryChangeRequest,
                            onReceiverChangeRequest = onReceiverChangeRequest,
                            onAccountSelectRequest = onAccountSelectRequest,
                            onProjectSelectRequest = onProjectSelectRequest
                        )
                    }

                    1 -> {
                        TransactionEditSplitScreen(
                            modifier = Modifier.fillMaxSize(),
                            viewModel = viewModel,
                            onSplitClick = onEditSplit,
                            onSplitDelete = viewModel::deleteSplit,
                            onSplitDuplicate = onDuplicateSplit
                        )
                    }

                    2 -> {
                        TransactionEditRecurringScreen(
                            modifier = Modifier.fillMaxSize(),
                            viewModel = viewModel as ScheduledTransactionEditViewModel
                        )
                    }
                }
            }
        }
    }
}
