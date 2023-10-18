package ru.alexeystarchikov.moneywallet.Reports.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import java.util.UUID

@Composable
fun getReportAccountsSettingsValue(
    settings: ReportSettings,
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    var accounts = configuration.accounts
    if (accounts == null && settings == ReportSettings.SeveralAccounts) {
        val ids: MutableList<UUID> = ArrayList()
        for ((id, _, _, _, _, isOpen) in database.accountDao.all()) {
            if (!isOpen) continue
            if (ids.size >= 3) break
            ids.add(id)
        }
        if (ids.isNotEmpty()) {
            accounts = ids
        }
    }
    return if (accounts == null) {
        stringResource(
            if (settings == ReportSettings.Accounts)
                R.string.report_settings_accounts_all_accounts
            else
                R.string.report_settings_accounts_no_accounts
        )
    } else {
        var value =
            accounts.map { database.accountDao[it] }.mapNotNull { it?.name }.take(3)
                .joinToString(", ")
        if (accounts.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun AccountSelectDialog(
    allAccounts: List<Account>,
    selectedIds: List<UUID>?,
    currentSettings: ReportSettings,
    onDismiss: () -> Unit,
    onConfirm: (List<UUID>?) -> Unit
) {
    val ids = remember(allAccounts, selectedIds, currentSettings) {
        when {
            selectedIds != null -> selectedIds
            currentSettings == ReportSettings.SeveralAccounts ->
                allAccounts.filter { it.isOpen }.take(3).map { it.id }

            else -> allAccounts.map { it.id }
        }
    }
    val selectedItems = remember(ids) { mutableStateListOf(*ids.toTypedArray()) }

    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = {
            Column {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(id = R.string.report_settings_accounts)
                )
                Row(modifier = Modifier.padding(top = 8.dp)) {
                    Button(onClick = { selectedItems.addAll(allAccounts.map { it.id }) }) {
                        Text(stringResource(id = R.string.report_settings_check_all))
                    }
                    Button(
                        modifier = Modifier.padding(start = 8.dp),
                        onClick = { selectedItems.clear() }) {
                        Text(stringResource(id = R.string.report_settings_uncheck_all))
                    }
                }
            }
        },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(items = allAccounts, key = { it.id }) { account ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selectedItems.contains(account.id),
                                onClick = {
                                    if (selectedItems.contains(account.id))
                                        selectedItems.remove(account.id)
                                    else
                                        selectedItems.add(account.id)
                                },
                                role = Role.Checkbox
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = selectedItems.contains(account.id),
                            onCheckedChange = null
                        )
                        Text(
                            modifier = Modifier.padding(start = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            text = account.name
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onDismiss() },
                modifier = Modifier.padding(8.dp),
            ) {
                Text(stringResource(id = R.string.dialog_cancel))
            }

        },
        confirmButton = {
            TextButton(
                enabled = selectedItems.isNotEmpty(),
                onClick = {
                    onConfirm(
                        if (selectedItems.size != allAccounts.size)
                            selectedItems
                        else
                            null
                    )
                },
                modifier = Modifier.padding(8.dp),
            ) {
                Text(stringResource(id = R.string.dialog_ok))
            }
        }
    )
}
