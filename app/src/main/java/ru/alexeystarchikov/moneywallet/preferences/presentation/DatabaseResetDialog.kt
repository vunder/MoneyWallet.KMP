package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.Column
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
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DatabaseResetDialog(onDismiss: () -> Unit) {
    var deleteAllData by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.prefs_database_reset)) },
        text = {
            Column {
                CheckboxRow(
                    name = stringResource(id = R.string.prefs_database_reset_all_data),
                    checked = deleteAllData,
                    onCheckedChange = {}
                )
                CheckboxRow(
                    name = stringResource(id = R.string.title_accounts),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {}
                )
                CheckboxRow(
                    name = stringResource(id = R.string.account_group_view_groups),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {}
                )
                CheckboxRow(
                    name = stringResource(id = R.string.prefs_transactions),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {}
                )
                CheckboxRow(
                    name = stringResource(id = R.string.prefs_database_reset_images),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {}
                )
                CheckboxRow(
                    name = stringResource(id = R.string.catalogs_receivers),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {}
                )
                CheckboxRow(
                    name = stringResource(id = R.string.catalogs_categories),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {}
                )
                CheckboxRow(
                    name = stringResource(id = R.string.catalogs_projects),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {}
                )
                CheckboxRow(
                    name = stringResource(id = R.string.title_schedule),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {}
                )
                CheckboxRow(
                    name = stringResource(id = R.string.title_budgets),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {}
                )
                CheckboxRow(
                    name = stringResource(id = R.string.title_activity_currencies),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {}
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { /*TODO*/ }) {
                Text(text = stringResource(id = R.string.dialog_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.dialog_cancel))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewDatabaseResetDialog() {
    AppTheme {
        DatabaseResetDialog(
            onDismiss = {}
        )
    }
}
