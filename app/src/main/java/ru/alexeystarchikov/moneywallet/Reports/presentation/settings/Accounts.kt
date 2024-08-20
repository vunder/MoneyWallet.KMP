package ru.alexeystarchikov.moneywallet.Reports.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.models.Account
import java.util.UUID

@Composable
fun getReportAccountsSettingsValue(
    viewModel: ReportSettingsViewModel,
    settings: ReportSettings
): String {
    val selectedAccounts by viewModel.selectedAccounts.collectAsState(initial = null)
    var accounts = selectedAccounts
    val allAccounts by viewModel.allAccounts.collectAsState(initial = emptyList())
    if (accounts == null && settings == ReportSettings.SeveralAccounts) {
        val ids: MutableList<UUID> = ArrayList()
        for (item in allAccounts) {
            if (!item.isOpen) continue
            if (ids.size >= 3) break
            ids.add(item.id)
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
        var value = allAccounts.filter { accounts.contains(it.id) }.map { it.name }.take(3).joinToString(", ")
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

    MultipleSelectionDialog(
        title = stringResource(R.string.report_settings_accounts),
        allItems = allAccounts.map { Pair(it.id, it.name) },
        selectedIds = ids,
        onDismiss = onDismiss,
        onConfirm = onConfirm
    )
}
