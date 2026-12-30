package ru.alexeystarchikov.moneywallet.accounts.presentation.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.paging.compose.collectAsLazyPagingItems
import com.preat.peekaboo.image.picker.toImageBitmap
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onEach
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import moneywallet.composeapp.generated.resources.baseline_arrow_back_24
import moneywallet.composeapp.generated.resources.baseline_clear_24
import moneywallet.composeapp.generated.resources.search
import moneywallet.composeapp.generated.resources.transaction_create_title
import moneywallet.composeapp.generated.resources.transactions_filter_hide_total_sum
import moneywallet.composeapp.generated.resources.transactions_filter_total_sum
import moneywallet.uikit.generated.resources.Res as UikitRes
import moneywallet.uikit.generated.resources.baseline_search_24
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.AppSnackbarHost
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.accounts.application.AccountDetailsViewModel
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.helpers.toggle
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.AccountDetailsBottomSheet
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.AccountSharedModifiers
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.transactions.domain.ActionOverSelection
import ru.alexeystarchikov.moneywallet.transactions.presentation.FilteringToolbarButton
import ru.alexeystarchikov.moneywallet.transactions.presentation.SelectedMoreMenu
import ru.alexeystarchikov.moneywallet.transactions.presentation.SelectedToolbarIcons
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

@Composable
fun ListBackHandler(
    viewModel: AccountDetailsViewModel,
    onSelectionReset: () -> Unit,
    onSearchReset: () -> Unit
) {
    val hasFilter by viewModel.hasFilterFlow.collectAsState(initial = false)
    val selectionMode by viewModel.selectionMode.collectAsState(initial = false)
    val searchMode by viewModel.searchModeFlow.collectAsState(initial = false)
    val navState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navState,
        isBackEnabled = selectionMode || hasFilter || searchMode,
        onBackCompleted = {
            if (selectionMode) {
                onSelectionReset()
                viewModel.clearSelectedIds()
            } else if (viewModel.hasFilter) {
                viewModel.clearFilter()
            } else if (searchMode) {
                onSearchReset()
                viewModel.setSearchPattern("")
            }
        }
    )
}

@OptIn(FlowPreview::class)
@Composable
fun AccountDetailsScreen(
    modifier: Modifier = Modifier,
    viewModel: AccountDetailsViewModel,
    onAddTransaction: (Uuid) -> Unit,
    onEditTransaction: (Uuid) -> Unit,
    onNavigateBack: () -> Unit,
    onActionOverSelection: (ActionOverSelection) -> Unit,
    onMatchBalance: () -> Unit,
    onProjection: (Uuid) -> Unit,
    onSetupInterest: (Uuid, Int?, Int?, Int?) -> Unit,
    onEdit: (Uuid) -> Unit,
    onDelete: (Uuid, String) -> Unit,
    sharedModifiers: AccountSharedModifiers = AccountSharedModifiers.None
) {
    val snackbarHostState = LocalSnackbarHostState.current
    var selectedState by remember { mutableStateOf(emptySet<Uuid>()) }
    val filterPanelData by viewModel.filterPanelText.collectAsStateWithLifecycle(initialValue = Pair("", 0))
    var searchMode by remember { mutableStateOf(viewModel.hasSearchText) }
    val searchFocusRequester = remember { FocusRequester() }

    ListBackHandler(
        viewModel = viewModel,
        onSelectionReset = { selectedState = emptySet() },
        onSearchReset = { searchMode = false }
    )

    LaunchedEffect(Unit) {
        viewModel.selectedIds.collect {
            if (it.isEmpty())
                selectedState = emptySet()
        }
    }

    if (filterPanelData.first.isNotBlank() || filterPanelData.second > 0) {
        val message = stringResource(
            Res.string.transactions_filter_total_sum,
            filterPanelData.first,
            filterPanelData.second
        )
        val actionText = stringResource(Res.string.transactions_filter_hide_total_sum)
        LaunchedEffect(filterPanelData) {
            if (snackbarHostState.currentSnackbarData?.visuals?.duration == SnackbarDuration.Indefinite)
                snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Indefinite,
                actionLabel = actionText
            )
            if (result == SnackbarResult.ActionPerformed) {
                searchMode = false
                viewModel.resetFilterAndSearch()
            }
        }
    } else if (snackbarHostState.currentSnackbarData?.visuals?.duration == SnackbarDuration.Indefinite) {
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    val transactionsListState = rememberLazyListState()
    val accountDetails = remember { mutableStateOf<AccountUiModel?>(null) }
    val account by viewModel.accountFlow.collectAsState()

    Scaffold(
        modifier = modifier.imePadding() // for iOS
            .fillMaxSize(),
        snackbarHost = { AppSnackbarHost() },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    val selectedItems by viewModel.selectedIds.collectAsState(emptyList())

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val selectionMode by viewModel.selectionMode.collectAsState(initial = false)
                        if (selectionMode) {
                            val selectedAmount by viewModel.selectedAmountText.collectAsState(
                                initial = ""
                            )
                            Column {
                                Text(
                                    text = selectedItems.size.toString(),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = selectedAmount,
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        } else if (!searchMode) {
                            Row(
                                modifier = Modifier.clickable { accountDetails.value = account },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (account.image != null) {
                                    Image(
                                        bitmap = account.image!!.toImageBitmap(),
//                                        bitmap = decodeSampledBitmapFromResource(
//                                            account.image!!,
//                                            100,
//                                            100
//                                        ),
                                        modifier = sharedModifiers.icon.size(40.dp),
                                        contentDescription = null
                                    )
                                } else {
                                    DrawableResource(
                                        drawableRes = account.type.getImageResource(),
                                        modifier = sharedModifiers.icon.size(40.dp),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .padding(start = 8.dp),
                                    verticalArrangement = Arrangement.Top,
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    Text(
                                        modifier = sharedModifiers.name,
                                        text = account.name,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        modifier = sharedModifiers.balance,
                                        text = account.balance.text,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                        AnimatedVisibility(visible = searchMode) {
                            val searchText by viewModel.searchText.collectAsState()
                            TextField(
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = MaterialTheme.colorScheme.surfaceDim,
                                    focusedPlaceholderColor = MaterialTheme.colorScheme.surfaceDim
                                ),
                                singleLine = true,
                                value = searchText,
                                onValueChange = viewModel::setSearchPattern,
                                modifier = Modifier.fillMaxWidth()
                                    .focusRequester(searchFocusRequester),
                                placeholder = {
                                    if (searchText.isEmpty())
                                        Icon(painterResource(UikitRes.drawable.baseline_search_24), null)
                                },
                                trailingIcon = {
                                    if (searchText.isNotEmpty())
                                        IconButton(onClick = { viewModel.setSearchPattern("") }) {
                                            Icon(
                                                painterResource(Res.drawable.baseline_clear_24),
                                                null
                                            )
                                        }
                                },
                                textStyle = TextStyle.Default.copy(fontSize = 18.sp)
                            )
                            LaunchedEffect(Unit) {
                                searchFocusRequester.requestFocus()
                            }
                        }
                    }
                },
                navigationIcon = {
                    val selectionMode by viewModel.selectionMode.collectAsState(initial = false)
                    IconButton(onClick = {
                        if (selectionMode) {
                            selectedState = emptySet()
                            viewModel.clearSelectedIds()
                        } else if (viewModel.hasFilter) {
                            viewModel.clearFilter()
                        } else if (searchMode) {
                            searchMode = false
                            viewModel.setSearchPattern("")
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(
                            painterResource(if (selectionMode && !searchMode) Res.drawable.baseline_clear_24 else Res.drawable.baseline_arrow_back_24),
                            contentDescription = null
                        )
                    }
                },
                actions = {
                    val transactionOperations by viewModel.transactionOperations.collectAsState()
                    val selectedItems by viewModel.selectedIds.collectAsState(emptyList())
                    val selectionMode by viewModel.selectionMode.collectAsState(initial = false)

                    if (!selectionMode) {
                        // No selection
                        // Filter
                        val filterMode by viewModel.filter.collectAsState(TransactionFilterModeEnum.None)
                        FilteringToolbarButton(filterMode, viewModel::setFilter)

                        // Search
                        AnimatedVisibility(visible = !searchMode) {
                            IconButton(onClick = { searchMode = true }) {
                                Icon(
                                    painterResource(UikitRes.drawable.baseline_search_24),
                                    stringResource(Res.string.search)
                                )
                            }
                        }

                        // Account menu
                        AccountDetailsMenu(
                            hasProjection = account.hasProjection,
                            hasInterest = account.hasInterest,
                            onMatchBalance = onMatchBalance,
                            onProjection = { onProjection(account.id) },
                            onSetupInterest = {
                                viewModel.getInterestInfo(account.id) { info ->
                                    onSetupInterest(account.id, info.day, info.hour, info.minute)
                                }
                            },
                            onEdit = { onEdit(account.id) },
                            onDetails = { accountDetails.value = account },
                            onDelete = { onDelete(account.id, account.name) }
                        )
                    } else {
                        // When has selection
                        SelectedToolbarIcons(
                            transactionOperations,
                            selectedItems.size == 1,
                            onActionOverSelection
                        )
                        // Group operations menu
                        SelectedMoreMenu(transactionOperations, onActionOverSelection)
                    }
                }
            )
        },
        floatingActionButton = {
            var fabVisibility by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                snapshotFlow { transactionsListState.firstVisibleItemScrollOffset }
                    .onEach { fabVisibility = false }
                    .debounce(500.milliseconds)
                    .onEach { fabVisibility = true }
                    .collect {}
            }

            AnimatedVisibility(visible = fabVisibility) {
                FloatingActionButton(onClick = { onAddTransaction(account.id) }) {
                    Icon(
                        painterResource(Res.drawable.baseline_add_24),
                        stringResource(Res.string.transaction_create_title)
                    )
                }
            }
        }
    ) { innerPaddings ->
        AccountDetailsBottomSheet(
            item = accountDetails,
            onDismiss = { accountDetails.value = null }
        )

        val transactions = viewModel.transactions.collectAsLazyPagingItems()
        val haptics = LocalHapticFeedback.current

        AccountDetailsContent(
            modifier = Modifier
                .padding(innerPaddings)
                .consumeWindowInsets(innerPaddings)
                .fillMaxSize(),
            transactions = transactions,
            isSelected = { it in selectedState },
            onItemClick = { id ->
                if (selectedState.isNotEmpty()) {
                    selectedState = selectedState.toggle(id)
                    viewModel.triggerSelected(id)
                } else {
                    onEditTransaction(id)
                }
            },
            onItemLongClick = { id ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedState = selectedState.toggle(id)
                viewModel.triggerSelected(id)
            },
            listState = transactionsListState
        )
    }
}
