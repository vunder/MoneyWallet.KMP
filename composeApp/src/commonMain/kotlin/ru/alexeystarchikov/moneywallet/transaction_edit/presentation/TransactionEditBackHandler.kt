package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_no
import moneywallet.composeapp.generated.resources.transaction_editor_cancel_changes
import moneywallet.composeapp.generated.resources.transaction_editor_confirm_cancel
import moneywallet.composeapp.generated.resources.transaction_editor_has_changed
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TransactionEditBackHandler(value: State<Boolean>, onBack: () -> Unit) {
    var showDialog by remember { mutableStateOf(false) }
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(stringResource(Res.string.transaction_editor_has_changed)) },
            text = { Text(stringResource(Res.string.transaction_editor_cancel_changes)) },
            confirmButton = {
                TextButton(onClick = {
                    showDialog = false
                    onBack()
                }) {
                    Text(stringResource(Res.string.transaction_editor_confirm_cancel))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(stringResource(Res.string.dialog_no))
                }
            }
        )
    }

    BackHandler(value.value) {
        showDialog = true
    }
}