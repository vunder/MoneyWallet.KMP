@file:OptIn(ExperimentalUuidApi::class)

package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Composable
fun DeleteAccountDialog(
    item: State<Pair<Uuid, String>?>,
    onDismiss: () -> Unit,
    onConfirm: (Uuid) -> Unit
) {
    val itemValue = item.value ?: return

    AlertDialog(
        title = { Text(stringResource(id = R.string.account_delete_title)) },
        text = { Text(stringResource(id = R.string.account_delete_message, itemValue.second)) },
        onDismissRequest = onDismiss,
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(itemValue.first) }) {
                Text(stringResource(id = R.string.account_delete_button_yes))
            }
        }
    )
}

@PreviewLightDark
@Composable
private fun PreviewDeleteAccountDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        DeleteAccountDialog(
            item = remember { mutableStateOf(Uuid.new() to "Some account") },
            onDismiss = {},
            onConfirm = {}
        )
    }
}
