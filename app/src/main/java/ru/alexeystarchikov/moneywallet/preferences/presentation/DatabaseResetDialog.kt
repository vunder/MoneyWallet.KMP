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
import ru.alexeystarchikov.moneywallet.preferences.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DatabaseResetDialog(
    value: String?,
    onConfirm: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val checked = HashSet(value?.split(",".toRegex()) ?: emptySet())
    var deleteAllData by remember {
        mutableStateOf(
            checked.isEmpty() || checked.contains(DatabasePreferencesViewModel.DELETE_ALL_DATA)
        )
    }
    var accountsData by remember {
        mutableStateOf(
            checked.isEmpty() || checked.contains(DatabasePreferencesViewModel.DELETE_ACCOUNTS)
        )
    }
    var groupsData by remember {
        mutableStateOf(
            checked.isEmpty() || checked.contains(DatabasePreferencesViewModel.DELETE_GROUP_OF_ACCOUNTS)
        )
    }
    var transactionsData by remember {
        mutableStateOf(
            checked.isEmpty() || checked.contains(DatabasePreferencesViewModel.DELETE_TRANSACTIONS)
        )
    }
    var imagesData by remember {
        mutableStateOf(
            checked.isEmpty() || checked.contains(DatabasePreferencesViewModel.DELETE_IMAGES)
        )
    }
    var receiversData by remember {
        mutableStateOf(
            checked.isEmpty() || checked.contains(DatabasePreferencesViewModel.DELETE_RECEIVERS)
        )
    }
    var categoriesData by remember {
        mutableStateOf(
            checked.isEmpty() || checked.contains(DatabasePreferencesViewModel.DELETE_CATEGORIES)
        )
    }
    var projectsData by remember {
        mutableStateOf(
            checked.isEmpty() || checked.contains(DatabasePreferencesViewModel.DELETE_PROJECTS)
        )
    }
    var scheduleData by remember {
        mutableStateOf(
            checked.isEmpty() || checked.contains(DatabasePreferencesViewModel.DELETE_SCHEDULED_TRANSACTION)
        )
    }
    var budgetsData by remember {
        mutableStateOf(
            checked.isEmpty() || checked.contains(DatabasePreferencesViewModel.DELETE_BUDGETS)
        )
    }
    var currenciesData by remember {
        mutableStateOf(
            checked.isEmpty() || checked.contains(DatabasePreferencesViewModel.DELETE_CURRENCIES)
        )
    }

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
                    checked.clear()
                    if (deleteAllData)
                        checked.add(DatabasePreferencesViewModel.DELETE_ALL_DATA)
                    if (accountsData)
                        checked.add(DatabasePreferencesViewModel.DELETE_ACCOUNTS)
                    if (groupsData)
                        checked.add(DatabasePreferencesViewModel.DELETE_GROUP_OF_ACCOUNTS)
                    if (transactionsData)
                        checked.add(DatabasePreferencesViewModel.DELETE_TRANSACTIONS)
                    if (imagesData)
                        checked.add(DatabasePreferencesViewModel.DELETE_IMAGES)
                    if (receiversData)
                        checked.add(DatabasePreferencesViewModel.DELETE_RECEIVERS)
                    if (categoriesData)
                        checked.add(DatabasePreferencesViewModel.DELETE_CATEGORIES)
                    if (projectsData)
                        checked.add(DatabasePreferencesViewModel.DELETE_PROJECTS)
                    if (scheduleData)
                        checked.add(DatabasePreferencesViewModel.DELETE_SCHEDULED_TRANSACTION)
                    if (budgetsData)
                        checked.add(DatabasePreferencesViewModel.DELETE_BUDGETS)
                    if (currenciesData)
                        checked.add(DatabasePreferencesViewModel.DELETE_CURRENCIES)

                    onConfirm(if (checked.size == 11) null else checked.joinToString(","))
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
            value = null,
            onConfirm = {},
            onDismiss = {}
        )
    }
}
