package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.paging.compose.collectAsLazyPagingItems
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.transactions.application.TransactionsListViewModel
import ru.alexeystarchikov.moneywallet.transactions.domain.ActionOverSelection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsListScreen(
    viewModel: TransactionsListViewModel,
    onNavigateBack: () -> Unit,
    onActionOverSelection: (ActionOverSelection) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val selectionMode by viewModel.selectionMode.collectAsState(initial = false)
    val selectedItems by viewModel.selectedIds.collectAsState()
    val hasFilter by viewModel.hasFilter.collectAsState(initial = false)
    val filterPanelData by viewModel.filterPanelText.collectAsState(initial = Pair("", 0))
    val searchText by viewModel.searchText.collectAsState()
    var searchMode by remember { mutableStateOf(searchText.isNotEmpty()) }
    val searchFocusRequester = remember { FocusRequester() }

    if (filterPanelData.first.isNotBlank() || filterPanelData.second > 0) {
        val message = stringResource(
            id = R.string.transactions_filter_total_sum,
            filterPanelData.first,
            filterPanelData.second
        )
        val actionText = stringResource(id = R.string.transactions_filter_hide_total_sum)
        LaunchedEffect(filterPanelData, searchMode) {
            if (snackbarHostState.currentSnackbarData?.visuals?.duration == SnackbarDuration.Indefinite)
                snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Indefinite,
                actionLabel = actionText
            )
            if (result == SnackbarResult.ActionPerformed)
                viewModel.clearFilter()
        }
    } else if (snackbarHostState.currentSnackbarData?.visuals?.duration == SnackbarDuration.Indefinite) {
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    val reviewType by viewModel.reviewType.collectAsState(initial = ReviewType.Total)
                    val getTitleResId = when (reviewType) {
                        ReviewType.DayIncome -> R.string.review_title_day_incomes
                        ReviewType.DayExpense -> R.string.review_title_day_expenses
                        ReviewType.WeekIncome -> R.string.review_title_week_incomes
                        ReviewType.WeekExpense -> R.string.review_title_week_expenses
                        ReviewType.MonthIncome -> R.string.review_title_month_incomes
                        ReviewType.MonthExpense -> R.string.review_title_month_expenses
                        ReviewType.YearIncome -> R.string.review_title_year_incomes
                        ReviewType.YearExpense -> R.string.review_title_year_expenses
                        ReviewType.Total -> R.string.review_title_all_transactions
                    }

                    AnimatedVisibility(visible = searchMode) {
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
                            modifier = Modifier.focusRequester(searchFocusRequester),
                            placeholder = {
                                if (searchText.isEmpty())
                                    Icon(Icons.Default.Search, null)
                            },
                            trailingIcon = {
                                if (searchText.isNotEmpty())
                                    IconButton(onClick = { viewModel.setSearchPattern("") }) {
                                        Icon(Icons.Default.Clear, null)
                                    }
                            }
                        )
                        LaunchedEffect(Unit) {
                            searchFocusRequester.requestFocus()
                        }
                    }
                    if (!searchMode) {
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
                        } else
                            Text(text = stringResource(id = getTitleResId))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectionMode) {
                            viewModel.clearSelectedIds()
                        } else if (hasFilter) {
                            viewModel.clearFilter()
                        } else if (searchMode) {
                            searchMode = false
                            viewModel.setSearchPattern("")
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(
                            imageVector = if (selectionMode && !searchMode) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null
                        )
                    }
                },
                actions = {
                    val transactionOperations by viewModel.transactionOperations.collectAsState()

                    if (!selectionMode) {
                        // No selection
                        // Filter
                        val filterMode by viewModel.filter.collectAsState()
                        FilteringToolbarButton(filterMode, viewModel::setFilter)

                        // Search
                        AnimatedVisibility(visible = !searchMode) {
                            IconButton(onClick = {
                                searchMode = true
                            }) {
                                Icon(Icons.Default.Search, stringResource(id = R.string.search))
                            }
                        }
                    } else {
                        // When has selection
                        // Confirm
                        if (transactionOperations.contains(TransactionOperations.Confirm))
                            IconButton(onClick = { onActionOverSelection(ActionOverSelection.Confirm) }) {
                                DrawableResource(
                                    modifier = Modifier.size(InputChipDefaults.AvatarSize),
                                    drawableResId = R.drawable.ic_confirmed_black_24dp,
                                    contentDescription = stringResource(id = R.string.transaction_confirm)
                                )
                            }
                        // Delete
                        if (transactionOperations.contains(TransactionOperations.Delete))
                            IconButton(onClick = { onActionOverSelection(ActionOverSelection.Delete) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    stringResource(id = R.string.budget_delete)
                                )
                            }
                        if (selectedItems.size == 1) {
                            // Duplicate
                            if (transactionOperations.contains(TransactionOperations.Duplicate))
                                IconButton(onClick = { onActionOverSelection(ActionOverSelection.Duplicate) }) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        stringResource(id = R.string.transaction_duplicate)
                                    )
                                }
                            // Schedule
                            if (transactionOperations.contains(TransactionOperations.Schedule))
                                IconButton(onClick = { onActionOverSelection(ActionOverSelection.Schedule) }) {
                                    Icon(
                                        Icons.Default.Schedule,
                                        stringResource(id = R.string.transaction_schedule)
                                    )
                                }
                        }
                        // Group operations menu
                        SelectedMoreMenu(transactionOperations, onActionOverSelection)
                    }
                }
            )
        }
    ) { innerPaddings ->
        val transactions = viewModel.transactions.collectAsLazyPagingItems()
        val localContext = LocalContext.current

        BackHandler(selectionMode || hasFilter || searchMode) {
            if (selectionMode) {
                viewModel.clearSelectedIds()
            } else if (hasFilter) {
                viewModel.clearFilter()
            } else if (searchMode) {
                searchMode = false
                viewModel.setSearchPattern("")
            }
        }

        TransactionsListContent(
            modifier = Modifier
                .padding(innerPaddings)
                .fillMaxSize(),
            transactions = transactions,
            selectedItems = selectedItems,
            onItemClick = { id ->
                if (selectedItems.isNotEmpty()) {
                    viewModel.triggerSelected(id)
                } else {
                    val transactionIntent = TransactionActivity.newIntent(localContext, id)
                    localContext.startActivity(transactionIntent)
                }
            },
            onItemLongClick = { id ->
                viewModel.triggerSelected(id)
            }
        )
    }
}
