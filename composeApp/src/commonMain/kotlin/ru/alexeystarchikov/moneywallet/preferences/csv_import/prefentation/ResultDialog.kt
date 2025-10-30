package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.DialogProperties
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_completed
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.dataImport.ImportStatistics
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.time.Duration

@Composable
fun ResultDialog(result: ImportStatistics, onDismiss: () -> Unit) {
    var showDialog by remember { mutableStateOf(true) }
    if (showDialog) {
        AlertDialog(
            properties = DialogProperties(dismissOnClickOutside = false),
            title = { Text(stringResource(Res.string.prefs_database_import_from_csv_title)) },
            text = {
                Text(
                    stringResource(
                        Res.string.prefs_database_import_from_csv_completed,
                        result.duration.toString(),
                        result.accounts,
                        result.transactions,
                        result.splits,
                        result.transfers
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDialog = false
                    onDismiss()
                }) {
                    Text(stringResource(Res.string.dialog_ok))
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
private fun PreviewResultDialog() {
    AppTheme {
        ResultDialog(
            ImportStatistics(
                accounts = 10,
                transactions = 34,
                splits = 4,
                transfers = 1,
                Duration.parse("1m 2s")
            ),
            {}
        )
    }
}
