package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_permissions_deny
import moneywallet.composeapp.generated.resources.dialog_permissions_request
import moneywallet.composeapp.generated.resources.dialog_permissions_request_open_settings
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun OpenAppPermissionSettingsDialog(
    title: String,
    onOpen: () -> Unit,
    onDecline: () -> Unit
) {
    AlertDialog(
        title = { Text(title) },
        text = { Text(stringResource(Res.string.dialog_permissions_request_open_settings)) },
        onDismissRequest = onDecline,
        confirmButton = {
            TextButton(onClick = onOpen) {
                Text(stringResource(Res.string.dialog_permissions_request))
            }
        },
        dismissButton = {
            TextButton(onClick = onDecline) {
                Text(stringResource(Res.string.dialog_permissions_deny))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewOpenAppPermissionSettingsDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        OpenAppPermissionSettingsDialog("Open permissions preview", {}, {})
    }
}