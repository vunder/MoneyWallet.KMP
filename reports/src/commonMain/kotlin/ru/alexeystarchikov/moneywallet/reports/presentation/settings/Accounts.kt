package ru.alexeystarchikov.moneywallet.reports.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import moneywallet.reports.generated.resources.Res
import moneywallet.reports.generated.resources.report_settings_accounts_all_accounts
import moneywallet.reports.generated.resources.report_settings_accounts_no_accounts
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.reports.application.getReportAccountSelection
import ru.alexeystarchikov.moneywallet.reports.models.ReportSettings

@Composable
fun getReportAccountsSettingsValue(
    viewModel: ReportSettingsViewModel,
    settings: ReportSettings
): String {
    val savedAccounts by viewModel.selectedAccounts.collectAsState(initial = null)
    val allAccounts by viewModel.allAccounts.collectAsState(initial = emptyList())
    if (savedAccounts == null && settings == ReportSettings.Accounts)
        return stringResource(Res.string.report_settings_accounts_all_accounts)

    val accounts = getReportAccountSelection(savedAccounts, allAccounts, settings)
    if (accounts.isEmpty())
        return stringResource(Res.string.report_settings_accounts_no_accounts)

    var value = allAccounts.filter { accounts.contains(it.id) }.map { it.name }.take(3).joinToString(", ")
    if (accounts.size > 3) {
        value += ", ..."
    }
    return value
}
