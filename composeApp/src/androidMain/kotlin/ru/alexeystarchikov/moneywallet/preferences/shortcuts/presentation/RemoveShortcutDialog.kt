package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.window.DialogProperties
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun RemoveShortcutDialog(
    shortcutName: String,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit
) {
    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.prefs_shortcuts_remove_title)) },
        text = {
            Text(
                stringResource(
                    id = R.string.prefs_shortcuts_remove_message,
                    shortcutName
                )
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSubmit()
                onDismiss()
            }) {
                Text(stringResource(id = R.string.budget_delete))
            }
        }
    )
}

@PreviewLightDark
@Composable
private fun PreviewRemoveShortcutDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        RemoveShortcutDialog(shortcutName = "shortcut", onDismiss = { }, onSubmit = {})
    }
}
