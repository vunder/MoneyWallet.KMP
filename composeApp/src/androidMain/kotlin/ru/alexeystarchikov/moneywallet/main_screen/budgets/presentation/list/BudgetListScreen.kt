package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReorderItemsDialog
import ru.alexeystarchikov.moneywallet.transactions.presentation.ContextMenuText
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Composable
fun BudgetListScreen(
    viewModel: BudgetsViewModel,
    onDetails: (Uuid) -> Unit,
    onAdd: () -> Unit,
    onEdit: (Uuid) -> Unit,
    onDelete: (Uuid, String) -> Unit,
    additionalActions: SnapshotStateMap<Int, @Composable (ColumnScope.() -> Unit)>,
    onCloseMenu: () -> Unit
) {
    val budgets by viewModel.budgets.collectAsState()
    var isReordering by remember { mutableStateOf(false) }

    additionalActions[3] = {
        DropdownMenuItem(
            text = { ContextMenuText(stringResource(id = R.string.account_list_reorder)) },
            onClick = {
                onCloseMenu()
                isReordering = true
            }
        )
    }

    if (isReordering) {
        ReorderItemsDialog(
            items = budgets.map { it.id to it.name },
            onDismiss = { isReordering = false },
            onConfirm = {
                isReordering = false
                viewModel.applyOrder(it)
            }
        )
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, stringResource(id = R.string.budget_add))
            }
        }
    ) { innerPaddings ->
        var contextMenuBudget by remember { mutableStateOf<BudgetUiModel?>(null) }

        BudgetsList(
            modifier = Modifier
                .padding(innerPaddings)
                .fillMaxSize(),
            budgets,
            onItemClick = { onDetails(it.id) },
            onItemLongClick = { contextMenuBudget = it }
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
