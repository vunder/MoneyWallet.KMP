package ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.domain.possibleParentsOf
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditReceiverDialog
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel

@Composable
fun ReceiversCatalogScreen(viewModel: ReceiversViewModel) {
    val uiState by viewModel.uiState.collectAsState(initial = ReceiversViewModel.UiState.EMPTY)

    var newReceiverDialog by remember { mutableStateOf(false) }
    if (newReceiverDialog) {
        EditReceiverDialog(
            initialName = "",
            initialDescription = "",
            parentId = null,
            possibleParents = remember(uiState) { uiState.allReceivers.possibleParentsOf(null) },
            onConfirm = { name, description, parentId ->
                viewModel.add(name, description, parentId) {
                    newReceiverDialog = false
                }
            },
            onDismiss = { newReceiverDialog = false })
    }

    var receiver2Edit by remember { mutableStateOf<Receiver?>(null) }
    if (receiver2Edit != null) {
        EditReceiverDialog(
            initialName = receiver2Edit!!.name,
            initialDescription = receiver2Edit!!.description ?: "",
            parentId = receiver2Edit!!.parentId,
            possibleParents = remember(uiState, receiver2Edit) { uiState.allReceivers.possibleParentsOf(receiver2Edit?.id) },
            onConfirm = { name, description, parentId ->
                viewModel.update(
                    id = receiver2Edit!!.id,
                    name = name,
                    description = description,
                    parentId = parentId
                )
                receiver2Edit = null
            },
            onDismiss = { receiver2Edit = null }
        )
    }

    var receiver2Delete by remember { mutableStateOf<ReceiverUiModel?>(null) }
    if (receiver2Delete != null) {
        ReceiverDeleteDialog(
            name = receiver2Delete!!.fullName,
            onDismiss = { receiver2Delete = null },
            onConfirm = {
                viewModel.delete(receiver2Delete!!)
                receiver2Delete = null
            }
        )
    }

    var selectedReceiver by remember { mutableStateOf<ReceiverUiModel?>(null) }
    val coroutineScope = rememberCoroutineScope()
    if (selectedReceiver != null) {
        ReceiverBottomSheet(
            name = selectedReceiver!!.fullName,
            onDismiss = { selectedReceiver = null },
            onEditClick = {
                coroutineScope.launch {
                    receiver2Edit = viewModel.getReceiver(selectedReceiver!!.id)
                    selectedReceiver = null
                }
            },
            onDeleteClick = {
                receiver2Delete = selectedReceiver
                selectedReceiver = null
            }
        )
    }

    ReceiversCatalogContent(
        receivers = uiState.receivers,
        onAddClick = { newReceiverDialog = true },
        onLongClick = { selectedReceiver = it }
    )
}
