package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetListScreen(
    viewModel: BudgetsViewModel,
    onDetails: (UUID) -> Unit,
    onAdd: () -> Unit,
    onEdit: (UUID) -> Unit,
    onDelete: (UUID, String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val budgets by viewModel.budgets.collectAsState()
    var contextMenuBudget by remember { mutableStateOf<BudgetUiModel?>(null) }
    var isReordering by remember { mutableStateOf(false) }

    BackHandler(isReordering) {
        isReordering = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text("Budgets") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (isReordering)
                            isReordering = false
                        else
                            onNavigateBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    var menuOpened by remember { mutableStateOf(false) }
                    IconButton(onClick = { menuOpened = true }) {
                        Icon(Icons.Default.MoreVert, null)
                    }
                    DropdownMenu(expanded = menuOpened, onDismissRequest = { menuOpened = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(id = R.string.account_list_reorder)) },
                            onClick = {
                                isReordering = true
                                menuOpened = false
                            },
                            enabled = !isReordering
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (isReordering) {
                FloatingActionButton(onClick = {
                    viewModel.applyOrder()
                    isReordering = false
                }) {
                    Icon(Icons.Default.Done, "")
                }

            } else {
                FloatingActionButton(onClick = onAdd) {
                    Icon(Icons.Default.Add, "")
                }
            }
        }
    ) { innerPaddings ->
        BudgetsList(
            modifier = Modifier
                .padding(innerPaddings)
                .fillMaxSize(),
            budgets,
            onItemClick = { onDetails(it.id) },
            onItemLongClick = { contextMenuBudget = it },
            isReordering = isReordering,
            onOrderChange = { viewModel.updateOrder(it) }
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
