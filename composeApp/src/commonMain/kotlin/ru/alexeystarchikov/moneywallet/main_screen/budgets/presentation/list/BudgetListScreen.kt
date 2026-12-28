package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_list_reorder
import moneywallet.composeapp.generated.resources.baseline_add_24
import moneywallet.composeapp.generated.resources.budget_add
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetGroup
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.group
import ru.alexeystarchikov.moneywallet.presentation.ContextMenuText
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReorderItemsDialog
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@Composable
fun BudgetListScreen(
    viewModel: BudgetsViewModel,
    onDetails: (Uuid) -> Unit,
    onEdit: (Uuid) -> Unit,
    onAdd: () -> Unit,
    /** Own FAB for the standalone budgets route; the main tabs have the navigation suite FAB */
    showAddFab: Boolean = false,
    onDelete: (Uuid, String) -> Unit,
    additionalActions: SnapshotStateMap<Int, @Composable (ColumnScope.() -> Unit)>,
    onCloseMenu: () -> Unit
) {
    val budgets by viewModel.budgets.collectAsState()
    val completedBudgets by viewModel.completedBudgets.collectAsState()
    val hasNoBudgets by viewModel.hasNoBudgets.collectAsState()
    val format by viewModel.amountFormat.collectAsState()
    var today by remember { mutableStateOf(currentLocalDateTime().date) }
    // ON_START, not first composition: the app may be resumed on another day without recomposing
    LifecycleStartEffect(Unit) {
        today = currentLocalDateTime().date
        viewModel.refresh()
        onStopOrDispose {}
    }
    var isReordering by remember { mutableStateOf(false) }

    additionalActions[3] = {
        DropdownMenuItem(
            text = { ContextMenuText(stringResource(Res.string.account_list_reorder)) },
            onClick = {
                onCloseMenu()
                isReordering = true
            }
        )
    }

    if (isReordering) {
        val reorderItems = remember { budgets.map { it.id to it.name }.toImmutableList() }
        val groupTitles = BudgetGroup.entries.associateWith { it.title() }
        val groups = remember { budgets.associate { it.id to it.group } }
        ReorderItemsDialog(
            items = reorderItems,
            onDismiss = { isReordering = false },
            onConfirm = {
                isReordering = false
                viewModel.applyOrder(it)
            },
            groupOf = { groupTitles[groups[it]] }
        )
    }

    Scaffold(
        floatingActionButton = {
            if (showAddFab) {
                FloatingActionButton(onClick = onAdd) {
                    Icon(
                        painterResource(Res.drawable.baseline_add_24),
                        stringResource(Res.string.budget_add)
                    )
                }
            }
        }
    ) { innerPaddings ->
        var contextMenuBudget by remember { mutableStateOf<BudgetUiModel?>(null) }

        if (hasNoBudgets)
            BudgetsEmptyState(onAdd = onAdd, modifier = Modifier.fillMaxSize())
        else
            BudgetsList(
                modifier = Modifier
//                    .padding(innerPaddings)
                    .fillMaxSize(),
                budgets,
                today = today,
                format = format,
                onItemClick = { onDetails(it.id) },
                onItemLongClick = { contextMenuBudget = it },
                completedBudgets = completedBudgets
            )

        if (contextMenuBudget != null) {
            BottomSheet(
                contextMenuBudget!!,
                onDismiss = { contextMenuBudget = null },
                onEdit = {
                    contextMenuBudget = null
                    onEdit(it)
                },
                onDelete = { id, name ->
                    contextMenuBudget = null
                    onDelete(id, name)
                }
            )
        }
    }
}
