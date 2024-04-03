package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.PopupProperties
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.transactions.domain.ActionOverSelection
import ru.alexeystarchikov.moneywallet.viewModels.TransactionsListViewModel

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

                    if (selectionMode) {
                        val selectedAmount by viewModel.selectedAmountText.collectAsState(initial = "")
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
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectionMode) {
                            viewModel.clearSelectedIds()
                        } else if (hasFilter)
                            viewModel.resetFilters()
                        else
                            onNavigateBack()
                    }) {
                        Icon(
                            imageVector = if (selectionMode) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null
                        )
                    }
                },
                actions = {
                    val coroutineScope = rememberCoroutineScope()
                    if (!selectionMode) {
                        // No selection
                        // Filter
                        IconButton(onClick = {
                            coroutineScope.launch { snackbarHostState.showSnackbar("filter") }
                        }) {
                            Icon(Icons.Default.FilterAlt, stringResource(id = R.string.filter_none))
                        }
                        // Search
                        IconButton(onClick = {
                            coroutineScope.launch { snackbarHostState.showSnackbar("search") }
                        }) {
                            Icon(Icons.Default.Search, stringResource(id = R.string.search))
                        }
                    } else {
                        // When has selection
                        // Confirm
                        IconButton(onClick = {
                            coroutineScope.launch { snackbarHostState.showSnackbar("confirm") }
                        }) {
                            DrawableResource(
                                modifier = Modifier.size(InputChipDefaults.AvatarSize),
                                drawableResId = R.drawable.ic_confirmed_black_24dp,
                                contentDescription = stringResource(id = R.string.transaction_confirm)
                            )
                        }
                        // Delete
                        IconButton(onClick = {
                            coroutineScope.launch { snackbarHostState.showSnackbar("delete") }
                        }) {
                            Icon(Icons.Default.Delete, stringResource(id = R.string.budget_delete))
                        }
                        if (selectedItems.size == 1) {
                            // Duplicate
                            IconButton(onClick = {
                                coroutineScope.launch { snackbarHostState.showSnackbar("duplicate") }
                            }) {
                                Icon(
                                    Icons.Default.ContentCopy,
                                    stringResource(id = R.string.transaction_duplicate)
                                )
                            }
                            // Schedule
                            IconButton(onClick = {
                                coroutineScope.launch { snackbarHostState.showSnackbar("schedule") }
                            }) {
                                Icon(
                                    Icons.Default.Schedule,
                                    stringResource(id = R.string.transaction_schedule)
                                )
                            }
                        }
                        // Group operations menu
                        var menuExpanded by remember { mutableStateOf(false) }
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, null)
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            properties = PopupProperties(dismissOnBackPress = true)
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.transactions_change_receiver)) },
                                onClick = {
                                    menuExpanded = false
                                    onActionOverSelection(ActionOverSelection.ChangeReceiver)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.transactions_change_category)) },
                                onClick = {
                                    menuExpanded = false
                                    onActionOverSelection(ActionOverSelection.ChangeCategory)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.transactions_change_project)) },
                                onClick = {
                                    menuExpanded = false
                                    onActionOverSelection(ActionOverSelection.ChangeProject)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.transaction_remove_location)) },
                                onClick = {
                                    menuExpanded = false
                                    onActionOverSelection(ActionOverSelection.RemoveLocationData)
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPaddings ->
        val transactions = viewModel.transactions.collectAsLazyPagingItems()
        val localContext = LocalContext.current

        BackHandler(selectionMode || hasFilter) {
            if (selectionMode) {
                viewModel.clearSelectedIds()
            } else if (hasFilter)
                viewModel.resetFilters()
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
