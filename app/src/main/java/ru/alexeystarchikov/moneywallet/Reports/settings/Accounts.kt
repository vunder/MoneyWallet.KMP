package ru.alexeystarchikov.moneywallet.Reports.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import java.util.ArrayList
import java.util.UUID

@Composable
fun getReportAccountsSettingsValue(settings: ReportSettings, configuration: ReportConfiguration, database: MoneyWalletDatabase): String {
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
