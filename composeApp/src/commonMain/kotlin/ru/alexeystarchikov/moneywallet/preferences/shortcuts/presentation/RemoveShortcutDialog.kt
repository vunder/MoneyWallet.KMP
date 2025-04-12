package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.prefs_shortcuts_remove_message
import moneywallet.composeapp.generated.resources.prefs_shortcuts_remove_title
import org.jetbrains.compose.resources.stringResource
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
        title = { Text(stringResource(Res.string.prefs_shortcuts_remove_title)) },
        text = {
            Text(
                stringResource(
                    Res.string.prefs_shortcuts_remove_message,
                    shortcutName
                )
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSubmit()
                onDismiss()
            }) {
                Text(stringResource(Res.string.budget_delete))
            }
        }
    )
}

//@PreviewLightDark
@Composable
private fun PreviewRemoveShortcutDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        RemoveShortcutDialog(shortcutName = "shortcut", onDismiss = { }, onSubmit = {})
    }
}
