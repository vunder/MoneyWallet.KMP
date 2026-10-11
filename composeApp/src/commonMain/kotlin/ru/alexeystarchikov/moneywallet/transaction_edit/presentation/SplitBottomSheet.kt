package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_content_copy_24
import moneywallet.composeapp.generated.resources.baseline_delete_24
import moneywallet.composeapp.generated.resources.baseline_edit_24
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
    val modalBottomSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val coroutineScope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = modalBottomSheetState,
        dragHandle = {}
    ) {
        BottomSheetItem(
            icon = Res.drawable.baseline_edit_24,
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
            icon = Res.drawable.baseline_delete_24,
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
            icon = Res.drawable.baseline_content_copy_24,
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
