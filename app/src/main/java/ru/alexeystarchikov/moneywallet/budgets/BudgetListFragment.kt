package ru.alexeystarchikov.moneywallet.budgets

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.PersistentList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import java.util.UUID

@AndroidEntryPoint
class BudgetListFragment : ComposableFragmentBase() {
    private val mViewModel: BudgetsViewModel by activityViewModels()

    private val mEventsReceiver = EventsReceiver()
    private val mNotificationsFlow = MutableSharedFlow<String>()

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun ComposableContent() {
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
            val budgets by mViewModel.data.collectAsState()
            var contextMenuBudget by remember { mutableStateOf<BudgetUiModel?>(null) }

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
                val modalBottomSheetState = rememberModalBottomSheetState()
                ModalBottomSheet(
                    onDismissRequest = { contextMenuBudget = null },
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
                        text = contextMenuBudget!!.name
                    )

                    Divider(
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
                                    edit(contextMenuBudget!!.id)
                                }
                            }
                            .padding(12.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Text(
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
                                    contextMenuBudget?.let {
                                        delete(it.id, it.name)
                                    }
                                }
                            }
                            .padding(12.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Text(
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            text = stringResource(id = R.string.budget_delete)
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun BudgetsList(
        modifier: Modifier,
        budgets: PersistentList<BudgetUiModel>,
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
                    onLongClick = onItemLongClick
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
        onLongClick: (BudgetUiModel) -> Unit
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { onClick(budget) },
                    onLongClick = { onLongClick(budget) }
                )
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = budget.period,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = budget.name,
                    style = MaterialTheme.typography.headlineMedium
                )
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 5.dp),
                    progress = budget.percent
                )
                Text(
                    modifier = Modifier.padding(top = 5.dp),
                    text = budget.percentText,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End
            ) {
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
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mEventsReceiver
//            .bindLifecycle(this)
            .subscribe<SyncNotification> {
                if (it.tableName == "Budget")
                    mNotificationsFlow.emit(it.tableName)
            }

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                merge(
                    flowOf("Budget"),
                    mNotificationsFlow
                )
                    .flatMapLatest { mViewModel.budgets }
                    .collect { budgets ->
                        for (budget in budgets) {
                            val budgetTypeHelper = BudgetTypeHelper(
                                budget.type,
                                budget.startDate,
                                budget.endDate
                            )
                            if (budget.lastUpdate != null && budget.lastUpdate!! < budgetTypeHelper.dateStart) {
                                withContext(Dispatchers.IO) {
                                    mViewModel.updateBalance(budget)
                                }
                                return@collect
                            }
                        }
//                        mAdapter?.setData(budgets)
//                        binding.noBudgets.visibility =
//                            if (budgets.isNotEmpty()) View.GONE else View.VISIBLE
                    }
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

    companion object {
        fun newInstance(): BudgetListFragment {
            val fragment = BudgetListFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
