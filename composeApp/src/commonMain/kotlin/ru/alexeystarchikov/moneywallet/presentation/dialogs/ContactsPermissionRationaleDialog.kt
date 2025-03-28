package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_permissions_contacts_request_message
import moneywallet.composeapp.generated.resources.dialog_permissions_contacts_request_title
import moneywallet.composeapp.generated.resources.dialog_permissions_deny
import moneywallet.composeapp.generated.resources.dialog_permissions_request
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ContactsPermissionRationaleDialog(
    onRequest: () -> Unit,
    onDeny: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        title = { Text(stringResource(Res.string.dialog_permissions_contacts_request_title)) },
        text = { Text(stringResource(Res.string.dialog_permissions_contacts_request_message)) },
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onRequest) {
                Text(stringResource(Res.string.dialog_permissions_request))
            }
        },
        dismissButton = {
            TextButton(onClick = onDeny) {
                Text(stringResource(Res.string.dialog_permissions_deny))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewContactsPermissionRationaleDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ContactsPermissionRationaleDialog({}, {}, {})
    }
}