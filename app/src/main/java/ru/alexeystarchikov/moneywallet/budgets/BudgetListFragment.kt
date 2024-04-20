package ru.alexeystarchikov.moneywallet.budgets

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.MenuProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import java.math.BigDecimal
import java.util.UUID

@AndroidEntryPoint
class BudgetListFragment : ComposableFragmentBase(), MenuProvider {
    private val mViewModel: BudgetsViewModel by activityViewModels()
    private val mEventsReceiver = EventsReceiver()
    private var _isReordering by mutableStateOf(false)
    private var _optionsMenu: Menu? = null

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    override fun ComposableContent() {
        LaunchedEffect(LocalLifecycleOwner.current.lifecycle) {
            mEventsReceiver.unsubscribe()
            mEventsReceiver
//            .bindLifecycle(this)
                .subscribe<SyncNotification> {
                    if (it.tableName == "Budget")
                        mViewModel.notify(it.tableName)
                }
        }

        val budgets by mViewModel.budgets.collectAsState()
        var contextMenuBudget by remember { mutableStateOf<BudgetUiModel?>(null) }

        if (_isReordering) {
            val budgetsList = remember { mutableStateListOf(*budgets.toTypedArray()) }
            AlertDialog(
                onDismissRequest = { _isReordering = false },
                title = { Text(stringResource(id = R.string.account_list_reorder)) },
                text = {
                    val reorderState = rememberReorderableLazyListState({ from, to ->
                        budgetsList.add(to.index, budgetsList.removeAt(from.index))
                    })

                    LazyColumn(
                        state = reorderState.listState,
                        modifier = Modifier.reorderable(reorderState)
                    ) {
                        items(items = budgetsList, key = { it.id }) {
                            ReorderableItem(reorderState, key = it.id) { isDragging ->
                                val elevation =
                                    animateDpAsState(
                                        if (isDragging) 16.dp else 0.dp,
                                        label = "reorder"
                                    )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                        .shadow(elevation.value)
                                ) {
                                    Text(modifier = Modifier.weight(1f), text = it.name)
                                    Icon(
                                        modifier = Modifier
                                            .padding(start = 16.dp)
                                            .detectReorder(reorderState),
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = null
                                    )
                                }
                            }
                        }
                    }

                },
                dismissButton = {
                    TextButton(onClick = { _isReordering = false }) {
                        Text(stringResource(id = R.string.dialog_cancel))
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        _isReordering = false
                        mViewModel.applyOrder(budgetsList.map { it.id })
                    }) {
                        Text(stringResource(id = R.string.dialog_ok))
                    }
                }
            )
        }

        Scaffold(
            floatingActionButton = {
                FloatingActionButton(onClick = {
                    val budgetIntent = BudgetActivity.newIntent(context, emptyGuid())
                    startActivity(budgetIntent)
                }) {
                    Icon(Icons.Default.Add, "")
                }
            }
        ) { innerPaddings ->
            BudgetsList(
                modifier = Modifier
                    .padding(innerPaddings)
                    .fillMaxSize(),
                budgets,
                onItemClick = {
                    val intent = BudgetDetailsActivity.newIntent(requireContext(), it.id)
                    startActivity(intent)
                },
                onItemLongClick = { contextMenuBudget = it }
            )

            if (contextMenuBudget != null) {
                BottomSheet(
                    contextMenuBudget!!,
                    onDismiss = { contextMenuBudget = null },
                    onEdit = {
                        contextMenuBudget = null
                        edit(it)
                    },
                    onDelete = { id, name ->
                        contextMenuBudget = null
                        delete(id, name)
                    }
                )
            }
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    fun BudgetsList(
        modifier: Modifier,
        budgets: ImmutableList<BudgetUiModel>,
        onItemClick: (BudgetUiModel) -> Unit,
        onItemLongClick: (BudgetUiModel) -> Unit
    ) {
        LazyColumn(modifier = modifier) {
            if (budgets.isEmpty())
                item { NoBudgetsText() }

            items(items = budgets, key = { it.id }) { item ->
                BudgetItem(
                    budget = item,
                    onClick = onItemClick,
                    onLongClick = onItemLongClick,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface)
                        .animateItemPlacement()
                )
            }
        }
    }

    @Composable
    fun NoBudgetsText() {
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 50.dp),
            text = stringResource(id = R.string.budget_no_budgets),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displaySmall
        )
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    fun BudgetItem(
        budget: BudgetUiModel,
        onClick: (BudgetUiModel) -> Unit,
        onLongClick: (BudgetUiModel) -> Unit,
        modifier: Modifier = Modifier
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { onClick(budget) },
                    onLongClick = { onLongClick(budget) }
                )
                .padding(16.dp)
        ) {
            Row {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = budget.period,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = budget.name,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = budget.limitText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        modifier = Modifier.padding(top = 5.dp),
                        text = budget.balanceText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            LinearProgressIndicator(
                progress = { budget.percent },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
            Text(
                modifier = Modifier.padding(top = 5.dp),
                text = budget.percentText,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }

    @Preview
    @Composable
    fun PreviewBudgetItem() {
        AppTheme {
            BudgetItem(
                budget = BudgetUiModel(
                    id = UUID.randomUUID(),
                    period = "november 2023",
                    name = "Fun",
                    percent = 0.48f,
                    percentText = "48.5%",
                    limit = BigDecimal.valueOf(1000),
                    limitText = "$1,000.00",
                    balance = BigDecimal.valueOf(485),
                    balanceText = "$495.5"
                ),
                onClick = {},
                onLongClick = {}
            )
        }
    }

    @Preview
    @Composable
    fun PreviewBudgetItemReorder() {
        AppTheme {
            BudgetItem(
                budget = BudgetUiModel(
                    id = UUID.randomUUID(),
                    period = "november 2023",
                    name = "Fun",
                    percent = 0.48f,
                    percentText = "48.5%",
                    limit = BigDecimal.valueOf(1000),
                    limitText = "$1,000.00",
                    balance = BigDecimal.valueOf(485),
                    balanceText = "$495.5"
                ),
                onClick = {},
                onLongClick = {}
            )
        }
    }

    @Preview
    @Composable
    fun PreviewBudgetList() {
        AppTheme {
            BudgetsList(
                modifier = Modifier,
                budgets = (1..5).map {
                    BudgetUiModel(
                        id = UUID.randomUUID(),
                        period = "november 2023",
                        name = "Fun",
                        percent = 0.48f,
                        percentText = "48.5%",
                        limit = BigDecimal.valueOf(1000),
                        limitText = "$1,000.00",
                        balance = BigDecimal.valueOf(485),
                        balanceText = "$495.5"
                    )
                }.toPersistentList(),
                onItemClick = {},
                onItemLongClick = {}
            )
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun BottomSheet(
        budget: BudgetUiModel,
        onDismiss: () -> Unit,
        onEdit: (UUID) -> Unit,
        onDelete: (UUID, String) -> Unit
    ) {
        val modalBottomSheetState = rememberModalBottomSheetState()

        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = modalBottomSheetState,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Text(
                modifier = Modifier
                    .padding(10.dp)
                    .padding(start = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                text = budget.name
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
                thickness = 2.dp
            )

            val scope = rememberCoroutineScope()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        scope.launch {
                            modalBottomSheetState.hide()
                            onEdit(budget.id)
                        }
                    }
                    .padding(12.dp)
            ) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Text(
                    modifier = Modifier.padding(start = 8.dp),
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    text = stringResource(id = R.string.budget_edit)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        scope.launch {
                            modalBottomSheetState.hide()
                            onDelete(budget.id, budget.name)
                        }
                    }
                    .padding(12.dp)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null)
                Text(
                    modifier = Modifier.padding(start = 8.dp),
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    text = stringResource(id = R.string.budget_delete)
                )
            }
        }
    }

    private fun edit(budgetId: UUID) {
        val budgetIntent = BudgetActivity.newIntent(context, budgetId)
        startActivity(budgetIntent)
    }

    private fun delete(id: UUID, name: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.budget_delete_title)
            .setMessage(getString(R.string.budget_delete_message, name))
            .setCancelable(true)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.budget_delete_button_yes) { _, _ ->
                mViewModel.delete(id)
            }
            .show()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_budget_list, menu)
        _optionsMenu = menu
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        if (menuItem.itemId == R.id.menu_budget_list_reorder) {
            _isReordering = true
            return true
        }
        return false
    }

    companion object {
        fun newInstance(): BudgetListFragment {
            val fragment = BudgetListFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
