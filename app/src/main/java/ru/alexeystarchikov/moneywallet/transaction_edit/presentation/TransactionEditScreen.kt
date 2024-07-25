package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.application.ScanQrCodeViewModel
import ru.alexeystarchikov.moneywallet.map.LocationSelectionDialogFragmentBase
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ScheduledTransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.LocationData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitSumAmount
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitUiModel
import ru.alexeystarchikov.moneywallet.transactions.presentation.ContextMenuText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditScreen(
    viewModel: TransactionEditViewModel1,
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
    onGoBack: () -> Unit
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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    val editMode by viewModel.editMode.collectAsState()
                    Text(
                        text = stringResource(id = if (editMode) R.string.transaction_edit_title else R.string.transaction_create_title),
                        maxLines = 1,
                        softWrap = false
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Default.ArrowBack, null)
                    }
                },
                actions = {
                    val localContext = LocalContext.current
                    val canChangeLocation by viewModel.canChangeLocation.collectAsState()
                    AnimatedVisibility(visible = canChangeLocation) {
                        IconButton(onClick = {
                            val (transactionLatitude, transactionLongitude) = when (val state =
                                viewModel.getLocationData()) {
                                is LocationData.Value -> state.lat to state.lon
                                is LocationData.ManualValue -> state.lat to state.lon
                                else -> null to null
                            }
                            val dialog = LocationSelectionDialogFragmentBase.newInstance(
                                latitude = transactionLatitude,
                                longitude = transactionLongitude,
                                temp = transactionLatitude == null && transactionLongitude == null
                            )
                            dialog.setOnLocationSelectionDialogListener { lt, ln ->
                                viewModel.setManualLocation(lt, ln)
                            }
                            dialog.show(
                                (localContext as FragmentActivity).supportFragmentManager,
                                "LocationSelectionDialog"
                            )
                        }) {
                            Icon(
                                Icons.Default.LocationOn,
                                stringResource(id = R.string.transaction_set_location)
                            )
                        }
                    }

                    AnimatedVisibility(visible = pagerState.currentPage == 1) {
                        IconButton(onClick = onAddSplit) {
                            Icon(Icons.Default.Add, stringResource(id = R.string.new_item))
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
                    val showQrScanIcon by scanViewModel.showQrScanIcon.collectAsState()
                    val showMenu =
                        !hasRecurring || canSetLocation || canRemoveLocation || showQrScanIcon || pagerState.currentPage == 0
                    var showDropDown by remember { mutableStateOf(false) }
                    AnimatedVisibility(visible = showMenu) {
                        IconButton(onClick = { showDropDown = true }) {
                            Icon(Icons.Default.MoreVert, null)
                        }
                    }
                    DropdownMenu(
                        expanded = showDropDown,
                        onDismissRequest = { showDropDown = false }
                    ) {
                        if (!hasRecurring) {
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(id = R.string.transaction_editor_images)) },
                                onClick = {
                                    showDropDown = false
                                    onTransactionImages()
                                }
                            )
                        }
                        if (canSetLocation) {
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(id = R.string.transaction_set_location_for_existing_transaction)) },
                                onClick = {
                                    showDropDown = false
                                    val (transactionLatitude, transactionLongitude) = when (val d =
                                        viewModel.getLocationData()) {
                                        is LocationData.ManualValue -> d.lat to d.lon
                                        is LocationData.Value -> d.lat to d.lon
                                        else -> null to null
                                    }
                                    val dialog = LocationSelectionDialogFragmentBase.newInstance(
                                        latitude = transactionLatitude,
                                        longitude = transactionLongitude
                                    )
                                    dialog.setOnLocationSelectionDialogListener { lt, ln ->
                                        viewModel.setManualLocation(lt, ln)
                                    }
                                    dialog.show(
                                        (localContext as FragmentActivity).supportFragmentManager,
                                        "LocationSelectionDialog"
                                    )
                                }
                            )
                        }

                        if (canRemoveLocation) {
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(id = R.string.transaction_remove_location)) },
                                onClick = {
                                    showDropDown = false
                                    showLocationRemoveDialog.value = true
                                }
                            )
                        }

                        ScanQrCodeMenuItemComponent(scanViewModel) {
                            showDropDown = false
                        }

                        if (pagerState.currentPage == 0) {
                            DropdownMenuItem(
                                text = { ContextMenuText(stringResource(id = R.string.transaction_editor_reorder_fields)) },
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
            val localContext = LocalContext.current

            FloatingActionButton(onClick = {
                if (viewModel.splitsSum.value !is SplitSumAmount.Normal) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            message = localContext.getString(R.string.split_sum_not_matches_transaction),
                            duration = SnackbarDuration.Long,
                            withDismissAction = true
                        )
                        pagerState.animateScrollToPage(1)
                    }
                } else if (viewModel is ScheduledTransactionEditViewModel && !viewModel.isScheduleCorrect()) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            message = localContext.getString(R.string.recurring_options_are_not_correct),
                            duration = SnackbarDuration.Long,
                            withDismissAction = true
                        )
                        pagerState.animateScrollToPage(2)
                    }
                } else if (viewModel.isCurrencyTransfer) {
                    onCurrencyTransfer()
                } else {
                    viewModel.save()
                    coroutineScope.launch {
                        delay(50)
                        onGoBack()
                    }
                }
            }) {
                Icon(Icons.Default.Save, stringResource(id = R.string.dialog_save))
            }
        }
    ) { contentPadding ->
        Column(modifier = Modifier.padding(contentPadding)) {
            val coroutineScope = rememberCoroutineScope()

            TabRow(selectedTabIndex = pagerState.currentPage) {
                Tab(
                    text = { Text(stringResource(id = R.string.transaction_text)) },
                    selected = pagerState.currentPage == 0,
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(0)
                        }
                    }
                )
                Tab(
                    text = { Text(stringResource(id = R.string.splits_text)) },
                    selected = pagerState.currentPage == 1,
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(1)
                        }
                    }
                )
                if (hasRecurring) {
                    Tab(
                        text = { Text(stringResource(id = R.string.recurring_text)) },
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