package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ContactsPermissionRationaleDialog(
    onRequest: () -> Unit,
    onDeny: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        title = { Text(stringResource(id = R.string.dialog_permissions_contacts_request_title)) },
        text = { Text(stringResource(id = R.string.dialog_permissions_contacts_request_message)) },
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onRequest) {
                Text(stringResource(id = R.string.dialog_permissions_request))
            }
        },
        dismissButton = {
            TextButton(onClick = onDeny) {
                Text(stringResource(id = R.string.dialog_permissions_deny))
            }
        }
    )
}

@PreviewLightDark
@Composable
private fun PreviewContactsPermissionRationaleDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ContactsPermissionRationaleDialog({}, {}, {})
    }
}