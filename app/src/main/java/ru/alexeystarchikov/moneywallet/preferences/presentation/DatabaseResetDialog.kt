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
    var accountsData by remember { mutableStateOf(true) }
    var groupsData by remember { mutableStateOf(true) }
    var transactionsData by remember { mutableStateOf(true) }
    var imagesData by remember { mutableStateOf(true) }
    var receiversData by remember { mutableStateOf(true) }
    var categoriesData by remember { mutableStateOf(true) }
    var projectsData by remember { mutableStateOf(true) }
    var scheduleData by remember { mutableStateOf(true) }
    var budgetsData by remember { mutableStateOf(true) }
    var currenciesData by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.prefs_database_reset)) },
        text = {
            Column {
                CheckboxRow(
                    name = stringResource(id = R.string.prefs_database_reset_all_data),
                    checked = deleteAllData,
                    onCheckedChange = {
                        deleteAllData = it
                    }
                )
                CheckboxRow(
                    name = stringResource(id = R.string.title_accounts),
                    checked = accountsData,
                    enabled = !deleteAllData && !currenciesData,
                    onCheckedChange = {
                        accountsData = it
                        groupsData = it
                        transactionsData = it
                        scheduleData = it
                    }
                )
                CheckboxRow(
                    name = stringResource(id = R.string.account_group_view_groups),
                    checked = true,
                    enabled = !deleteAllData && !accountsData,
                    onCheckedChange = {
                        groupsData = it
                    }
                )
                CheckboxRow(
                    name = stringResource(id = R.string.prefs_transactions),
                    checked = true,
                    enabled = !deleteAllData && !accountsData,
                    onCheckedChange = {
                        transactionsData = it
                        imagesData = it
                    }
                )
                CheckboxRow(
                    name = stringResource(id = R.string.prefs_database_reset_images),
                    checked = true,
                    enabled = !deleteAllData && !transactionsData,
                    onCheckedChange = {
                        imagesData = it
                    }
                )
                CheckboxRow(
                    name = stringResource(id = R.string.catalogs_receivers),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {
                        receiversData = it
                        budgetsData = it
                    }
                )
                CheckboxRow(
                    name = stringResource(id = R.string.catalogs_categories),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {
                        categoriesData = it
                        budgetsData = it
                    }
                )
                CheckboxRow(
                    name = stringResource(id = R.string.catalogs_projects),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {
                        projectsData = it
                        budgetsData = it
                    }
                )
                CheckboxRow(
                    name = stringResource(id = R.string.title_schedule),
                    checked = true,
                    enabled = !deleteAllData && !accountsData,
                    onCheckedChange = {
                        scheduleData = it
                    }
                )
                CheckboxRow(
                    name = stringResource(id = R.string.title_budgets),
                    checked = true,
                    enabled = !deleteAllData && !categoriesData && !projectsData && !receiversData
                            && !accountsData,
                    onCheckedChange = {
                        budgetsData = it
                    }
                )
                CheckboxRow(
                    name = stringResource(id = R.string.title_activity_currencies),
                    checked = true,
                    enabled = !deleteAllData,
                    onCheckedChange = {
                        currenciesData = it
                        accountsData = it
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = deleteAllData || (
                        accountsData || groupsData || transactionsData || imagesData || receiversData
                                || categoriesData || projectsData || scheduleData || budgetsData
                                || currenciesData
                        ),
                onClick = { /*TODO*/ }
            ) {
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
