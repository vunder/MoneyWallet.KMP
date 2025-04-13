package ru.alexeystarchikov.moneywallet.reports.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.report_settings_accounts_all_accounts
import moneywallet.composeapp.generated.resources.report_settings_accounts_no_accounts
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.reports.models.ReportSettings
import kotlin.uuid.Uuid

@Composable
fun getReportAccountsSettingsValue(
    viewModel: ReportSettingsViewModel,
    settings: ReportSettings
): String {
    val selectedAccounts by viewModel.selectedAccounts.collectAsState(initial = null)
    var accounts = selectedAccounts
    val allAccounts by viewModel.allAccounts.collectAsState(initial = emptyList())
    if (accounts == null && settings == ReportSettings.SeveralAccounts) {
        val ids: MutableList<Uuid> = ArrayList()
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
                Res.string.report_settings_accounts_all_accounts
            else
                Res.string.report_settings_accounts_no_accounts
        )
    } else {
        var value = allAccounts.filter { accounts.contains(it.id) }.map { it.name }.take(3).joinToString(", ")
        if (accounts.size > 3) {
            value += ", ..."
        }
        value
    }
}

