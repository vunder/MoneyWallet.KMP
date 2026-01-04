package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.DialogProperties
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_info_24
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.transaction_cannot_create_without_accounts
import moneywallet.composeapp.generated.resources.transaction_create_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun NoAccountsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(Res.drawable.baseline_info_24), contentDescription = null) },
        title = { Text(stringResource(Res.string.transaction_create_title)) },
        text = { Text(stringResource(Res.string.transaction_cannot_create_without_accounts)) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_ok))
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    )
}

@Preview
@Composable
private fun PreviewNoAccountsDialog() {
    AppTheme {
        NoAccountsDialog {}
    }
}
