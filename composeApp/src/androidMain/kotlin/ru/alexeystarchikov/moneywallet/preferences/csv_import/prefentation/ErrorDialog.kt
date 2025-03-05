package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.DialogProperties
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ErrorDialog(error: String, onDismiss: () -> Unit) {
    var showDialog by remember { mutableStateOf(true) }
    if (showDialog) {
        AlertDialog(
            properties = DialogProperties(dismissOnClickOutside = false),
            title = { Text(stringResource(id = R.string.prefs_database_import_from_csv_title)) },
            text = {
                Text(stringResource(id = R.string.prefs_database_import_from_csv_error, error))
            },
            confirmButton = {
                TextButton(onClick = {
                    showDialog = false
                    onDismiss()
                }) {
                    Text(stringResource(id = R.string.dialog_ok))
                }
            },
            onDismissRequest = {
                showDialog = false
                onDismiss()
            }
        )
    }
}

@Preview
@Composable
private fun PreviewErrorDialog() {
    AppTheme {
        ErrorDialog(error = "Some dummy error", {})
    }
}
