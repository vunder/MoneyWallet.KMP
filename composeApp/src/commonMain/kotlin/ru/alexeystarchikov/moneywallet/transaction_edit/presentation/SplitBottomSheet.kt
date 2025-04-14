package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.budget_edit
import moneywallet.composeapp.generated.resources.transaction_duplicate
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetItem
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetSystemSpacer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitBottomSheet(
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit
) {
    val modalBottomSheetState = rememberModalBottomSheetState()
    val coroutineScope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = modalBottomSheetState,
        dragHandle = {}
    ) {
        BottomSheetItem(
            icon = Icons.Default.Edit,
            text = stringResource(Res.string.budget_edit),
            onClick = {
                coroutineScope.launch {
                    modalBottomSheetState.hide()
                    onEdit()
                    onDismiss()
                }
            }
        )
        BottomSheetItem(
            icon = Icons.Default.Delete,
            text = stringResource(Res.string.budget_delete),
            onClick = {
                coroutineScope.launch {
                    modalBottomSheetState.hide()
                    onDelete()
                    onDismiss()
                }
            }
        )
        BottomSheetItem(
            icon = Icons.Default.ContentCopy,
            text = stringResource(Res.string.transaction_duplicate),
            onClick = {
                coroutineScope.launch {
                    modalBottomSheetState.hide()
                    onDuplicate()
                    onDismiss()
                }
            }
        )

        BottomSheetSystemSpacer()
    }
}