package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.app_update_download
import moneywallet.composeapp.generated.resources.app_update_text1
import moneywallet.composeapp.generated.resources.app_update_text2
import moneywallet.composeapp.generated.resources.app_update_text3
import moneywallet.composeapp.generated.resources.app_update_title
import moneywallet.composeapp.generated.resources.dialog_no

@Composable
fun VersionUpdateDialog(
    currentVersion: String,
    newVersion: String,
    onUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(stringResource(Res.string.app_update_title)) },
        text = {
            Column {
                Text(stringResource(Res.string.app_update_text1, currentVersion))
                Text(stringResource(Res.string.app_update_text2, newVersion))
                Text(stringResource(Res.string.app_update_text3))
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_no))
            }
        },
        confirmButton = {
            Button(onClick = onUpdate) {
                Text(stringResource(Res.string.app_update_download))
            }
        },
        onDismissRequest = onDismiss,
    )
}

@Preview
@Composable
private fun PreviewVersionUpdateDialog() {
    AppTheme(isSystemInDarkTheme()) {
        VersionUpdateDialog(
            currentVersion = "1.0.15",
            newVersion = "1.1.10",
            onUpdate = {},
            onDismiss = {}
        )
    }
}
