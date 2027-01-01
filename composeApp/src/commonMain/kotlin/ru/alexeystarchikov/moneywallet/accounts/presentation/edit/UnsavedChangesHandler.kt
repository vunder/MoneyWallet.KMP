package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_group_edit_cancel_changes
import moneywallet.composeapp.generated.resources.account_group_edit_confirm_cancel
import moneywallet.composeapp.generated.resources.dialog_no
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.accounts.presentation.group.AccountGroupEditBackHandler

/** Reports the editor's unsaved changes to [guard] and asks with [title] before they are discarded */
@Composable
internal fun UnsavedChangesHandler(
    guard: UnsavedChangesGuard,
    changed: State<Boolean>,
    title: StringResource,
    onDiscard: () -> Unit,
    onGoBack: () -> Unit
) {
    LaunchedEffect(guard, changed.value) {
        guard.hasChanges = changed.value
    }
    DisposableEffect(guard) {
        onDispose { guard.reset() }
    }
    AccountGroupEditBackHandler(changed) {
        guard.runOrAsk(onGoBack)
    }
    if (guard.pending != null) {
        AlertDialog(
            onDismissRequest = guard::dismiss,
            title = { Text(stringResource(title)) },
            text = { Text(stringResource(Res.string.account_group_edit_cancel_changes)) },
            confirmButton = {
                TextButton(onClick = {
                    onDiscard()
                    guard.confirm()
                }) {
                    Text(stringResource(Res.string.account_group_edit_confirm_cancel))
                }
            },
            dismissButton = {
                TextButton(onClick = guard::dismiss) {
                    Text(stringResource(Res.string.dialog_no))
                }
            }
        )
    }
}
