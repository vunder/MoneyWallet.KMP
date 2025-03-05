package ru.alexeystarchikov.moneywallet.preferences.database.presentation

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
import ru.alexeystarchikov.moneywallet.preferences.database.application.DatabaseResetHelper
import ru.alexeystarchikov.moneywallet.preferences.transactions.presentation.CheckboxRow
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DatabaseResetDialog(
    helper: DatabaseResetHelper,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    var deleteAllData by remember { mutableStateOf(helper.allData) }
    var accountsData by remember { mutableStateOf(helper.accountsData) }
    var groupsData by remember { mutableStateOf(helper.groupsData) }
    var transactionsData by remember { mutableStateOf(helper.transactionsData) }
    var imagesData by remember { mutableStateOf(helper.imagesData) }
    var receiversData by remember { mutableStateOf(helper.receiversData) }
    var categoriesData by remember { mutableStateOf(helper.categoriesData) }
    var projectsData by remember { mutableStateOf(helper.projectsData) }
    var scheduleData by remember { mutableStateOf(helper.scheduleData) }
    var budgetsData by remember { mutableStateOf(helper.budgetsData) }
    var currenciesData by remember { mutableStateOf(helper.currenciesData) }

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
                onClick = {
                    helper.allData = deleteAllData
                    helper.accountsData = accountsData
                    helper.groupsData = groupsData
                    helper.transactionsData = transactionsData
                    helper.imagesData = imagesData
                    helper.receiversData = receiversData
                    helper.categoriesData = categoriesData
                    helper.projectsData = projectsData
                    helper.scheduleData = scheduleData
                    helper.budgetsData = budgetsData
                    helper.currenciesData = currenciesData

                    onConfirm()
                }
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
            helper = DatabaseResetHelper(),
            onConfirm = {},
            onDismiss = {}
        )
    }
}
